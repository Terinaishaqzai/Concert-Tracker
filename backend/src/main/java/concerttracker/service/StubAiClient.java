package concerttracker.service;

/**
 * Offline stand-in for Patriot AI so the site still works without an API key.
 * It only repeats the prompt data; it does not call any AI service.
 */
public class StubAiClient implements AiClient {

    /** Returns a fixed message that repeats the opened concert line from the prompt. */
    @Override
    public String ask(String prompt) {
        String concertLine = prompt.lines()
                .filter(line -> line.startsWith("Opened concert:"))
                .findFirst().orElse("");
        return "[Demo answer - Patriot AI is not connected] " + concertLine;
    }
}
