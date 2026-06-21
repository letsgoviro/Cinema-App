package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.NewReleaseMovieAdapter;
import com.example.cinemaapp.adapters.PopularMovieAdapter;
import com.example.cinemaapp.adapters.TopRatedMovieAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.db.UserDbHelper;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.MovieResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * HomeActivity is the main screen after login.
 * It displays three sections of movies fetched from the TMDb API:
 * 1. Popular Movies — horizontal carousel
 * 2. Top Rated — horizontal scroll
 * 3. New Releases — 3-column grid
 *
 * KEY CONCEPTS:
 * - RecyclerView: A powerful, flexible view for displaying large lists efficiently.
 *   It "recycles" views that scroll off-screen, reusing them for new items.
 * - LayoutManager: Controls how items are arranged in a RecyclerView.
 *   LinearLayoutManager = list, GridLayoutManager = grid.
 * - Retrofit Callback: An asynchronous pattern — the network request runs on a background thread,
 *   and when the response arrives, onResponse() or onFailure() is called on the main thread.
 * - Adapter pattern: The adapter is the bridge between your data and the RecyclerView.
 *   It tells the RecyclerView how many items there are and how to display each one.
 */
public class HomeActivity extends AppCompatActivity {

    private RecyclerView rvPopularMovies, rvTopRatedMovies, rvNewReleases;
    private PopularMovieAdapter popularAdapter;
    private TopRatedMovieAdapter topRatedAdapter;
    private NewReleaseMovieAdapter newReleaseAdapter;
    private TMDbApi.MovieService movieService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        setupGreeting();
        setupRecyclerViews();
        setupBottomNav();
        loadMovies();
    }

    /**
     * Shows a personalized greeting ("Hello, John") by reading the username
     * from SharedPreferences and looking up the first name in the database.
     */
    private void setupGreeting() {
        SharedPreferences prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
        String username = prefs.getString("username", "");
        UserDbHelper dbHelper = new UserDbHelper(this);
        String firstName = dbHelper.getUserFirstName(username);

        TextView tvHello = findViewById(R.id.tvHello);
        if (!firstName.isEmpty()) {
            tvHello.setText("Hello, " + firstName);
        }
    }

    /**
     * Sets up three RecyclerViews with different LayoutManagers:
     * - Popular: horizontal list (LinearLayoutManager.HORIZONTAL)
     * - Top Rated: horizontal list
     * - New Releases: 3-column grid (GridLayoutManager with spanCount=3)
     */
    private void setupRecyclerViews() {
        movieService = TMDbApi.getMovieService();

        // Popular Movies — horizontal scrolling
        rvPopularMovies = findViewById(R.id.rvPopularMovies);
        popularAdapter = new PopularMovieAdapter();
        // LinearLayoutManager.HORIZONTAL makes the RecyclerView scroll sideways
        rvPopularMovies.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPopularMovies.setAdapter(popularAdapter);

        // Set click listener — when a popular movie is tapped, open its details
        popularAdapter.setOnItemClickListener(movie -> openMovieDetail(movie.getId()));

        // Top Rated — also horizontal
        rvTopRatedMovies = findViewById(R.id.rvTopRatedMovies);
        topRatedAdapter = new TopRatedMovieAdapter();
        rvTopRatedMovies.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvTopRatedMovies.setAdapter(topRatedAdapter);
        topRatedAdapter.setOnItemClickListener(movie -> openMovieDetail(movie.getId()));

        // New Releases — 3-column grid
        rvNewReleases = findViewById(R.id.rvNewReleases);
        newReleaseAdapter = new NewReleaseMovieAdapter();
        // GridLayoutManager(context, spanCount) — spanCount is the number of columns
        rvNewReleases.setLayoutManager(new GridLayoutManager(this, 3));
        // Disable nested scrolling so the parent ScrollView handles scrolling
        rvNewReleases.setNestedScrollingEnabled(false);
        rvNewReleases.setAdapter(newReleaseAdapter);
        newReleaseAdapter.setOnItemClickListener(movie -> openMovieDetail(movie.getId()));
    }

    /** Opens MovieDetailActivity for the given movie ID. */
    private void openMovieDetail(int movieId) {
        Intent intent = new Intent(this, MovieDetailActivity.class);
        intent.putExtra("movie_id", movieId);  // Pass the movie ID as an "extra"
        startActivity(intent);
    }

    /**
     * Sets up the bottom navigation bar with click listeners.
     * Each tab navigates to a different screen.
     */
    private void setupBottomNav() {
        // HOME is already the current screen, so no action needed for it
        findViewById(R.id.navSearch).setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));
        findViewById(R.id.navFavourites).setOnClickListener(v ->
                startActivity(new Intent(this, FavouritesActivity.class)));
        findViewById(R.id.navProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    /**
     * Makes three parallel API calls to load movies for each section.
     * Each call uses .enqueue() which runs the HTTP request on a background thread.
     *
     * Callback has two methods:
     * - onResponse(): Called when the server responds (even with an error code like 404)
     * - onFailure(): Called when the request fails entirely (no internet, timeout, etc.)
     */
    private void loadMovies() {
        // Load Popular Movies
        movieService.getPopularMovies(TMDbApi.API_KEY).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                // response.isSuccessful() = true if HTTP status code is 200-299
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    // Limit to 10 movies for the carousel
                    if (movies.size() > 10) movies = movies.subList(0, 10);
                    popularAdapter.setMovies(movies);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Failed to load popular movies", Toast.LENGTH_SHORT).show();
            }
        });

        // Load Top Rated Movies
        movieService.getTopRatedMovies(TMDbApi.API_KEY).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    if (movies.size() > 10) movies = movies.subList(0, 10);
                    topRatedAdapter.setMovies(movies);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Failed to load top rated movies", Toast.LENGTH_SHORT).show();
            }
        });

        // Load New Releases (Now Playing)
        movieService.getNowPlayingMovies(TMDbApi.API_KEY).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    if (movies.size() > 9) movies = movies.subList(0, 9);
                    newReleaseAdapter.setMovies(movies);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Failed to load new releases", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
