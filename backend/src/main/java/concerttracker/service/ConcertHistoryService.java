package concerttracker.service;

import concerttracker.model.Concert;
import concerttracker.model.ConcertHistory;
import concerttracker.persistence.HistoryRepository;
import concerttracker.persistence.ConcertRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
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
    
    /* Adds or Updates an entry to history using the id */
    public void changeEntry(int id){
        Concert result = repoC.findById(id).orElse(null);
        if (result != null)
            if(repoH.checkId(id)){
                repoH.updateEntry(id, LocalDateTime.now().toString());
            }
            else{
                repoH.addEntry(id, result.getName(), LocalDateTime.now().toString());
            }
    }
    
    /* Gets the all entries in history, and sorts by date accessed */
    public List<ConcertHistory> getHistory(){
        List<ConcertHistory> concerts = repoH.findAll();
        concerts.sort(new Comparator<ConcertHistory>() {
            @Override
            public int compare(ConcertHistory first, ConcertHistory second) {
                return second.getDateAccessed().compareTo(first.getDateAccessed());
            }
        });
        return concerts;
    }
}