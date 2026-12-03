package concerttracker.controller;

import com.sun.net.httpserver.HttpExchange;
import concerttracker.model.Concert;
import concerttracker.service.ConcertNotFoundException;
import concerttracker.service.ConcertRecommendationService;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Receives recommendation requests from the details panel and returns concerts as JSON. */
public class ConcertRecommendationController {
    private final ConcertRecommendationService service;

    /** Creates the controller with the service that holds the recommendation rules. */
    public ConcertRecommendationController(ConcertRecommendationService service) {
        this.service = service;
    }

    /** Handles GET /api/concerts/recommendations?id=... */
    public void handleRecommendations(HttpExchange exchange) throws IOException {
        Integer id = readId(exchange);
        if (id == null) {
            send(exchange, 400, "{\"error\":\"Invalid concert\"}");
            return;
        }
        try {
            send(exchange, 200, toJson(service.recommend(id)));
        } catch (ConcertNotFoundException e) {
            send(exchange, 404, "{\"error\":\"Concert not found\"}");
        }
    }

    /** Returns the ?id= value as a number, or null if it is missing or not a number. */
    private Integer readId(HttpExchange exchange) {
        String rawQuery = exchange.getRequestURI().getRawQuery();
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts[0].equals("id") && parts.length > 1) {
                try {
                    return Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }

    /** Converts the recommended concerts to a JSON array. */
    private String toJson(List<Concert> concerts) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < concerts.size(); i++) {
            Concert c = concerts.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{")
              .append("\"id\":").append(c.getId()).append(",")
              .append("\"name\":").append(quote(c.getName())).append(",")
              .append("\"genre\":").append(quote(c.getGenre())).append(",")
              .append("\"venue\":").append(quote(c.getVenue())).append(",")
              .append("\"city\":").append(quote(c.getCity())).append(",")
              .append("\"date\":").append(quote(c.getDate().toString())).append(",")
              .append("\"priceRange\":").append(quote(c.getPriceRange()))
              .append("}");
        }
        return sb.append("]").toString();
    }

    /** Sends a JSON response with the given status code. */
    private void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    /** Wraps text in quotes and escapes characters that would break JSON; null becomes null. */
    private String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char ch : text.toCharArray()) {
            if (ch == '"' || ch == '\\') {
                sb.append('\\').append(ch);
            } else if (ch < 32) {
                sb.append(String.format("\\u%04x", (int) ch));
            } else {
                sb.append(ch);
            }
        }
        return sb.append('"').toString();
    }
}
