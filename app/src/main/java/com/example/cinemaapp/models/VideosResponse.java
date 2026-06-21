package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * VideosResponse wraps the list of videos from TMDb /movie/{id}/videos.
 */
public class VideosResponse {

    @SerializedName("results")
    private List<VideoResult> results;

    public List<VideoResult> getResults() { return results; }
}
