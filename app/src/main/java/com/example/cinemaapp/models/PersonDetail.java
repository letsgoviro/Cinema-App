package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;

/**
 * PersonDetail represents full info about an actor from TMDb /person/{id}.
 */
public class PersonDetail {

    @SerializedName("id")
    private int id;

    @SerializedName("name")
    private String name;

    @SerializedName("biography")
    private String biography;

    @SerializedName("birthday")
    private String birthday;

    @SerializedName("place_of_birth")
    private String placeOfBirth;

    @SerializedName("profile_path")
    private String profilePath;

    @SerializedName("known_for_department")
    private String knownForDepartment;  // e.g., "Acting", "Directing"

    public int getId() { return id; }
    public String getName() { return name; }
    public String getBiography() { return biography; }
    public String getBirthday() { return birthday; }
    public String getPlaceOfBirth() { return placeOfBirth; }
    public String getKnownForDepartment() { return knownForDepartment; }

    public String getFullProfileUrl() {
        if (profilePath == null) return null;
        return "https://image.tmdb.org/t/p/w500" + profilePath;
    }
}
