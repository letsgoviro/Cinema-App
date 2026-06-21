package com.example.cinemaapp.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * MovieResponse wraps the list of movies returned by TMDb API.
 * TMDb responses look like: { "results": [...], "page": 1, "total_pages": 500 }
 * This class maps to that outer structure.
 *
 * KEY CONCEPTS:
 * - API responses often wrap arrays in an outer object with metadata (page, total_pages).
 * - Gson can automatically parse JSON arrays into Java List<T> objects.
 */
public class MovieResponse {

    @SerializedName("results")
    private List<Movie> results;  // The actual list of movies

    @SerializedName("page")
    private int page;             // Current page number

    @SerializedName("total_pages")
    private int totalPages;       // How many pages of results exist

    public List<Movie> getResults() { return results; }
    public int getPage() { return page; }
    public int getTotalPages() { return totalPages; }
}
