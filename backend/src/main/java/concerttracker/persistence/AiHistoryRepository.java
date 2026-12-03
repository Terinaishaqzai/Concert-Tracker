package concerttracker.persistence;

import concerttracker.model.AiHistoryEntry;
import java.util.List;

/** Saves and reads AI questions and answers; the service depends on this, not on SQLite. */
public interface AiHistoryRepository {

    /** Stores one question and answer for a concert. */
    void save(AiHistoryEntry entry);

    /** Returns the saved entries for one concert, oldest first. */
    List<AiHistoryEntry> findByConcert(int concertId);
}
