package concerttracker.model;

/** One saved AI question and answer about a concert. */
public class AiHistoryEntry {
    private final int concertId;
    private final String question;
    private final String answer;

    /** Creates a history entry. */
    public AiHistoryEntry(int concertId, String question, String answer) {
        this.concertId = concertId;
        this.question = question;
        this.answer = answer;
    }

    /** Returns the id of the concert the question was about. */
    public int getConcertId() {
        return concertId;
    }

    /** Returns the question text. */
    public String getQuestion() {
        return question;
    }

    /** Returns the AI's answer text. */
    public String getAnswer() {
        return answer;
    }
}
