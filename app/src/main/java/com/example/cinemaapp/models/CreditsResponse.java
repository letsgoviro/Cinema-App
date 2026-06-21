package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * CreditsResponse wraps the cast list from TMDb /movie/{id}/credits.
 * The JSON looks like: { "id": 123, "cast": [...], "crew": [...] }
 */
public class CreditsResponse {

    @SerializedName("cast")
    private List<CastMember> cast;

    public List<CastMember> getCast() { return cast; }
}
