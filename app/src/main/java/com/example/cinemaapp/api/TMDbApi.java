package com.example.cinemaapp.api;

import com.example.cinemaapp.models.CreditsResponse;
import com.example.cinemaapp.models.MovieDetail;
import com.example.cinemaapp.models.MovieResponse;
import com.example.cinemaapp.models.PersonCreditsResponse;
import com.example.cinemaapp.models.PersonDetail;
import com.example.cinemaapp.models.VideosResponse;

import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * TMDbApi is the central class for all network API calls.
 *
 * KEY CONCEPTS:
 * - Retrofit: A popular library that turns HTTP API calls into simple Java interface methods.
 *   You define the endpoints as interface methods with annotations (@GET, @POST, etc.),
 *   and Retrofit generates the actual HTTP code for you.
 * - GsonConverterFactory: Tells Retrofit to use Gson to automatically convert JSON → Java objects.
 * - Singleton pattern: We use a static variable to ensure only one Retrofit instance exists,
 *   which is more efficient than creating a new one for every API call.
 * - Call<T>: Represents a pending HTTP request. You execute it with .enqueue() (async)
 *   or .execute() (sync, blocks the thread — don't use on the main thread!).
 */
public class TMDbApi {

    private static final String BASE_URL = "https://api.themoviedb.org/3/";
    // TMDb API key — in production, store this securely (e.g., in gradle.properties or BuildConfig)
    public static final String API_KEY = "de6ee22513b9ec1722f4a5c34693f4bf";
    public static final String IMAGE_BASE_URL = "https://image.tmdb.org/t/p/";

    // Singleton — reuse the same Retrofit instance for all API calls
    private static Retrofit retrofit;

    /**
     * Returns the Retrofit instance, creating it if it doesn't exist yet.
     * This is called a "lazy initialization" pattern.
     */
    public static Retrofit getRetrofit() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)                                  // All URLs start with this
                    .addConverterFactory(GsonConverterFactory.create()) // Auto JSON → Java
                    .build();
        }
        return retrofit;
    }

    /** Creates and returns an implementation of the MovieService interface. */
    public static MovieService getMovieService() {
        return getRetrofit().create(MovieService.class);
    }

    /**
     * MovieService defines all the TMDb API endpoints we use.
     *
     * Each method maps to an HTTP GET request:
     * - @GET("path") defines the URL path relative to BASE_URL
     * - @Query("key") adds ?key=value to the URL
     * - @Path("id") replaces {id} in the URL path
     * - The return type Call<T> wraps the response — T is the Java class Gson will deserialize into
     */
    public interface MovieService {

        // ==================== MOVIE LISTS ====================

        /** GET /trending/movie/day — Movies trending today */
        @GET("trending/movie/day")
        Call<MovieResponse> getTrendingMovies(@Query("api_key") String apiKey);

        /**
         * GET /movie/popular — Most popular movies.
         * @param region Optional ISO 3166-1 country code (e.g. "TZ") detected via GPS,
         *               used to bias results toward what's popular in that region. Pass null to omit.
         */
        @GET("movie/popular")
        Call<MovieResponse> getPopularMovies(@Query("api_key") String apiKey, @Query("region") String region);

        /**
         * GET /movie/top_rated — Highest rated movies.
         * @param region Optional ISO 3166-1 country code, pass null to omit.
         */
        @GET("movie/top_rated")
        Call<MovieResponse> getTopRatedMovies(@Query("api_key") String apiKey, @Query("region") String region);

        /**
         * GET /movie/now_playing — Currently in theaters.
         * @param region Optional ISO 3166-1 country code, pass null to omit.
         */
        @GET("movie/now_playing")
        Call<MovieResponse> getNowPlayingMovies(@Query("api_key") String apiKey, @Query("region") String region);

        // ==================== SEARCH ====================

        /** GET /search/movie?query=batman — Search movies by title */
        @GET("search/movie")
        Call<MovieResponse> searchMovies(
                @Query("api_key") String apiKey,
                @Query("query") String query);

        // ==================== DISCOVER (FILTERING) ====================

        /**
         * GET /discover/movie — Filter movies by genre and/or year range.
         * @param genreId TMDb genre ID (e.g., 28=Action, 35=Comedy)
         * @param yearGte Release year >= this value (e.g., "2021-01-01")
         * @param yearLte Release year <= this value (e.g., "2026-12-31")
         */
        @GET("discover/movie")
        Call<MovieResponse> discoverMovies(
                @Query("api_key") String apiKey,
                @Query("with_genres") String genreId,
                @Query("primary_release_date.gte") String yearGte,
                @Query("primary_release_date.lte") String yearLte,
                @Query("sort_by") String sortBy,
                @Query("region") String region);

        // ==================== MOVIE DETAILS ====================

        /** GET /movie/{id} — Full details for a single movie */
        @GET("movie/{movie_id}")
        Call<MovieDetail> getMovieDetails(
                @Path("movie_id") int movieId,
                @Query("api_key") String apiKey);

        /** GET /movie/{id}/credits — Cast and crew for a movie */
        @GET("movie/{movie_id}/credits")
        Call<CreditsResponse> getMovieCredits(
                @Path("movie_id") int movieId,
                @Query("api_key") String apiKey);

        /** GET /movie/{id}/videos — Trailers and other videos */
        @GET("movie/{movie_id}/videos")
        Call<VideosResponse> getMovieVideos(
                @Path("movie_id") int movieId,
                @Query("api_key") String apiKey);

        // ==================== PERSON DETAILS ====================

        /** GET /person/{id} — Actor biography and personal details */
        @GET("person/{person_id}")
        Call<PersonDetail> getPersonDetails(
                @Path("person_id") int personId,
                @Query("api_key") String apiKey);

        /** GET /person/{id}/movie_credits — All movies a person has appeared in */
        @GET("person/{person_id}/movie_credits")
        Call<PersonCreditsResponse> getPersonMovieCredits(
                @Path("person_id") int personId,
                @Query("api_key") String apiKey);
    }
}
