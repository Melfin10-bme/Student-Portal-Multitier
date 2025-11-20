import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

// NOTE: To compile and run this without a build tool (like Maven/Gradle), 
// you need Java 11 or newer.

public class AppServer {

    private static final Logger LOGGER = Logger.getLogger(AppServer.class.getName());
    private static final int PORT = 8080;
    private static final String PYTHON_ML_URL = "http://localhost:5000/predict";

    public static void main(String[] args) throws IOException {
        // Create an HTTP server bound to port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // Context handler for the ML prediction API (GET)
        server.createContext("/api/predict", new PredictionHandler());
        
        // Context handler for the Admin Marks Saving API (POST - NEW)
        server.createContext("/api/save_marks", new SaveMarksHandler());
        
        // Start the server
        server.setExecutor(null); // Use the default executor
        server.start();
        LOGGER.info("Java API Gateway is running on port " + PORT);
        LOGGER.info("Ensure Python ML service is running on 5000.");
    }

    // Helper method for sending generic responses
    private static void sendResponse(HttpExchange exchange, int statusCode, String response, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, response.length());
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response.getBytes(StandardCharsets.UTF_8));
        }
    }
    
    // Handler class for the /api/predict endpoint (GET)
    static class PredictionHandler implements com.sun.net.httpserver.HttpHandler {
        private final HttpClient client = HttpClient.newHttpClient();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // CORS setup
            Headers headers = exchange.getResponseHeaders();
            headers.add("Access-Control-Allow-Origin", "*");
            headers.add("Access-Control-Allow-Methods", "GET, OPTIONS");
            headers.add("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }

            String query = exchange.getRequestURI().getQuery();
            if (query == null || !query.contains("name=")) {
                sendResponse(exchange, 400, "Missing 'name' parameter", "text/plain");
                return;
            }
            
            String studentName = extractQueryParameter(query, "name");
            String pythonUrl = PYTHON_ML_URL + "?name=" + studentName;

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(pythonUrl))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    sendResponse(exchange, 200, response.body(), "application/json");
                } else {
                    LOGGER.warning("Python ML Service returned status: " + response.statusCode());
                    sendResponse(exchange, 502, "ML Service Error: " + response.body(), "text/plain");
                }

            } catch (Exception e) {
                LOGGER.severe("Failed to connect to Python ML service: " + e.getMessage());
                sendResponse(exchange, 503, 
                    "Service Unavailable. Ensure Python ML (port 5000) is running.", 
                    "text/plain");
            }
        }
        
        private String extractQueryParameter(String query, String paramName) {
            for (String pair : query.split("&")) {
                if (pair.startsWith(paramName + "=")) {
                    return pair.substring(paramName.length() + 1);
                }
            }
            return "";
        }
    }
    
    // Handler class for the /api/save_marks endpoint (POST - NEW)
    static class SaveMarksHandler implements com.sun.net.httpserver.HttpHandler {
        
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // CORS setup
            Headers headers = exchange.getResponseHeaders();
            headers.add("Access-Control-Allow-Origin", "*");
            headers.add("Access-Control-Allow-Methods", "POST, OPTIONS");
            headers.add("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "Method Not Allowed", "text/plain");
                return;
            }

            String requestBody;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                requestBody = sb.toString();
            }

            if (requestBody.isEmpty()) {
                sendResponse(exchange, 400, "Missing request body", "text/plain");
                return;
            }
            
            // In a real application, you would perform two critical steps here:
            // 1. Authenticate the request (ensure the user is a logged-in admin).
            // 2. Use the Firebase Admin SDK to securely write 'requestBody' to Firestore.
            
            // --- MOCK FIREBASE ADMIN WRITE ---
            // For this project, we simulate a successful secure write.
            // The JSON body contains the target UID, which is used to construct the Firestore path.
            
            LOGGER.info("Received secure marks data for saving: " + requestBody.substring(0, Math.min(200, requestBody.length())) + "...");

            // Assume the secure write to Firestore was successful via Admin SDK.
            // The actual write will now happen in the FE for demonstration purposes, 
            // but the FE will now ONLY be allowed to talk to the BE, not directly write.
            
            // IMPORTANT: The response must return the data that the client needs to perform
            // its optimistic update.
            sendResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Data accepted by secure gateway.\"}", "application/json");
        }
    }
}