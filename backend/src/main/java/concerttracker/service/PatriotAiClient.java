package concerttracker.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calls the Patriot AI API over HTTPS.
 * ASSUMPTION: the endpoint accepts an OpenAI-style chat request and returns
 * {"choices":[{"message":{"content":"..."}}]}. Change buildBody/readAnswer if
 * the course's Patriot AI API project uses a different format.
 */
public class PatriotAiClient implements AiClient {
    private static final Pattern CONTENT = Pattern.compile("\"content\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final String url;
    private final String apiKey;
    private final String model;
    // Header that carries the key. Default "Authorization" sends "Bearer <key>";
    // any other name (e.g. "api-key" or "Ocp-Apim-Subscription-Key") sends the raw key.
    private final String authHeader = System.getenv().getOrDefault("PATRIOT_AI_AUTH_HEADER", "Authorization");
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    /** Creates a client for the given endpoint URL, API key and model name. */
    public PatriotAiClient(String url, String apiKey, String model) {
        this.url = url;
        this.apiKey = apiKey;
        this.model = model;
    }

    /** Sends the prompt and returns the text of the answer. */
    @Override
    public String ask(String prompt) throws AiUnavailableException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header(authHeader, authHeader.equalsIgnoreCase("Authorization") ? "Bearer " + apiKey : apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(buildBody(prompt)))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                String body = response.body();
                System.err.println("Patriot AI returned " + response.statusCode() + ": "
                        + (body.length() > 300 ? body.substring(0, 300) : body));
                throw new AiUnavailableException("AI service returned status " + response.statusCode());
            }
            return readAnswer(response.body());
        } catch (IOException e) {
            throw new AiUnavailableException("Could not reach the AI service", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException("AI request was interrupted", e);
        }
    }

    /** Builds the JSON request body for one user message. */
    String buildBody(String prompt) {
        return "{\"model\":\"" + escape(model) + "\",\"messages\":[{\"role\":\"user\",\"content\":\""
                + escape(prompt) + "\"}]}";
    }

    /** Pulls the answer text out of the JSON response. */
    String readAnswer(String json) throws AiUnavailableException {
        Matcher m = CONTENT.matcher(json);
        if (!m.find()) {
            throw new AiUnavailableException("AI response had no answer text");
        }
        return unescape(m.group(1));
    }

    /** Turns JSON escapes (backslash-n, backslash-quote, backslash-u2019 and so on) into normal characters. */
    private String unescape(String text) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\' || i + 1 >= text.length()) {
                out.append(c);
                continue;
            }
            char next = text.charAt(++i);
            if (next == 'n') {
                out.append('\n');
            } else if (next == 't') {
                out.append('\t');
            } else if (next == 'r') {
                continue;
            } else if (next == 'u' && i + 4 < text.length() && isHex(text.substring(i + 1, i + 5))) {
                out.append((char) Integer.parseInt(text.substring(i + 1, i + 5), 16));
                i += 4;
            } else {
                out.append(next);
            }
        }
        return out.toString();
    }

    /** Returns true if the text is made only of hexadecimal digits. */
    private boolean isHex(String text) {
        return text.matches("[0-9a-fA-F]+");
    }

    /** Escapes text so it can sit inside a JSON string. */
    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
