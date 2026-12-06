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
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.net.HttpURLConnection.HTTP_BAD_REQUEST;
import static java.net.HttpURLConnection.HTTP_CREATED;
import static java.net.HttpURLConnection.HTTP_NOT_FOUND;
import static java.net.HttpURLConnection.HTTP_OK;
import static java.net.HttpURLConnection.HTTP_UNSUPPORTED_TYPE;

public class MoviesHandler extends BaseHttpHandler {
    private static final String YEAR_NAME = "year";
    /** Path segment count for a request targeting one movie. */
    private static final int MOVIE_PATH_LENGTH = 3;

    /** Maximum title length. */
    private static final int MAX_TITLE_LENGTH = 100;

    /** Earliest supported movie release year. */
    private static final int MIN_RELEASE_YEAR = 1888;

    /** Status for a request that fails movie validation. */
    private static final int HTTP_UNPROCESSABLE_ENTITY = 422;

    /** JSON serializer for movies and error responses. */
    private final Gson gson = new Gson();
    /** Storage for the movies served by this handler. */
    private final MoviesStore store;

    /**
     * Creates a handler backed by the supplied movie store.
     *
     * @param moviesStore storage for the movies API
     */
    public MoviesHandler(final MoviesStore moviesStore) {
        store = moviesStore;
    }

    /**
     * Dispatches supported HTTP methods to the movies API.
     *
     * @param exchange client exchange
     * @throws IOException if reading or writing the exchange fails
     */
    @Override
    public void handle(final HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String[] parts = exchange.getRequestURI().getPath().split("/");

        switch (method) {
            case "GET":
                if (parts.length == 2 && parts[1].equals("movies")) {
                    handleGetMovies(exchange);
                } else if (parts.length == MOVIE_PATH_LENGTH) {
                    try {
                        int filmId = Integer.parseInt(parts[2]);
                        Movie currentMovie = store.findById(filmId);
                        if (currentMovie != null) {
                            sendJson(exchange, HTTP_OK,
                                    gson.toJson(currentMovie));
                        } else {
                            sendJson(exchange, HTTP_NOT_FOUND,
                                    "Фильм не найден");
                        }
                    } catch (NumberFormatException e) {
                        sendJson(exchange, HTTP_BAD_REQUEST,
                                "Некорректный ID");
                    }
                }
                break;
            case "POST":
                handlePost(exchange);
                break;
            case "DELETE":
                handleDelete(exchange, parts);
                break;
            default:
                break;
        }
    }

    private void handleGetMovies(final HttpExchange exchange)
            throws IOException {
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null) {
            for (String parameter : query.split("&")) {
                String[] pair = parameter.split("=", 2);
                String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
                if (!YEAR_NAME.equals(key)) {
                    continue;
                }

                int year;
                try {
                    String value = pair.length == 2
                            ? URLDecoder.decode(
                                    pair[1], StandardCharsets.UTF_8)
                            : "";
                    year = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    sendJson(exchange, HTTP_BAD_REQUEST,
                            gson.toJson(new ErrorResponse("Некорректный год")));
                    return;
                }

                List<Movie> movies = store.findAll().stream()
                        .filter(movie -> movie.getYear() == year)
                        .toList();
                sendJson(exchange, HTTP_OK, gson.toJson(movies));
                return;
            }
        }
        sendJson(exchange, HTTP_OK, gson.toJson(store.findAll()));
    }

    private void handleDelete(final HttpExchange exchange,
                              final String[] parts)
            throws IOException {
        if (parts.length != MOVIE_PATH_LENGTH
                || !parts[1].equals("movies")) {
            sendJson(exchange, HTTP_NOT_FOUND,
                    gson.toJson(Map.of("error", "Маршрут не найден")));
            return;
        }

        int filmId;
        try {
            filmId = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            sendJson(exchange, HTTP_BAD_REQUEST,
                    gson.toJson(Map.of("error", "Некорректный ID")));
            return;
        }

        if (store.remove(filmId).isEmpty()) {
            sendJson(exchange, HTTP_NOT_FOUND,
                    gson.toJson(Map.of("error", "Фильм не найден")));
            return;
        }

        sendNoContent(exchange);
    }

    private void handlePost(final HttpExchange exchange) throws IOException {
        if (!"/movies".equals(exchange.getRequestURI().getPath())) {
            sendJson(exchange, HTTP_NOT_FOUND,
                    gson.toJson(new ErrorResponse("Маршрут не найден")));
            return;
        }

        String contentType = exchange.getRequestHeaders()
                .getFirst("Content-Type");
        if (contentType == null
                || !"application/json".equalsIgnoreCase(
                        contentType.split(";", 2)[0].trim())) {
            exchange.sendResponseHeaders(HTTP_UNSUPPORTED_TYPE, -1);
            exchange.close();
        }

        String body;
        try (InputStream is = exchange.getRequestBody()) {
            body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        List<String> details = new ArrayList<>();

        JsonObject jsonObject = JsonParser.parseString(body).getAsJsonObject();
        JsonElement jsonTitle = jsonObject.get("title");
        String title = jsonTitle.getAsString();

        if (title == null || title.isBlank()) {
            details.add("название должно быть непустой строкой");
        } else if (title.length() > MAX_TITLE_LENGTH) {
            details.add("название должно содержать не более "
                    + MAX_TITLE_LENGTH + " символов");
        }

        int maxYear = Year.now().getValue() + 1;
        int year = jsonObject.get("year").getAsInt();
        if (year < MIN_RELEASE_YEAR || year > maxYear) {
            details.add("год должен быть целым числом от "
                    + MIN_RELEASE_YEAR + " до " + maxYear);
        }

        if (!details.isEmpty()) {
            sendValidationError(exchange, details);
            return;
        }

        Movie movie = new Movie(title, year);
        store.add(movie);
        sendJson(exchange, HTTP_CREATED, gson.toJson(movie));
    }

    private void sendValidationError(final HttpExchange exchange,
                                     final List<String> details)
            throws IOException {
        sendJson(exchange, HTTP_UNPROCESSABLE_ENTITY, gson.toJson(Map.of(
                "error", "Ошибка валидации",
                "details", details
        )));
    }
}
