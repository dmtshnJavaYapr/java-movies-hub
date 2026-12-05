package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MoviesStore {
    private final Map<Long, Movie> movies = new LinkedHashMap<>();

    public synchronized void add(Movie movie) {
        movies.put(movie.getId(), movie);
    }

    public synchronized List<Movie> findAll() {
        return new ArrayList<>(movies.values());
    }

    public synchronized Optional<Movie> findById(long id) {
        return Optional.ofNullable(movies.get(id));
    }

    public synchronized Optional<Movie> remove(long id) {
        return Optional.ofNullable(movies.remove(id));
    }

    public synchronized void clear() {
        movies.clear();
    }
}
