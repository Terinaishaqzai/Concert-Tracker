package concerttracker.controller;

import com.sun.net.httpserver.HttpExchange;
import concerttracker.service.AiUnavailableException;
import concerttracker.service.ConcertAiService;
import concerttracker.service.ConcertNotFoundException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Receives "Ask AI" requests from the web page and returns the question and answer as JSON. */
public class ConcertAiController {
    private final ConcertAiService service;

    /** Creates the controller with the service that builds prompts and calls the AI. */
    public ConcertAiController(ConcertAiService service) {
        this.service = service;
    }

    /** Handles POST /api/concerts/ai?id=...&q=why-like (q is one of the three question ids). */
    public void handleAsk(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "{\"error\":\"Use POST\"}");
            return;
        }
        Integer id = null;
        String questionId = null;
        String rawQuery = exchange.getRequestURI().getRawQuery();
        if (rawQuery != null) {
            for (String pair : rawQuery.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length < 2) {
                    continue;
                }
                if (parts[0].equals("id")) {
                    try {
                        id = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        id = null;
                    }
                } else if (parts[0].equals("q")) {
                    questionId = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
                }
            }
        }
        if (id == null) {
            send(exchange, 400, "{\"error\":\"Invalid concert\"}");
            return;
        }
        try {
            String question = service.questionText(questionId);
            String answer = service.ask(id, questionId);
            send(exchange, 200, "{\"question\":" + quote(question) + ",\"answer\":" + quote(answer) + "}");
        } catch (IllegalArgumentException e) {
            send(exchange, 400, "{\"error\":\"Unsupported question\"}");
        } catch (ConcertNotFoundException e) {
            send(exchange, 404, "{\"error\":\"Concert not found\"}");
        } catch (AiUnavailableException e) {
            send(exchange, 503, "{\"error\":\"The AI assistant is unavailable right now. Please try again.\"}");
        }
    }

    /** Sends a JSON response with the given status code. */
    private void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    /** Wraps text in quotes and escapes characters that would break JSON. */
    private String quote(String text) {
        if (text == null) {
            return "null";
        }
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "") + "\"";
    }
}
