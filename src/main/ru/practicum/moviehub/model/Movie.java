package ru.practicum.moviehub.model;

import java.time.Year;

public class Movie {
    private static int NEXT_ID = 1;
    private static final int currentYear = Year.now().getValue() + 1;


    private final long id;
    private final String title;
    private final int year;

    public Movie(String title, int year) {
        this.id = NEXT_ID;
        this.title = title;
        this.year = year;

        NEXT_ID++;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getYear() {
        return year;
    }
}
