package concerttracker.service;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

import concerttracker.controller.ConcertPriceSortController;
import concerttracker.persistence.ConcertRepository;
import concerttracker.persistence.SqliteConcertRepository;

/** Uses real HTTP requests and a temporary SQLite database, not shared test copies. */
class ConcertFilterIntegrationTest {
    @TempDir Path folder;
    private HttpServer server;
    private String baseUrl;
    private ConcertRepository repository;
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
                + "(1, 'Rock Expensive', 'Rock', 'Arena', 'Test City', '22030','" + today + "', '$80-500', 'Great', 'https://example.com'),"
                + "(2, 'Rock Cheap', 'Rock', 'Arena', 'Test City', '22030', '" + today + "', '$10-1000', 'Great', 'https://example.com'),"
                + "(3, 'Rock Missing', 'Rock', 'Arena', 'Test City','22030','" + today + "', NULL, 'Great', 'https://example.com'),"
                + "(4, 'Jazz Show', 'Jazz', 'Arena', 'Test City','22030', '" + today + "', '$25', 'Great', 'https://example.com'),"
                + "(5, 'Past Show', 'Rock', 'Arena', 'Test City', '22180','" + yesterday + "', '$1', 'Great', 'https://example.com')");
            try (var insert = connection.prepareStatement("INSERT INTO concerts VALUES (6, ?, 'Rock', 'Arena', 'Other City','22180', ?, '$40', 'Great', 'https://example.com')")) {
                insert.setString(1, "Rock \"Quoted\"\nShow");
                insert.setString(2, today);
                insert.executeUpdate();
            }
        }
        repository = new SqliteConcertRepository(dbUrl);
        var controller = new ConcertPriceSortController(new ConcertSearchService(repository), new ConcertPriceSortService(repository));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/concerts/sort", controller::handleSort);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/concerts/sort";
    }

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void keepsSearchZipAndAscendingOrder() throws Exception {
        var response = get("?order=asc&q=Rock&zip=22030");
        assertEquals(200, response.statusCode());
        assertOrder(response.body(), "Rock Cheap", "Rock Expensive", "Rock Missing");
        assertFalse(response.body().contains("Jazz Show"));
        assertFalse(response.body().contains("Past Show"));
        assertFalse(response.body().contains("Quoted"));
        assertTrue(response.body().contains("Price unavailable"));
    }

    @Test
    void keepsSearchZipAndDescendingOrder() throws Exception {
        String body = get("?zip=22042&q=rock&order=desc").body();
        assertOrder(body, "Rock Expensive", "Rock Cheap", "Rock Missing");
        assertFalse(body.contains("Jazz Show"));
        assertFalse(body.contains("Quoted"));
    }

    @Test
    void dateOrderKeepsBothFilters() throws Exception {
        String body = get("?order=date&q=Rock&zip=22030").body();
        assertOrder(body, "Rock Expensive", "Rock Cheap", "Rock Missing");
        assertFalse(body.contains("Quoted"));
        assertFalse(body.contains("Jazz Show"));
    }

    @Test
    void clearingZipKeepsSearchAndSort() throws Exception {
        String body = get("?order=desc&q=Rock&zip=").body();
        assertOrder(body, "Rock Expensive", "Quoted", "Rock Cheap", "Rock Missing");
        assertFalse(body.contains("Jazz Show"));
    }

    @Test
    void clearingSearchKeepsZipAndSort() throws Exception {
        String body = get("?order=asc&q=&zip=22030").body();
        assertOrder(body, "Rock Cheap", "Jazz Show", "Rock Expensive", "Rock Missing");
        assertFalse(body.contains("Quoted"));
    }

    @Test
    void badZipReturnsHelpfulError() throws Exception {
        for (String zip : new String[] {"2203", "220300", "abcde", "%25ZZ"}) {
            var response = get("?order=date&zip=" + zip);
            assertEquals(400, response.statusCode());
            assertTrue(response.body().contains("ZIP code must be 5 digits"));
        }
    }

    @Test
    void noMatchesReturnsEmptyList() throws Exception {
        assertEquals("[]", get("?order=asc&q=Rock&zip=90210").body());
    }

    @Test
    void acceptsSpacesAroundZip() throws Exception {
        assertEquals(get("?order=asc&q=Rock&zip=22030").body(),
                     get("?order=asc&q=Rock&zip=%2022030%20").body());
    }

    @Test
    void zipFilterDoesNotReadDatabaseAgain() {
        int[] calls = {0};
        ConcertRepository repo = () -> { calls[0]++; return repository.findAll(); };
        var search = new ConcertSearchService(repo);
        var zip = new ConcertZipService(search);
        var sort = new ConcertPriceSortService(repo);
        var result = sort.sortByPriceAscending(zip.filterNearZip(search.search("rock"), "22030"));
        assertEquals(1, calls[0]);
        assertEquals(3, result.size());
    }

    private HttpResponse<String> get(String query) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(baseUrl + query)).GET().build(), HttpResponse.BodyHandlers.ofString());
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
