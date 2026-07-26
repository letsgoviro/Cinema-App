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
import com.example.cinemaapp.location.LocationRegionHelper;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.MovieResponse;

import java.util.List;

import androidx.annotation.NonNull;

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
    private UserDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        dbHelper = new UserDbHelper(this);

        setupGreeting();
        setupRecyclerViews();
        setupBottomNav();
        setupTopBarSearch();
        setupSeeAllLinks();
        setupRegionDetection();
        loadMovies();
    }

    /**
     * Requests location permission (if not already granted) so movie results can be
     * personalised to the user's region. If the region is detected while this screen is
     * open, the movie lists are reloaded so the change takes effect immediately.
     */
    private void setupRegionDetection() {
        if (LocationRegionHelper.hasLocationPermission(this)) {
            LocationRegionHelper.detectRegion(this, (region, language) -> {
                if (region != null) loadMovies();
            });
        } else {
            LocationRegionHelper.requestLocationPermission(this);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationRegionHelper.getPermissionRequestCode()
                && LocationRegionHelper.hasLocationPermission(this)) {
            LocationRegionHelper.detectRegion(this, (region, language) -> {
                if (region != null) loadMovies();
            });
        }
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

    /** Wires the magnifying-glass icon in the top bar to open SearchActivity. */
    private void setupTopBarSearch() {
        findViewById(R.id.btnHomeSearch).setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));
    }

    /** Wires each section's "See All" link to open the full grid for that category. */
    private void setupSeeAllLinks() {
        findViewById(R.id.tvSeeAllPopular).setOnClickListener(v ->
                openSeeAll("popular", getString(R.string.popular_movies)));
        findViewById(R.id.tvSeeAllTopRated).setOnClickListener(v ->
                openSeeAll("top_rated", getString(R.string.top_rated)));
        findViewById(R.id.tvSeeAllNewReleases).setOnClickListener(v ->
                openSeeAll("now_playing", getString(R.string.new_releases)));
    }

    /** Opens SeeAllActivity for the given TMDb category and display title. */
    private void openSeeAll(String category, String title) {
        Intent intent = new Intent(this, SeeAllActivity.class);
        intent.putExtra("category", category);
        intent.putExtra("title", title);
        startActivity(intent);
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
        // GPS-detected region (e.g. "TZ"), or null if not yet known — Retrofit omits null @Query params
        String region = LocationRegionHelper.getSavedRegion(this);

        // Load Popular Movies
        movieService.getPopularMovies(TMDbApi.API_KEY, region).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                // response.isSuccessful() = true if HTTP status code is 200-299
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    // Limit to 10 movies for the carousel
                    if (movies.size() > 10) movies = movies.subList(0, 10);
                    popularAdapter.setMovies(movies);
                    dbHelper.cacheMovies("popular", movies);
                } else {
                    showCachedMovies("popular", popularAdapter);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Offline — showing saved popular movies", Toast.LENGTH_SHORT).show();
                showCachedMovies("popular", popularAdapter);
            }
        });

        // Load Top Rated Movies
        movieService.getTopRatedMovies(TMDbApi.API_KEY, region).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    if (movies.size() > 10) movies = movies.subList(0, 10);
                    topRatedAdapter.setMovies(movies);
                    dbHelper.cacheMovies("top_rated", movies);
                } else {
                    showCachedMovies("top_rated", topRatedAdapter);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Offline — showing saved top rated movies", Toast.LENGTH_SHORT).show();
                showCachedMovies("top_rated", topRatedAdapter);
            }
        });

        // Load New Releases (Now Playing)
        movieService.getNowPlayingMovies(TMDbApi.API_KEY, region).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    if (movies.size() > 9) movies = movies.subList(0, 9);
                    newReleaseAdapter.setMovies(movies);
                    dbHelper.cacheMovies("now_playing", movies);
                } else {
                    showCachedMovies("now_playing", newReleaseAdapter);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(HomeActivity.this, "Offline — showing saved new releases", Toast.LENGTH_SHORT).show();
                showCachedMovies("now_playing", newReleaseAdapter);
            }
        });
    }

    /** Falls back to the last cached list for a section when the live API call fails. */
    private void showCachedMovies(String category, PopularMovieAdapter adapter) {
        List<Movie> cached = dbHelper.getCachedMovies(category);
        if (!cached.isEmpty()) adapter.setMovies(cached);
    }

    private void showCachedMovies(String category, TopRatedMovieAdapter adapter) {
        List<Movie> cached = dbHelper.getCachedMovies(category);
        if (!cached.isEmpty()) adapter.setMovies(cached);
    }

    private void showCachedMovies(String category, NewReleaseMovieAdapter adapter) {
        List<Movie> cached = dbHelper.getCachedMovies(category);
        if (!cached.isEmpty()) adapter.setMovies(cached);
    }
}
