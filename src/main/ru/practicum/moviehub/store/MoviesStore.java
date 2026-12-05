package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MoviesStore {

    /** Movies indexed by ID in insertion order. */
    private final Map<Long, Movie> movies = new LinkedHashMap<>();

    /**
     * Stores a movie by ID, replacing any previous entry for that ID.
     *
     * @param movie movie to store
     */
    public void add(final Movie movie) {
        movies.put(movie.getId(), movie);
    }

    /**
     * Returns a snapshot of the movies in insertion order.
     *
     * @return list of stored movies
     */
    public List<Movie> findAll() {
        return new ArrayList<>(movies.values());
    }

    /**
     * Looks up a movie by its catalog ID.
     *
     * @param id catalog ID
     * @return the movie, or null if the ID is absent
     */
    public Movie findById(final long id) {
        return movies.get(id);
    }

    /**
     * Removes a movie by its catalog ID.
     *
     * @param id catalog ID
     * @return the removed movie, or an empty result if the ID is absent
     */
    public Optional<Movie> remove(final long id) {
        return Optional.ofNullable(movies.remove(id));
    }

    /** Removes all movies from the store. */
    public void clear() {
        movies.clear();
    }

    /**
     * Returns the underlying map, which can be updated by the caller.
     *
     * @return the live map of movies keyed by ID
     */
    public Map<Long, Movie> getMovies() {
        return movies;
    }
}
