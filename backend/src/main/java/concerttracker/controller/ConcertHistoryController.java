package concerttracker.controller;

import com.sun.net.httpserver.HttpExchange;

import concerttracker.model.ConcertHistory;
import concerttracker.service.ConcertHistoryService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/* Receives new history entries and either saves or loads them. */
public class ConcertHistoryController {
    private final ConcertHistoryService service;

    /* Creates the controller with the corresponding service*/
    public ConcertHistoryController(ConcertHistoryService service) {
        this.service = service;
    }

    /* Handles POST /api/concerts/display HTTP/1.1 */
    public void handleHistory(HttpExchange exchange) throws IOException {
        
        if (!exchange.getRequestMethod().equals("POST")) {
            sendJson(exchange, 405, toJson("\"Use POST\"", true));
            return;
        }
        
        Scanner in = new Scanner(exchange.getRequestBody());
        String msg = in.nextLine().strip();
        in.close();
        
        /* Gets History */
        if(msg.equals("$READ$")){
            List<ConcertHistory> concerts = service.getHistory();
            String resp = "[";
            for(ConcertHistory concert : concerts){
                resp += "\"" + concert.getName() + "\", ";
            }
            resp += "]";
            resp = resp.replace(", ]", "]");
            
            sendJson(exchange, 201, toJson(resp, false));
        }
        /* Adds Entry by id */
        else if(msg.length() > 0){
            service.changeEntry(Integer.parseInt(msg));
            sendJson(exchange, 201, toJson("\"Entry Success\"", false));
        }
        /* Empty entry */
        else{
            sendJson(exchange, 400, toJson("\"Empty Request\"", true));
        }
    }

    
    /** Converts the response into a JSON object. */
    private String toJson(String msg, boolean isError) {
        if (!isError){
            return "{" + "\"msg\":" + msg + "}";
        }
       
        return "{" + "\"error\":" + msg + "}";
    }
    
    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}