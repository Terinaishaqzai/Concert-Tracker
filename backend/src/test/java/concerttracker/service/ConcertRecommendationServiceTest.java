package concerttracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import concerttracker.model.Concert;
import concerttracker.persistence.ConcertRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests the recommendation rules using a fake repository instead of the real database. */
class ConcertRecommendationServiceTest {
    private static final LocalDate TODAY = LocalDate.now();

    private final List<Concert> data = List.of(
            concert(1, "Pop Show A", "Pop", TODAY.plusDays(20), "$50-100"),
            concert(2, "Pop Show B", "pop", TODAY.plusDays(10), "$40-80"),
            concert(3, "Pop Show C", "Pop", TODAY.plusDays(30), null),
            concert(4, "Pop Show D", "Pop", TODAY.plusDays(40), "$20"),
            concert(5, "Pop Show E", "Pop", TODAY.plusDays(50), "$25"),
            concert(6, "Old Pop Show", "Pop", TODAY.minusDays(3), "$30"),
            concert(7, "Jazz Night", "Jazz", TODAY.plusDays(15), "$35"));

    // Fake repository: works because the service depends on the interface
    private final ConcertRepository fakeRepo = () -> data;
    private final ConcertRecommendationService service = new ConcertRecommendationService(fakeRepo);

    private static Concert concert(int id, String name, String genre, LocalDate date, String price) {
        return new Concert(id, name, genre, "Venue", "City", "22030", date, price, "Great",
                "https://example.com");
    }

    @Test
    void recommendsSameGenreOnlyIgnoringCase() {
        for (Concert c : service.recommend(1)) {
            assertTrue(c.getGenre().equalsIgnoreCase("Pop"));
        }
    }

    @Test
    void neverRecommendsTheConcertBeingViewed() {
        for (Concert c : service.recommend(1)) {
            assertTrue(c.getId() != 1);
        }
    }

    @Test
    void hidesPastConcerts() {
        for (Concert c : service.recommend(1)) {
            assertTrue(c.getId() != 6);
        }
    }

    @Test
    void returnsSoonestFirstAndAtMostThree() {
        List<Concert> results = service.recommend(1);
        assertEquals(ConcertRecommendationService.MAX_RESULTS, results.size());
        assertEquals("Pop Show B", results.get(0).getName());
        assertEquals("Pop Show C", results.get(1).getName());
        assertEquals("Pop Show D", results.get(2).getName());
    }

    @Test
    void missingPriceIsLabeled() {
        Concert c = service.recommend(1).get(1);
        assertEquals(ConcertSearchService.PRICE_UNAVAILABLE, c.getPriceRange());
    }

    @Test
    void noOtherConcertsInGenreReturnsEmptyList() {
        assertTrue(service.recommend(7).isEmpty());
    }

    @Test
    void unknownConcertThrowsNotFound() {
        assertThrows(ConcertNotFoundException.class, () -> service.recommend(999));
    }
}
