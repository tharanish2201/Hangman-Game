
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.net.InetSocketAddress;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;

public class Main {

    // Word bank
    static String words[] = {
        "JAVA",
        "PYTHON",
        "ROBOT",
        "ARDUINO",
        "COMPUTER",
        "EMBEDDED",
        "PROGRAM",
        "MICROCHIP",
        "SENSOR",
        "CIRCUIT",
        "SOFTWARE",
        "HARDWARE",
        "DATABASE",
        "NETWORK",
        "FIRMWARE"
    };

    static Random random = new Random();

    static String word = "";
    static String guessed = "";
    static int attempts = 6;

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        // HEALTH API
        server.createContext("/api/health", exchange -> {

            if (handleOptions(exchange)) return;

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405,
                    "{\"message\":\"Method not allowed\"}");
                return;
            }

            sendResponse(exchange, 200,
                "{\"status\":\"Running\",\"message\":\"Hangman Backend is Active\"}"
            );
        });

        // START GAME API
        server.createContext("/api/start", exchange -> {

            if (handleOptions(exchange)) return;

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendResponse(exchange, 405,
                    "{\"message\":\"Method not allowed\"}");
                return;
            }

            // Select random word
            int index = random.nextInt(words.length);

            word = words[index];

            // Reset game
            guessed = "";
            attempts = 6;

            String display = getWordDisplay();

            String response =
                "{\"wordDisplay\":\"" + display +
                "\",\"attempts\":" + attempts +
                ",\"message\":\"New game started!\"}";

            sendResponse(exchange, 200, response);
        });

        // GUESS LETTER API
        server.createContext("/api/guess", exchange -> {

            if (handleOptions(exchange)) return;

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendResponse(exchange, 405,
                    "{\"message\":\"Method not allowed\"}");
                return;
            }

            // Read request body
            InputStream input = exchange.getRequestBody();

            String body = new String(
                input.readAllBytes(),
                StandardCharsets.UTF_8
            );

            // Extract letter from JSON
            int keyPosition = body.indexOf("\"letter\"");
            int colon = body.indexOf(":", keyPosition);

            if (keyPosition == -1 || colon == -1) {
                sendResponse(exchange, 400,
                    "{\"message\":\"Invalid request\"}");
                return;
            }

            int quote1 = body.indexOf("\"", colon);
            int quote2 = body.indexOf("\"", quote1 + 1);

            if (quote1 == -1 || quote2 == -1 ||
                quote2 != quote1 + 2) {

                sendResponse(exchange, 400,
                    "{\"message\":\"Enter one letter\"}");
                return;
            }

            char letter = Character.toUpperCase(
                body.charAt(quote1 + 1)
            );

            if (!Character.isLetter(letter)) {
                sendResponse(exchange, 400,
                    "{\"message\":\"Invalid letter\"}");
                return;
            }

            // Check whether game has ended
            if (attempts <= 0 || !getWordDisplay().contains("_")) {

                sendResponse(exchange, 200,
                    createResponse("Game is over!"));
                return;
            }

            String message;

            // Check duplicate guess
            if (guessed.indexOf(letter) >= 0) {

                message = "You already guessed this letter!";

            } else {

                guessed += letter;

                // Check correct or wrong guess
                if (word.indexOf(letter) >= 0) {

                    message = "Correct guess!";

                } else {

                    attempts--;

                    message = "Wrong guess!";
                }
            }

            String display = getWordDisplay();

            // Win condition
            if (!display.contains("_")) {

                message = "Congratulations! You won!";

            }
            // Lose condition
            else if (attempts == 0) {

                message = "Game over! The word was " + word;
            }

            sendResponse(exchange, 200, createResponse(message));
        });

        server.start();

        System.out.println("Hangman Backend Started!");
        System.out.println("Server: http://localhost:8080");
        System.out.println("Health: http://localhost:8080/api/health");
    }

    // Generate hidden word display
    static String getWordDisplay() {

        String display = "";

        for (int i = 0; i < word.length(); i++) {

            char current = word.charAt(i);

            if (guessed.indexOf(current) >= 0) {

                display += current;

            } else {

                display += "_";
            }

            if (i < word.length() - 1) {
                display += " ";
            }
        }

        return display;
    }

    // Create JSON response
    static String createResponse(String message) {

        String display = getWordDisplay();

        return "{\"wordDisplay\":\"" + display +
            "\",\"attempts\":" + attempts +
            ",\"guessed\":\"" + guessed +
            "\",\"message\":\"" + message + "\"}";
    }

    // Handle browser OPTIONS requests
    static boolean handleOptions(HttpExchange exchange)
        throws IOException {

        addCorsHeaders(exchange);

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {

            exchange.sendResponseHeaders(204, -1);
            exchange.close();

            return true;
        }

        return false;
    }

    // Add CORS headers
    static void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );
    }

    // Send JSON response
    static void sendResponse(
        HttpExchange exchange,
        int status,
        String response
    ) throws IOException {

        addCorsHeaders(exchange);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, bytes.length);

        OutputStream output = exchange.getResponseBody();

        output.write(bytes);
        output.close();
    }
}
