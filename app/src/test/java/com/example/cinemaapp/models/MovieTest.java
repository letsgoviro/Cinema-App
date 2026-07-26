package com.example.cinemaapp.models;

import static org.junit.Assert.assertEquals;

import com.google.gson.Gson;

import org.junit.Test;

public class MovieTest {

    private final Gson gson = new Gson();

    @Test
    public void getTitle_usesTitleFieldWhenPresent() {
        Movie movie = gson.fromJson("{\"title\":\"Inception\",\"poster_path\":\"/abc.jpg\"}", Movie.class);
        assertEquals("Inception", movie.getTitle());
    }

    @Test
    public void getTitle_fallsBackToNameForTvResults() {
        Movie movie = gson.fromJson("{\"name\":\"Breaking Bad\"}", Movie.class);
        assertEquals("Breaking Bad", movie.getTitle());
    }

    @Test
    public void getTitle_returnsEmptyStringWhenBothMissing() {
        Movie movie = gson.fromJson("{}", Movie.class);
        assertEquals("", movie.getTitle());
    }

    @Test
    public void getFullPosterUrl_prependsImageBaseUrl() {
        Movie movie = gson.fromJson("{\"poster_path\":\"/abc123.jpg\"}", Movie.class);
        assertEquals("https://image.tmdb.org/t/p/w500/abc123.jpg", movie.getFullPosterUrl());
    }

    @Test
    public void getFullBackdropUrl_prependsWiderImageBaseUrl() {
        Movie movie = gson.fromJson("{\"backdrop_path\":\"/xyz789.jpg\"}", Movie.class);
        assertEquals("https://image.tmdb.org/t/p/w780/xyz789.jpg", movie.getFullBackdropUrl());
    }
}
