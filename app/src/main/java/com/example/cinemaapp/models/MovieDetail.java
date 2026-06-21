package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * MovieDetail contains the full details for a single movie.
 * This is from the /movie/{id} endpoint which returns more info than the list endpoints.
 */
public class MovieDetail {

    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("overview")
    private String overview;

    @SerializedName("poster_path")
    private String posterPath;

    @SerializedName("backdrop_path")
    private String backdropPath;

    @SerializedName("vote_average")
    private double voteAverage;

    @SerializedName("release_date")
    private String releaseDate;

    @SerializedName("runtime")
    private int runtime;  // Duration in minutes

    @SerializedName("genres")
    private List<Genre> genres;  // Full genre objects (not just IDs)

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getOverview() { return overview; }
    public String getPosterPath() { return posterPath; }
    public String getBackdropPath() { return backdropPath; }
    public double getVoteAverage() { return voteAverage; }
    public String getReleaseDate() { return releaseDate; }
    public int getRuntime() { return runtime; }
    public List<Genre> getGenres() { return genres; }

    public String getFullBackdropUrl() {
        return "https://image.tmdb.org/t/p/w780" + backdropPath;
    }

    public String getFullPosterUrl() {
        return "https://image.tmdb.org/t/p/w500" + posterPath;
    }

    /**
     * Joins all genre names into a comma-separated string.
     * E.g., "Action, Adventure, Sci-Fi"
     */
    public String getGenreString() {
        if (genres == null || genres.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < genres.size(); i++) {
            sb.append(genres.get(i).getName());
            if (i < genres.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    /** Inner class representing a genre object like { "id": 28, "name": "Action" } */
    public static class Genre {
        @SerializedName("id")
        private int id;
        @SerializedName("name")
        private String name;

        public int getId() { return id; }
        public String getName() { return name; }
    }
}
