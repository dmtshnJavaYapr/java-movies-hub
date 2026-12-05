package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static java.net.HttpURLConnection.HTTP_NO_CONTENT;

public abstract class BaseHttpHandler implements HttpHandler {
    /** Response content type for UTF-8 JSON. */
    protected static final String CT_JSON = "application/json; charset=UTF-8";

    /**
     * Sends a UTF-8 response and closes the exchange.
     *
     * @param exchange client exchange
     * @param status HTTP status code
     * @param json response body
     * @throws IOException if writing the response fails
     */
    protected void sendJson(final HttpExchange exchange, final int status,
                            final String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        try {
            exchange.getResponseHeaders().set("Content-Type", CT_JSON);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        } finally {
            exchange.close();
        }
    }

    /**
     * Sends HTTP 204 and closes the exchange.
     *
     * @param exchange client exchange
     * @throws IOException if writing the response headers fails
     */
    protected void sendNoContent(final HttpExchange exchange)
            throws IOException {
        try {
            exchange.getResponseHeaders().set("Content-Type", CT_JSON);
            exchange.sendResponseHeaders(HTTP_NO_CONTENT, -1);
        } finally {
            exchange.close();
        }
    }
}
