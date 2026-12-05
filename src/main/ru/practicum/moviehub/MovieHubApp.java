package ru.practicum.moviehub;

import ru.practicum.moviehub.http.MoviesServer;
import ru.practicum.moviehub.store.MoviesStore;

public final class MovieHubApp {
    /** Default port for the movies API. */
    private static final int DEFAULT_PORT = 8080;

    private MovieHubApp() {
    }

    /**
     * Starts the movies server and registers its shutdown hook.
     *
     * @param args command-line arguments
     */
    public static void main(final String[] args) {
        final MoviesServer server =
                new MoviesServer(new MoviesStore(), DEFAULT_PORT);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }
}
