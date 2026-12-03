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

        String msg;
        try {
            Scanner in = new Scanner(exchange.getRequestBody());
            msg = in.nextLine().strip();
            in.close();
        } catch (Exception e){
            sendJson(exchange, 400, toJson("\"Missing or Empty Request\"", true));
            return;
        }
        
        try{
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
            /* Adds or Updates Entry by id */
            else{
                service.changeEntry(Integer.parseInt(msg));
                sendJson(exchange, 201, toJson("\"Entry Success\"", false));
            }
        } catch(NumberFormatException e) {
            sendJson(exchange, 400, toJson("\"" + "Invalid Request: Request must be either a number or $READ$" + "\"", true));
        }
        catch(Exception e){
            sendJson(exchange, 400, toJson("\"" + e.getMessage() + "\"", true));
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