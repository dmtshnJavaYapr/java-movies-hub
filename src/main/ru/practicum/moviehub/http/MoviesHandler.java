package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;

public class MoviesHandler extends BaseHttpHandler {
    private final Gson gson = new Gson();
    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"/movies".equals(exchange.getRequestURI().getPath())) {
            sendJson(exchange, 404, gson.toJson(new ErrorResponse("Маршрут не найден")));
            return;
        }
        if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            sendJson(exchange, 405, gson.toJson(new ErrorResponse("Метод не поддерживается")));
            return;
        }
        sendJson(exchange, 200, gson.toJson(store.findAll()));
    }
}
