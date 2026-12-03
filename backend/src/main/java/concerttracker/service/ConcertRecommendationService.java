package concerttracker.service;

import concerttracker.model.Concert;
import concerttracker.persistence.ConcertRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Business logic for recommending other concerts in the same genre. */
public class ConcertRecommendationService {
    public static final int MAX_RESULTS = 3;

    private final ConcertRepository repo;

    /** Creates the service with the repository it reads concerts from. */
    public ConcertRecommendationService(ConcertRepository repo) {
        this.repo = repo;
    }

    /** Returns up to 3 upcoming concerts in the same genre, soonest first. */
    public List<Concert> recommend(int concertId) {
        Concert current = repo.findById(concertId)
                .orElseThrow(() -> new ConcertNotFoundException(concertId));
        List<Concert> results = new ArrayList<>();

        for (Concert c : repo.findAll()) {
            // Rule 1: same genre, not the concert being viewed, and still upcoming
            if (isSimilar(current, c) && isUpcoming(c)) {
                // Rule 2: missing prices are labeled "Price unavailable"
                results.add(withPriceLabel(c));
            }
        }

        // Rule 3: soonest first, at most MAX_RESULTS
        results.sort(Comparator.comparing(Concert::getDate));
        return results.size() > MAX_RESULTS ? results.subList(0, MAX_RESULTS) : results;
    }

    /** Returns true if c is a different concert with the same genre (case-insensitive). */
    private boolean isSimilar(Concert current, Concert c) {
        return c.getId() != current.getId()
                && c.getGenre().equalsIgnoreCase(current.getGenre());
    }

    /** Returns true if the concert is today or later. */
    private boolean isUpcoming(Concert c) {
        return !c.getDate().isBefore(LocalDate.now());
    }

    /** Returns the concert, with "Price unavailable" if it has no price. */
    private Concert withPriceLabel(Concert c) {
        if (c.getPriceRange() != null && !c.getPriceRange().isBlank()) {
            return c;
        }
        return new Concert(c.getId(), c.getName(), c.getGenre(), c.getVenue(), c.getCity(),
                c.getZipCode(), c.getDate(), ConcertSearchService.PRICE_UNAVAILABLE,
                c.getSeatRating(), c.getTicketUrl());
    }
}
