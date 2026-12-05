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

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:";
    private static final MoviesStore store = new MoviesStore();
    private static MoviesServer server;
    private static HttpClient client;

    @BeforeAll
    static void beforeAll() {
        server = new MoviesServer(store, 0);
        server.start();
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    @BeforeEach
    void beforeEach() {
        store.clear();
    }

    @AfterAll
    static void afterAll() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .timeout(Duration.ofSeconds(2))
                .header("Content-Type", "application/json; charset=UTF-8")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, response.statusCode(), "GET /movies должен вернуть 200");
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен содержать формат данных и кодировку");
        assertEquals("[]", response.body().trim(), "Ожидается пустой JSON-массив");
    }

    @Test
    void ShouldBeGetMovieById() throws Exception {
        Movie movie1 = new Movie("Бесславные ублюдки", 2009);
        store.add(movie1);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + movie1.getId()))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, response.statusCode());
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""));
    }

    @Test
    void shouldBeGet404NotFoundForIntMaxId() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + Integer.MAX_VALUE))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, response.statusCode());
    }

    @Test
    void shouldBeGet400BadRequestForTextId() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + "ID444"))
                .GET()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldBeDeleteMovieById() throws Exception {
        Movie movie = new Movie("Бесславные ублюдки", 2009);
        store.add(movie);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + movie.getId()))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(204, response.statusCode());
        assertNull(store.findById(movie.getId()));
    }

    @Test
    void shouldBeDelete404NotFoundForIntegerMaxId() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + Integer.MAX_VALUE))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, response.statusCode());
        assertEquals("Фильм не найден",
                JsonParser.parseString(response.body()).getAsJsonObject().get("error").getAsString());
    }

    @Test
    void shouldBeDelete400BadRequestForTextId() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies/" + "ID444"))
                .DELETE()
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, response.statusCode());
        assertEquals("Некорректный ID",
                JsonParser.parseString(response.body()).getAsJsonObject().get("error").getAsString());
    }

    @Test
    void shouldBeGetOneMovieAfterCorrectPostRequest() throws Exception {
        assertTrue(store.getMovies().isEmpty()); // Проверяю, что мапа изначально пустая
        Movie movie2 = new Movie("Цельномателлическая оболочка", 1987);
        Gson gson = new Gson();
        String movie2Json = gson.toJson(movie2);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie2Json))
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(201, response.statusCode());
        assertFalse(store.getMovies().isEmpty());

    }

    @Test
    void postMovieWithEmptyTitleReturns422() throws Exception {
        Movie movie3 = new Movie("", 1987);
        Gson gson = new Gson();
        String movie3Json = gson.toJson(movie3);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie3Json))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        assertEquals(422, response.statusCode());
    }

    @Test
    void postMovieWithWrongContentTypeReturns415() throws Exception {
        Movie movie4 = new Movie("Уок Джик 7", 2027);
        Gson gson = new Gson();
        String movie4Json = gson.toJson(movie4);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(movie4Json))
                .header("Content-Type", "text/plain")
                .timeout(Duration.ofSeconds(2))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        assertEquals(415, response.statusCode());
    }

    @Test
    void getMoviesByYearReturnsMatchingMovies() throws Exception {
        Movie first = new Movie("Первый фильм", 1987);
        Movie second = new Movie("Второй фильм", 1987);
        store.add(first);
        store.add(new Movie("Другой фильм", 1988));
        store.add(second);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year=1987"))
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        var movies = JsonParser.parseString(response.body()).getAsJsonArray();
        assertEquals(2, movies.size());
        assertEquals(first.getId(), movies.get(0).getAsJsonObject().get("id").getAsLong());
        assertEquals(second.getId(), movies.get(1).getAsJsonObject().get("id").getAsLong());
    }

    @Test
    void getMoviesByYearWithoutMatchesReturnsEmptyArray() throws Exception {
        store.add(new Movie("Фильм", 1988));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year=1987"))
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
    }

    @Test
    void getMoviesByNonNumericYearReturns400() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + server.getPort() + "/movies?year=abc"))
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();
        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());

        assertEquals(400, response.statusCode());
    }
}
