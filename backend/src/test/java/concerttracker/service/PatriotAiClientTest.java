package concerttracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/** Tests how PatriotAiClient builds the request body and reads the answer (no network). */
class PatriotAiClientTest {
    private final PatriotAiClient client = new PatriotAiClient("http://unused", "key", "gpt-4o");

    @Test
    void readsAnswerFromOpenAiStyleResponse() throws Exception {
        String json = "{\"choices\":[{\"content_filter_results\":{\"hate\":{\"filtered\":false}},"
                + "\"message\":{\"annotations\":[],\"content\":\"Hi there! How can I help?\",\"role\":\"assistant\"}}]}";
        assertEquals("Hi there! How can I help?", client.readAnswer(json));
    }

    @Test
    void decodesEscapesInAnswer() throws Exception {
        String json = "{\"choices\":[{\"message\":{\"content\":\"Line one\\nIt\\u2019s \\\"great\\\"\"}}]}";
        assertEquals("Line one\nIt\u2019s \"great\"", client.readAnswer(json));
    }

    @Test
    void responseWithoutAnswerIsAnError() {
        assertThrows(AiUnavailableException.class, () -> client.readAnswer("{\"error\":\"bad\"}"));
    }

    @Test
    void requestBodyEscapesQuotesAndNewlines() {
        String body = client.buildBody("Say \"hi\"\nplease");
        assertEquals("{\"model\":\"gpt-4o\",\"messages\":[{\"role\":\"user\",\"content\":\"Say \\\"hi\\\"\\nplease\"}]}", body);
    }
}
