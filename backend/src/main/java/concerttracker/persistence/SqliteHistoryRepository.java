package concerttracker.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
    public List<String> findAll() {
        List<String> names = new ArrayList<>();
        String sql = "SELECT * FROM history";
        try (Connection conn = DriverManager.getConnection(dbUrl);
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                names.add(getName(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read concerts from the database", e);
        }
        return names;
    }
    
    @Override
    public void addEntry(String name, String datetime) {
        String sql = "INSERT INTO history VALUES(?,?)";
        try (Connection conn = DriverManager.getConnection(dbUrl);
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, datetime);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not read concerts from the database", e);
        }
    }

    /** Gets just the name from the current database row. */
    private String getName(ResultSet rs) throws SQLException {
        return rs.getString("name");
    }
}
