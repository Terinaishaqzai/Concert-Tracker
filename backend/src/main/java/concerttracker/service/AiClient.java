package concerttracker.service;

/** Sends one prompt to an AI service and returns its text answer. */
public interface AiClient {

    /** Returns the AI's answer, or throws AiUnavailableException if it cannot be reached. */
    String ask(String prompt) throws AiUnavailableException;
}
