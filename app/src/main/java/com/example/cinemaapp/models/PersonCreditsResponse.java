package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * PersonCreditsResponse wraps the movie credits for a person from TMDb /person/{id}/movie_credits.
 * Contains a "cast" list showing all movies they've appeared in.
 */
public class PersonCreditsResponse {

    @SerializedName("cast")
    private List<Movie> cast;

    public List<Movie> getCast() { return cast; }
}
