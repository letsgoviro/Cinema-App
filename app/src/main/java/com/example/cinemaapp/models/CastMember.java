package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;

/**
 * CastMember represents a single actor/crew member from a movie's credits.
 * Returned by the TMDb /movie/{id}/credits endpoint.
 */
public class CastMember {

    @SerializedName("id")
    private int id;

    @SerializedName("name")
    private String name;

    @SerializedName("character")
    private String character;  // The character they play in the movie

    @SerializedName("profile_path")
    private String profilePath;  // URL path to their headshot photo

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCharacter() { return character; }
    public String getProfilePath() { return profilePath; }

    /** Full URL for the actor's profile image (w185 = 185px wide — good for thumbnails). */
    public String getFullProfileUrl() {
        if (profilePath == null) return null;
        return "https://image.tmdb.org/t/p/w185" + profilePath;
    }
}
