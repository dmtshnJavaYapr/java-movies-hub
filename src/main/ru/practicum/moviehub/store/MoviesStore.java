package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MoviesStore {

    private final Map<Long, Movie> movies = new LinkedHashMap<>();

    public void add(Movie movie) {
        movies.put(movie.getId(), movie);
    }

    public List<Movie> findAll() {
        return new ArrayList<>(movies.values());
    }

    public Movie findById(long id) {
        return movies.get(id);
    }

    public Optional<Movie> remove(long id) {
        return Optional.ofNullable(movies.remove(id));
    }

    public void clear() {
        movies.clear();
    }

    public Map<Long, Movie> getMovies() {
        return movies;
    }
}
