package concerttracker.service;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

import concerttracker.model.Concert;
import concerttracker.model.ConcertHistory;
import concerttracker.controller.ConcertHistoryController;
import concerttracker.persistence.ConcertRepository;
import concerttracker.persistence.HistoryRepository;
import concerttracker.persistence.SqliteConcertRepository;
import concerttracker.persistence.SqliteHistoryRepository;

/** Tests the Concert History rules */
class ConcertHistoryServiceTest {
    @TempDir Path folder;
    private HttpServer server;
    private String baseUrl;
    private ConcertRepository repoC;
    private HistoryRepository repoH;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void startServer() throws Exception {
        String dbUrl = "jdbc:sqlite:" + folder.resolve("concerts.db");
        
        try (var connection = DriverManager.getConnection(dbUrl);
            var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE concerts (id INTEGER, name TEXT, genre TEXT, venue TEXT, city TEXT,zip_code TEXT, date TEXT, price_range TEXT, seat_rating TEXT, ticket_url TEXT)");
            String today = LocalDate.now().toString();
            String yesterday = LocalDate.now().minusDays(1).toString();
            
            statement.execute("INSERT INTO concerts VALUES "
                + "(1, 'Rock Expensive', 'Rock', 'Arena', 'Test City', 'Test ZipCode','" + today + "', '$80-500', 'Great', 'https://example.com'),"
                + "(2, 'Rock Cheap', 'Rock', 'Arena', 'Test City', 'Test ZipCode', '" + today + "', '$10-1000', 'Great', 'https://example.com'),"
                + "(3, 'Rock Missing', 'Rock', 'Arena', 'Test City','Test ZipCode','" + today + "', NULL, 'Great', 'https://example.com'),"
                + "(4, 'Jazz Show', 'Jazz', 'Arena', 'Test City','Test ZipCode', '" + today + "', '$25', 'Great', 'https://example.com'),"
                + "(5, 'Past Show', 'Rock', 'Arena', 'Test City', 'ZipCode','" + yesterday + "', '$1', 'Great', 'https://example.com')");
            try (var insert = connection.prepareStatement("INSERT INTO concerts VALUES (6, ?, 'Rock', 'Arena', 'Other City','ZipCode', ?, '$40', 'Great', 'https://example.com')")) {
                insert.setString(1, "Rock \"Quoted\"\nShow");
                insert.setString(2, today);
                insert.executeUpdate();
            }

            String justnow = LocalDateTime.now().toString();
            String before = LocalDateTime.now().minusDays(1).toString();
            String longago = LocalDateTime.now().minusDays(50).toString();
            statement.execute("CREATE TABLE history (id INTEGER PRIMARY KEY, name TEXT NOT NULL, date_access TEXT NOT NULL)");
            statement.execute("INSERT INTO history VALUES "
                + "(1, 'Rock Expensive','" + justnow + "'),"
                //+ "(2, 'Rock Cheap''" + today + "'),"
                //+ "(3, 'Rock Missing''" + today + "'),"
                //+ "(4, 'Jazz Show''" + today + "'),"
                + "(5, 'Past Show','" + before + "')");
            try (var insert = connection.prepareStatement("INSERT INTO history VALUES (6, ?, ?)")) {
                insert.setString(1, "Rock \"Quoted\"\nShow");
                insert.setString(2, longago);
                insert.executeUpdate();
            }
        }

        repoC = new SqliteConcertRepository(dbUrl);
        repoH = new SqliteHistoryRepository(dbUrl);
        var controller = new ConcertHistoryController(new ConcertHistoryService(repoH, repoC));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/concerts/history", controller::handleHistory);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/concerts/history";
    }

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void getNotAllowed() throws Exception {
        var response = get("Whatever");
        assertEquals(405, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Use POST"));
    }

    @Test
    void emptyRequest() throws Exception {
        var response = client.send(HttpRequest.newBuilder(URI.create(baseUrl)).POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(400, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Missing or Empty Request"));

        response = post("");
        assertEquals(400, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Missing or Empty Request"));
    }

    @Test
    void historyOrderedByAccessDate() throws Exception {
        var response = post("$READ$");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertOrder(response.body(), "Rock Expensive", "Past Show", "Rock \"Quoted\"\nShow");
    }

    @Test
    void invalidIdIgnored() throws Exception {
        var response = post("99");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Entry Success"));
    }

    @Test
    void invalidLettersRequest() throws Exception {
        var response = post("a");
        assertEquals(400, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Invalid Request: Request must be either a number or $READ$"));
    }

    @Test
    void addNewConcertToHistory() throws Exception {
        var response = post("2");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Entry Success"));

        response = post("$READ$");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertOrder(response.body(), "Rock Cheap", "Rock Expensive", "Past Show", "Rock \"Quoted\"\nShow");
    }

    @Test
    void addSameConcertToHistory() throws Exception {
        var response = post("5");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Entry Success"));

        response = post("$READ$");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertOrder(response.body(), "Past Show", "Rock Expensive", "Rock \"Quoted\"\nShow");
    }

    private HttpResponse<String> get(String query) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(baseUrl + query)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String query) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(baseUrl))
            //.version(HttpClient.Version.HTTP_1_1)
            .POST(HttpRequest.BodyPublishers.ofString(query))
            .build(), 
            HttpResponse.BodyHandlers.ofString());
    }

    private void assertOrder(String body, String... names) {
        int previous = -1;
        for (String name : names) {
            int index = body.indexOf(name);
            assertTrue(index > previous, name + " is missing or out of order: " + body);
            previous = index;
        }
    }
}
