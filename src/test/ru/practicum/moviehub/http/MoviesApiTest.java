package ru.practicum.moviehub.http;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static java.net.HttpURLConnection.HTTP_BAD_REQUEST;
import static java.net.HttpURLConnection.HTTP_CREATED;
import static java.net.HttpURLConnection.HTTP_NOT_FOUND;
import static java.net.HttpURLConnection.HTTP_NO_CONTENT;
import static java.net.HttpURLConnection.HTTP_OK;
import static java.net.HttpURLConnection.HTTP_UNSUPPORTED_TYPE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MoviesApiTest {
    /** URL prefix for requests to the test server. */
    private static final String BASE = "http://localhost:";
    /** Maximum wait for an HTTP operation. */
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(2);

    /** Release year shared by movies expected to match the filter. */
    private static final int MATCHING_YEAR = 1987;

    /** Release year excluded by the year filter. */
    private static final int OTHER_YEAR = 1988;

    /** Release year of the movie used in the ID tests. */
    private static final int MOVIE_BY_ID_YEAR = 2009;

    /** Release year sent in the unsupported content type test. */
    private static final int WRONG_CONTENT_TYPE_MOVIE_YEAR = 2027;

    /** Number of fixtures matching the release year filter. */
    private static final int MATCHING_MOVIE_COUNT = 2;

    /** HTTP status for movie validation errors. */
    private static final int HTTP_UNPROCESSABLE_ENTITY = 422;

    /** Movie store shared by the server and test fixtures. */
    private static final MoviesStore STORE = new MoviesStore();

    /** Server running on an ephemeral port. */
    private static MoviesServer server;
    /** Client for requests to the test server. */
    private static HttpClient client;

    @BeforeAll
    static void beforeAll() {
        server = new MoviesServer(STORE, 0);
        server.start();
        client = HttpClient.newBuilder()
                .connectTimeout(HTTP_TIMEOUT)
                .build();
    }

    /** Clears the fixture data before each test. */
    @BeforeEach
    void beforeEach() {
        STORE.clear();
    }

    @AfterAll
    static void afterAll() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void getMoviesWhenEmptyReturnsEmptyArray() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .timeout(HTTP_TIMEOUT)
                .header("Content-Type", "application/json; charset=UTF-8")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(HTTP_OK, response.statusCode(),
                "GET /movies должен вернуть 200");
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен содержать формат данных и кодировку");
        assertEquals("[]", response.body().trim(),
                "Ожидается пустой JSON-массив");
    }

    @Test
    void shouldGetMovieById() throws Exception {
        Movie movie1 = new Movie("Бесславные ублюдки", MOVIE_BY_ID_YEAR);
        STORE.add(movie1);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/"
                        + movie1.getId()))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(HTTP_OK, response.statusCode());
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""));
    }

    @Test
    void shouldBeGet404NotFoundForIntMaxId() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/"
                        + Integer.MAX_VALUE))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_NOT_FOUND, response.statusCode());
    }

    @Test
    void shouldBeGet400BadRequestForTextId() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + "ID444"))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_BAD_REQUEST, response.statusCode());
    }

    @Test
    void shouldBeDeleteMovieById() throws Exception {
        Movie movie = new Movie("Бесславные ублюдки", MOVIE_BY_ID_YEAR);
        STORE.add(movie);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/"
                        + movie.getId()))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_NO_CONTENT, response.statusCode());
        assertNull(STORE.findById(movie.getId()));
    }

    @Test
    void shouldBeDelete404NotFoundForIntegerMaxId() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/"
                        + Integer.MAX_VALUE))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_NOT_FOUND, response.statusCode());
        assertEquals("Фильм не найден",
                JsonParser.parseString(response.body()).getAsJsonObject()
                        .get("error").getAsString());
    }

    @Test
    void shouldBeDelete400BadRequestForTextId() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + "ID444"))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_BAD_REQUEST, response.statusCode());
        assertEquals("Некорректный ID",
                JsonParser.parseString(response.body()).getAsJsonObject()
                        .get("error").getAsString());
    }

    @Test
    void shouldBeGetOneMovieAfterCorrectPostRequest() throws Exception {
        assertTrue(STORE.getMovies().isEmpty());
        Movie movie2 = new Movie("Цельномателлическая оболочка", MATCHING_YEAR);
        Gson gson = new Gson();
        String movie2Json = gson.toJson(movie2);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie2Json))
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(HTTP_CREATED, response.statusCode());
        assertFalse(STORE.getMovies().isEmpty());

    }

    @Test
    void postMovieWithEmptyTitleReturns422() throws Exception {
        Movie movie3 = new Movie("", MATCHING_YEAR);
        Gson gson = new Gson();
        String movie3Json = gson.toJson(movie3);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie3Json))
                .header("Content-Type", "application/json")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<Void> response = client.send(request,
                HttpResponse.BodyHandlers.discarding());
        assertEquals(HTTP_UNPROCESSABLE_ENTITY, response.statusCode());
    }

    @Test
    void postMovieWithWrongContentTypeReturns415() throws Exception {
        Movie movie4 = new Movie("Уок Джик 7", WRONG_CONTENT_TYPE_MOVIE_YEAR);
        Gson gson = new Gson();
        String movie4Json = gson.toJson(movie4);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie4Json))
                .header("Content-Type", "text/plain")
                .timeout(HTTP_TIMEOUT)
                .build();

        HttpResponse<Void> response = client.send(request,
                HttpResponse.BodyHandlers.discarding());
        assertEquals(HTTP_UNSUPPORTED_TYPE, response.statusCode());
    }

    @Test
    void getMoviesByYearReturnsMatchingMovies() throws Exception {
        Movie first = new Movie("Первый фильм", MATCHING_YEAR);
        Movie second = new Movie("Второй фильм", MATCHING_YEAR);
        STORE.add(first);
        STORE.add(new Movie("Другой фильм", OTHER_YEAR));
        STORE.add(second);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year="
                        + MATCHING_YEAR))
                .timeout(HTTP_TIMEOUT)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString());

        assertEquals(HTTP_OK, response.statusCode());
        var movies = JsonParser.parseString(response.body()).getAsJsonArray();
        assertEquals(MATCHING_MOVIE_COUNT, movies.size());
        assertEquals(first.getId(),
                movies.get(0).getAsJsonObject().get("id").getAsLong());
        assertEquals(second.getId(),
                movies.get(1).getAsJsonObject().get("id").getAsLong());
    }

    @Test
    void getMoviesByYearWithoutMatchesReturnsEmptyArray() throws Exception {
        STORE.add(new Movie("Фильм", OTHER_YEAR));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year="
                        + MATCHING_YEAR))
                .timeout(HTTP_TIMEOUT)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString());

        assertEquals(HTTP_OK, response.statusCode());
        assertEquals("[]", response.body());
    }

    @Test
    void getMoviesByNonNumericYearReturns400() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year=abc"))
                .timeout(HTTP_TIMEOUT)
                .GET()
                .build();
        HttpResponse<Void> response = client.send(request,
                HttpResponse.BodyHandlers.discarding());

        assertEquals(HTTP_BAD_REQUEST, response.statusCode());
    }
}
