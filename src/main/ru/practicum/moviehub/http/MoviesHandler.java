package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MoviesHandler extends BaseHttpHandler {
    private final Gson gson = new Gson();
    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String[] parts = exchange.getRequestURI().getPath().split("/");

        switch (method) {
            case "GET":
                if (parts.length == 2 && parts[1].equals("movies")) {
                    handleGetMovies(exchange);
                } else if (parts.length == 3) {
                    try {
                        int filmId = Integer.parseInt(parts[2]);
                        Movie currentMovie = store.findById(filmId);
                        if (currentMovie != null) {
                            sendJson(exchange, 200, gson.toJson(currentMovie));
                        } else {
                            sendJson(exchange, 404, "Фильм не найден");
                        }
                    } catch (NumberFormatException e) {
                        sendJson(exchange, 400, "Некорректный ID");
                    }
                }
                break;
            case "POST":
                handlePost(exchange);
                break;
            case "DELETE":
                handleDelete(exchange, parts);
                break;
        }
    }

    private void handleGetMovies(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null) {
            for (String parameter : query.split("&")) {
                String[] pair = parameter.split("=", 2);
                if (!"year".equals(URLDecoder.decode(pair[0], StandardCharsets.UTF_8))) {
                    continue;
                }

                int year;
                try {
                    String value = pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
                    year = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    sendJson(exchange, 400, gson.toJson(new ErrorResponse("Некорректный год")));
                    return;
                }

                List<Movie> movies = store.findAll().stream()
                        .filter(movie -> movie.getYear() == year)
                        .toList();
                sendJson(exchange, 200, gson.toJson(movies));
                return;
            }
        }
        sendJson(exchange, 200, gson.toJson(store.findAll()));
    }

    private void handleDelete(HttpExchange exchange, String[] parts) throws IOException {
        if (parts.length != 3 || !parts[1].equals("movies")) {
            sendJson(exchange, 404, gson.toJson(Map.of("error", "Маршрут не найден")));
            return;
        }

        int filmId;
        try {
            filmId = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            sendJson(exchange, 400, gson.toJson(Map.of("error", "Некорректный ID")));
            return;
        }

        if (store.remove(filmId).isEmpty()) {
            sendJson(exchange, 404, gson.toJson(Map.of("error", "Фильм не найден")));
            return;
        }

        sendNoContent(exchange);
    }

    private void handlePost(HttpExchange exchange) throws IOException {
        if (!"/movies".equals(exchange.getRequestURI().getPath())) {
            sendJson(exchange, 404, gson.toJson(new ErrorResponse("Маршрут не найден")));
            return;
        }

        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null
                || !"application/json".equalsIgnoreCase(contentType.split(";", 2)[0].trim())) {
            exchange.sendResponseHeaders(415, -1);
            exchange.close();
        }

        String body;
        try (InputStream is = exchange.getRequestBody()) {
            body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        List<String> details =  new ArrayList<>();

        JsonObject jsonObject = JsonParser.parseString(body).getAsJsonObject();
        JsonElement jsonTitle = jsonObject.get("title");
        String title = jsonTitle.getAsString();

        if (title == null || title.isBlank()) {
            details.add("название должно быть непустой строкой");
        } else if (title.length() > 100) {
            details.add("название должно содержать не более 100 символов");
        }

        int maxYear = Year.now().getValue() + 1;
        int year = jsonObject.get("year").getAsInt();
        if (year < 1888 || year > maxYear) {
            details.add("год должен быть целым числом от 1888 до " + maxYear);
        }

        if (!details.isEmpty()) {
            sendValidationError(exchange, details);
            return;
        }

        Movie movie = new Movie(title, year);
        store.add(movie);
        sendJson(exchange, 201, gson.toJson(movie));
    }

    private void sendValidationError(HttpExchange exchange, List<String> details) throws IOException {
        sendJson(exchange, 422, gson.toJson(Map.of(
                "error", "Ошибка валидации",
                "details", details
        )));
    }
}
