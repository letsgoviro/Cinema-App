package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;

/**
 * Movie model class — represents a single movie from the TMDb API.
 *
 * KEY CONCEPTS:
 * - @SerializedName: Tells Gson which JSON field name maps to this Java field.
 *   For example, "poster_path" in JSON → posterPath in Java.
 * - Gson automatically converts JSON objects into Java objects using these annotations.
 * - This class follows the "POJO" pattern (Plain Old Java Object) — just data + getters.
 */
public class Movie {

    // Each @SerializedName matches the exact key name from the TMDb JSON response
    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    // Some TMDb results use "name" instead of "title" (e.g., TV shows in trending)
    @SerializedName("name")
    private String name;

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

    @SerializedName("genre_ids")
    private int[] genreIds;

    // Getter methods — these let other classes read the private fields
    public int getId() { return id; }
    public String getOverview() { return overview; }
    public String getPosterPath() { return posterPath; }
    public String getBackdropPath() { return backdropPath; }
    public double getVoteAverage() { return voteAverage; }
    public String getReleaseDate() { return releaseDate; }
    public int[] getGenreIds() { return genreIds; }

    /** Returns the title, falling back to name if title is null (handles TV shows). */
    public String getTitle() {
        return title != null ? title : (name != null ? name : "");
    }

    /**
     * TMDb returns just the path (e.g., "/abc123.jpg").
     * We need to prepend the base URL to get a full image URL.
     * w500 = 500px wide image — good balance of quality and loading speed.
     */

    /** Returns the full URL for the movie's poster image. */
    public String getFullPosterUrl() {
        return "https://image.tmdb.org/t/p/w500" + posterPath;
    }

    /** w780 = 780px wide — used for wider backdrop images. */
    public String getFullBackdropUrl() {
        return "https://image.tmdb.org/t/p/w780" + backdropPath;
    }
}
