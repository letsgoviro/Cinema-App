package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;

/**
 * VideoResult represents a single video (trailer, teaser, etc.) from TMDb.
 * We filter for type="Trailer" and site="YouTube" to get the official trailer.
 */
public class VideoResult {

    @SerializedName("key")
    private String key;  // YouTube video ID (e.g., "dQw4w9WgXcQ")

    @SerializedName("name")
    private String name;

    @SerializedName("site")
    private String site;  // Usually "YouTube"

    @SerializedName("type")
    private String type;  // "Trailer", "Teaser", "Clip", etc.

    public String getKey() { return key; }
    public String getName() { return name; }
    public String getSite() { return site; }
    public String getType() { return type; }

    /** Builds the full YouTube URL from the video key. */
    public String getYouTubeUrl() {
        return "https://www.youtube.com/watch?v=" + key;
    }
}
