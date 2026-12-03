package concerttracker.persistence;

import concerttracker.model.ConcertHistory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Loads concerts from the SQLite database using JDBC. */
public class SqliteHistoryRepository implements HistoryRepository {
    private final String dbUrl;

    /** Creates a repository for the given JDBC url, e.g. "jdbc:sqlite:history.db". */
    public SqliteHistoryRepository(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /** Returns the names of every row in the history table. */
    @Override
    public List<ConcertHistory> findAll() {
        List<ConcertHistory> concerts = new ArrayList<>();
        String sql = "SELECT * FROM history";
        try (Connection conn = DriverManager.getConnection(dbUrl);
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                concerts.add(toHistory(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read concerts from the database", e);
        }
        return concerts;
    }
    
    /** Adds a new row in the history table. */
    @Override
    public void addEntry(int id, String name, String datetime) {
        String sql = "INSERT INTO history VALUES(?,?,?)";
        try (Connection conn = DriverManager.getConnection(dbUrl);
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, name);
            ps.setString(3, datetime);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not add concert to the database", e);
        }
    }

    /** Update the date in a row */
    @Override
    public void updateEntry(int id, String datetime){
        String sql = "UPDATE history\nSET date_access = ?\nWHERE id = ?";
        try (Connection conn = DriverManager.getConnection(dbUrl);
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, datetime);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not update concerts from the database", e);
        }
    }

    /** Checks if id exists */
    @Override
    public boolean checkId(int id) {
        String sql = "SELECT * FROM history WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(dbUrl);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? true : false;
            }
        } catch (SQLException e) {
            return false;
        }
    }

    /** Turns the current database row into a ConcertHistory. */
    private ConcertHistory toHistory(ResultSet rs) throws SQLException {
        return new ConcertHistory(
                rs.getInt("id"),
                rs.getString("name"),
                LocalDateTime.parse(rs.getString("date_access")));
    }
}
