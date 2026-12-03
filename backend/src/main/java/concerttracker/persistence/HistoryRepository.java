package concerttracker.persistence;

import concerttracker.model.ConcertHistory;
import java.util.List;

/** Reads concerts from storage; the service depends on this, not on SQLite. */
public interface HistoryRepository {

    /** Returns every entry in storage. */
    List<ConcertHistory> findAll();
    
    /** Adds an entry to storage */
    void addEntry(int id, String name, String datetime);

    /** Updates Entry with new time */
    void updateEntry(int id, String datetime);

    /** Checks if id exists */
    boolean checkId(int id);
}
