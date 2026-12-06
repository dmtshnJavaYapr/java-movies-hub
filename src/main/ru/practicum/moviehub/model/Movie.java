package ru.practicum.moviehub.model;

public class Movie {
    /** ID to assign to the next movie. */
    private static int nextId = 1;

    /** Catalog identifier. */
    private final long id;
    /** Movie title. */
    private final String title;
    /** Release year. */
    private final int year;

    /**
     * Creates a movie with a newly assigned catalog ID.
     *
     * @param movieTitle movie title
     * @param releaseYear release year
     */
    public Movie(final String movieTitle, final int releaseYear) {
        id = nextId;
        title = movieTitle;
        year = releaseYear;

        nextId++;
    }

    /**
     * Returns the catalog ID.
     *
     * @return the catalog ID
     */
    public long getId() {
        return id;
    }

    /**
     * Returns the movie title.
     *
     * @return the movie title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the release year.
     *
     * @return the release year
     */
    public int getYear() {
        return year;
    }
}
