package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpServer;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;

public class MoviesServer {
    /** HTTP listener for the movies API. */
    private final HttpServer server;

    /**
     * Binds the movies API to the requested port.
     *
     * @param store storage for movies
     * @param port listening port, or zero to select an available port
     */
    public MoviesServer(final MoviesStore store, final int port) {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось создать HTTP-сервер", e);
        }
        server.createContext("/movies", new MoviesHandler(store));
    }

    /**
     * Returns the port bound by the HTTP server.
     *
     * @return bound listening port
     */
    public int getPort() {
        return server.getAddress().getPort();
    }

    /** Starts accepting HTTP requests. */
    public void start() {
        server.start();
    }

    /** Stops the HTTP server immediately. */
    public void stop() {
        server.stop(0);
    }
}
