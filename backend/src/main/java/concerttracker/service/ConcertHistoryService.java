package concerttracker.service;

import concerttracker.model.Concert;
import concerttracker.persistence.HistoryRepository;
import concerttracker.persistence.ConcertRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

/* Adds and removes history entries */
public class ConcertHistoryService {

    private final HistoryRepository repoH;
    private final ConcertRepository repoC;

    /* Creates the service */
    public ConcertHistoryService(HistoryRepository repoH, ConcertRepository repoC) {
        this.repoH = repoH;
        this.repoC = repoC;
    }
    
    /* Adds an entry to history using the id */
    public void addEntry(int id){
        Concert result = repoC.findById(id).orElse(null);
        if (result != null)
            repoH.addEntry(result.getName(), LocalDateTime.now().toString());
    }
    
    /* Gets the names of all entries in history */
    public List<String> getHistory(){
        return repoH.findAll();
    }
}