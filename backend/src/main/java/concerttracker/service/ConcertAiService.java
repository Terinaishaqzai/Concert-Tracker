package concerttracker.service;

import concerttracker.model.AiHistoryEntry;
import concerttracker.model.Concert;
import concerttracker.persistence.AiHistoryRepository;
import concerttracker.persistence.ConcertRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Business logic for the "Ask AI" button: builds the prompt from concert data and asks the AI. */
public class ConcertAiService {

    /** The three supported questions: id sent by the web page -> question text. */
    public static final Map<String, String> QUESTIONS = new LinkedHashMap<>();
    static {
        QUESTIONS.put("why-like", "Why would I like these concerts?");
        QUESTIONS.put("best-value", "Which of these concerts is the best value?");
        QUESTIONS.put("plan-ahead", "How soon is this concert and should I plan ahead?");
    }

    private static final int MAX_RELATED = 3;

    private final ConcertRepository concerts;
    private final AiClient client;
    private final AiHistoryRepository history;

    /** Creates the service with its concert source, AI client and history storage. */
    public ConcertAiService(ConcertRepository concerts, AiClient client, AiHistoryRepository history) {
        this.concerts = concerts;
        this.client = client;
        this.history = history;
    }

    /** Returns the question text for an id, or throws if it is not one of the three. */
    public String questionText(String questionId) {
        String text = questionId == null ? null : QUESTIONS.get(questionId);
        if (text == null) {
            throw new IllegalArgumentException("Unsupported question");
        }
        return text;
    }

    /** Asks the AI one of the supported questions about a concert and saves the answer. */
    public String ask(int concertId, String questionId) throws AiUnavailableException {
        String question = questionText(questionId);
        Concert concert = concerts.findById(concertId)
                .orElseThrow(() -> new ConcertNotFoundException(concertId));
        String answer = client.ask(buildPrompt(concert, relatedTo(concert), question));
        history.save(new AiHistoryEntry(concertId, question, answer));
        return answer;
    }

    /**
     * Placeholder for the recommendations feature: other concerts in the same genre.
     * Swap this for the recommendation service when that feature is merged.
     */
    List<Concert> relatedTo(Concert concert) {
        return concerts.findAll().stream()
                .filter(c -> c.getId() != concert.getId())
                .filter(c -> c.getGenre().equalsIgnoreCase(concert.getGenre()))
                .limit(MAX_RELATED)
                .collect(Collectors.toList());
    }

    /** Builds the text sent to the AI: instructions, the concert data, then the question. */
    String buildPrompt(Concert concert, List<Concert> related, String question) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a concert assistant. Answer in 2-3 short sentences using only this data.\n");
        sb.append("Today's date: ").append(LocalDate.now()).append("\n");
        sb.append("Opened concert: ").append(describe(concert)).append("\n");
        if (related.isEmpty()) {
            sb.append("Related concerts: none\n");
        } else {
            sb.append("Related concerts:\n");
            for (Concert c : related) {
                sb.append("- ").append(describe(c)).append("\n");
            }
        }
        sb.append("Question: ").append(question);
        return sb.toString();
    }

    /** One-line description of a concert for the prompt. */
    private String describe(Concert c) {
        String price = (c.getPriceRange() == null || c.getPriceRange().isBlank())
                ? "price unavailable" : c.getPriceRange();
        return c.getName() + " (" + c.getGenre() + ") at " + c.getVenue() + ", " + c.getCity()
                + " on " + c.getDate() + " (" + daysAway(c) + "), tickets " + price
                + ", seat rating " + c.getSeatRating();
    }

    /** Describes how far away the concert is, e.g. "3 days from today" or "already over". */
    private String daysAway(Concert c) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), c.getDate());
        if (days < 0) {
            return "already over";
        }
        if (days == 0) {
            return "today";
        }
        return days + (days == 1 ? " day" : " days") + " from today";
    }
}
