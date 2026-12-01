package concerttracker.persistence;

import java.util.List;

/** Reads concerts from storage; the service depends on this, not on SQLite. */
public interface HistoryRepository {

    /** Returns every entry in storage. */
    List<String> findAll();
    
    /** Adds an entry to storage */
    void addEntry(String name, String datetime);
}
