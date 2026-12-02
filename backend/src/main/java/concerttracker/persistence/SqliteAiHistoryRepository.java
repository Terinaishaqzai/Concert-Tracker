package concerttracker.persistence;

import concerttracker.model.AiHistoryEntry;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Keeps the AI question history in the ai_history table of the SQLite database. */
public class SqliteAiHistoryRepository implements AiHistoryRepository {
    private final String dbUrl;

    /** Creates a repository for the given JDBC url, e.g. "jdbc:sqlite:concerts.db". */
    public SqliteAiHistoryRepository(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /** Inserts one row into ai_history. */
    @Override
    public void save(AiHistoryEntry entry) {
        String sql = "INSERT INTO ai_history (concert_id, question, answer) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(dbUrl);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, entry.getConcertId());
            stmt.setString(2, entry.getQuestion());
            stmt.setString(3, entry.getAnswer());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not save the AI answer", e);
        }
    }

    /** Returns the rows for one concert, oldest first. */
    @Override
    public List<AiHistoryEntry> findByConcert(int concertId) {
        List<AiHistoryEntry> entries = new ArrayList<>();
        String sql = "SELECT concert_id, question, answer FROM ai_history WHERE concert_id = ? ORDER BY id";
        try (Connection conn = DriverManager.getConnection(dbUrl);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, concertId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    entries.add(new AiHistoryEntry(rs.getInt("concert_id"),
                            rs.getString("question"), rs.getString("answer")));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read the AI history", e);
        }
        return entries;
    }
}
