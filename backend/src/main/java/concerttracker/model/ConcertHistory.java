package concerttracker.model;

import java.time.LocalDateTime;

/** A concert history shown on the history sidebar. */
public class ConcertHistory {
    private final int id;
    private final String name;
    private final LocalDateTime dateAccess;


    /** Creates a concert with all of its listing details; priceRange may be null. */
    public ConcertHistory(int id, String name, LocalDateTime datetime) {
        this.id = id;
        this.name = name;
        this.dateAccess = datetime;
    }

    /** Returns the database id. */
    public int getId() {
        return id;
    }

    /** Returns the concert or artist name. */
    public String getName() {
        return name;
    }

    /** Returns the concert date of last access. */
    public LocalDateTime getDateAccessed() {
        return dateAccess;
    }
}
