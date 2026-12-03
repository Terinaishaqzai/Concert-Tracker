package concerttracker.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import concerttracker.model.AiHistoryEntry;
import concerttracker.model.Concert;
import concerttracker.persistence.AiHistoryRepository;
import concerttracker.persistence.ConcertRepository;

/** Tests the Ask AI rules using a fake AI client, repository and history (no network, no database). */
class ConcertAiServiceTest {
    private static final LocalDate TODAY = LocalDate.now();

    private final List<Concert> data = List.of(
            new Concert(1, "Cool Concert", "Pop", "President's Mall", "Gopher Hills, VA", "22308",
                    TODAY.plusDays(30), "$80-500", "Great", "https://www.ticketmaster.com"),
            new Concert(2, "Harry Styles", "Pop", "Jiffy Lube Live", "Bristow, VA", "20136",
                    TODAY.plusDays(60), "$95-300", "Average", "https://www.ticketmaster.com"),
            new Concert(3, "Concert 2", "Country", "Staples Center", "Los Angeles, CA", "90015",
                    TODAY.plusDays(10), null, "Great", "https://www.stubhub.com"));

    private final ConcertRepository fakeRepo = () -> data;
    private final List<String> prompts = new ArrayList<>();
    private final List<AiHistoryEntry> saved = new ArrayList<>();
    private final AiHistoryRepository fakeHistory = new AiHistoryRepository() {
        @Override
        public void save(AiHistoryEntry entry) {
            saved.add(entry);
        }

        @Override
        public List<AiHistoryEntry> findByConcert(int concertId) {
            return saved;
        }
    };
    private final AiClient fakeAi = prompt -> {
        prompts.add(prompt);
        return "Fake answer";
    };
    private final ConcertAiService service = new ConcertAiService(fakeRepo, fakeAi, fakeHistory);

    @Test
    void whyLikeSendsOpenedConcertAndSameGenreRecommendation() throws Exception {
        assertEquals("Fake answer", service.ask(1, "why-like"));
        String prompt = prompts.get(0);
        assertTrue(prompt.contains("Cool Concert"));
        assertTrue(prompt.contains("Harry Styles"));
        assertTrue(prompt.contains("Why would I like these concerts?"));
    }

    @Test
    void otherGenresAreNotSentAsRelated() throws Exception {
        service.ask(1, "best-value");
        assertTrue(!prompts.get(0).contains("Concert 2"));
    }

    @Test
    void promptTellsTheAiTodaysDateAndHowFarAwayTheConcertIs() throws Exception {
        service.ask(1, "plan-ahead");
        assertTrue(prompts.get(0).contains("Today's date: " + TODAY));
        assertTrue(prompts.get(0).contains("30 days from today"));
        assertTrue(prompts.get(0).contains("10 days from today") == false);
    }

    @Test
    void missingPriceIsDescribedInPrompt() throws Exception {
        service.ask(3, "plan-ahead");
        assertTrue(prompts.get(0).contains("price unavailable"));
        assertTrue(prompts.get(0).contains("Related concerts: none"));
    }

    @Test
    void answerIsSavedToHistory() throws Exception {
        service.ask(2, "plan-ahead");
        assertEquals(1, saved.size());
        assertEquals(2, saved.get(0).getConcertId());
        assertEquals("Fake answer", saved.get(0).getAnswer());
    }

    @Test
    void unknownQuestionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.ask(1, "tell-me-a-joke"));
        assertThrows(IllegalArgumentException.class, () -> service.ask(1, null));
    }

    @Test
    void unknownConcertThrowsNotFound() {
        assertThrows(ConcertNotFoundException.class, () -> service.ask(99, "why-like"));
    }

    @Test
    void aiFailureIsReportedAndNothingIsSaved() {
        ConcertAiService failing = new ConcertAiService(fakeRepo,
                prompt -> { throw new AiUnavailableException("down"); }, fakeHistory);
        assertThrows(AiUnavailableException.class, () -> failing.ask(1, "why-like"));
        assertEquals(0, saved.size());
    }
}
