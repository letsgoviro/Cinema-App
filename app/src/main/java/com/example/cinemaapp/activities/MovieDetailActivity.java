package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.CastAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.db.UserDbHelper;
import com.example.cinemaapp.models.CastMember;
import com.example.cinemaapp.models.CreditsResponse;
import com.example.cinemaapp.models.MovieDetail;
import com.example.cinemaapp.models.VideoResult;
import com.example.cinemaapp.models.VideosResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * MovieDetailActivity — Displays full details about a single movie.
 *
 * =====================================================================
 * HOW THIS ACTIVITY GETS ITS DATA (The Intent Extras Pattern)
 * =====================================================================
 *
 * When another Activity (e.g., HomeActivity) wants to open this screen, it creates an Intent
 * and attaches the movie ID as an "extra":
 *
 *     Intent intent = new Intent(context, MovieDetailActivity.class);
 *     intent.putExtra("movie_id", movie.getId());
 *     startActivity(intent);
 *
 * This Activity then reads that extra in onCreate():
 *     int movieId = getIntent().getIntExtra("movie_id", -1);
 *
 * Think of Intent extras like putting a letter in an envelope:
 * - The sender puts data IN (putExtra)
 * - The receiver takes data OUT (getIntExtra, getStringExtra, etc.)
 * - The second argument (-1) is a default value if the key doesn't exist
 *
 * =====================================================================
 * NETWORK CALLS WITH RETROFIT CALLBACKS
 * =====================================================================
 *
 * We make THREE separate API calls on this screen:
 * 1. getMovieDetails() — The movie's title, overview, rating, genres, release date
 * 2. getMovieCredits() — The cast list (actors, their photos, character names)
 * 3. getMovieVideos() — Trailers and other video links
 *
 * Each call uses .enqueue() which is ASYNCHRONOUS:
 * - It sends the HTTP request on a BACKGROUND thread (so the UI doesn't freeze)
 * - When the response comes back, it calls onResponse() on the MAIN thread
 * - If the network fails, it calls onFailure() on the MAIN thread
 *
 * WHY three separate calls? TMDb's API separates this data into different endpoints.
 * We could use "append_to_response" to combine them, but separate calls are clearer
 * for learning and each response maps to its own Java model class.
 *
 * =====================================================================
 * FAVOURITE FUNCTIONALITY (SQLite + SharedPreferences)
 * =====================================================================
 *
 * The favourite toggle uses TWO storage mechanisms together:
 * - SharedPreferences: Stores the logged-in username (lightweight key-value pairs)
 * - SQLite (UserDbHelper): Stores the actual favourites list (relational data)
 *
 * When the user taps the heart/star button:
 * 1. We read the username from SharedPreferences
 * 2. We check if this movie is already a favourite (UserDbHelper.isFavourite)
 * 3. If yes → remove it; if no → add it
 * 4. We update the button icon to reflect the new state
 */
public class MovieDetailActivity extends AppCompatActivity {

    // A tag for Log messages — helps filter this activity's logs in Logcat
    private static final String TAG = "MovieDetailActivity";

    // ==================== VIEW REFERENCES ====================
    // These are the UI elements we need to update with movie data
    private ImageView ivBackdrop, ivPlayIcon, btnFavourite;
    private TextView tvMovieTitle, tvRating, tvGenre, tvReleaseDate, tvDescription;
    private TextView tvWatchTrailer;
    private RecyclerView rvCast;

    // ==================== DATA & HELPERS ====================
    private CastAdapter castAdapter;
    private UserDbHelper dbHelper;
    private int movieId;
    private String currentUsername;

    // Stores the YouTube trailer URL once we fetch it from the API
    private String trailerUrl = null;
    // Stores movie title for passing to TrailerActivity
    private String movieTitle = "";
    // Stores backdrop URL for passing to TrailerActivity
    private String backdropUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_detail);

        /*
         * STEP 1: Retrieve the movie ID from the Intent that started this Activity.
         *
         * getIntent() returns the Intent that was used to launch this Activity.
         * getIntExtra("movie_id", -1) reads the integer stored under the key "movie_id".
         * If the key doesn't exist (e.g., someone launched this Activity without the extra),
         * it returns -1 as a safe default. We check for -1 to handle this error case.
         */
        movieId = getIntent().getIntExtra("movie_id", -1);
        if (movieId == -1) {
            // Safety check — if no movie ID was passed, we can't show anything useful
            Toast.makeText(this, "Error: No movie ID provided", Toast.LENGTH_SHORT).show();
            finish();  // Close this Activity and go back
            return;
        }

        /*
         * STEP 2: Get the logged-in username from SharedPreferences.
         *
         * SharedPreferences is Android's simple key-value storage. It persists across app restarts
         * and is perfect for small pieces of data like user preferences and login state.
         * We stored the username during login — now we read it to check favourites.
         */
        SharedPreferences prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
        currentUsername = prefs.getString("username", "");

        // STEP 3: Initialize everything
        dbHelper = new UserDbHelper(this);
        initViews();
        setupCastRecyclerView();
        setupClickListeners();
        setupBottomNavigation();

        // STEP 4: Make network calls to load movie data
        loadMovieDetails();
        loadMovieCredits();
        loadMovieVideos();

        // STEP 5: Set initial favourite state
        updateFavouriteIcon();
    }

    /**
     * Finds all the views in the layout by their IDs and stores references.
     *
     * findViewById() traverses the view hierarchy to find a view with the matching ID.
     * This is relatively expensive, so we do it ONCE here and store the results
     * in instance variables. This way, we can access the views quickly later.
     */
    private void initViews() {
        ivBackdrop = findViewById(R.id.ivBackdrop);
        ivPlayIcon = findViewById(R.id.ivPlayIcon);
        btnFavourite = findViewById(R.id.btnFavourite);
        tvMovieTitle = findViewById(R.id.tvMovieTitle);
        tvRating = findViewById(R.id.tvRating);
        tvGenre = findViewById(R.id.tvGenre);
        tvReleaseDate = findViewById(R.id.tvReleaseDate);
        tvDescription = findViewById(R.id.tvDescription);
        tvWatchTrailer = findViewById(R.id.tvWatchTrailer);
        rvCast = findViewById(R.id.rvCast);
    }

    /**
     * Sets up the RecyclerView for the horizontal cast list.
     *
     * LinearLayoutManager.HORIZONTAL tells the RecyclerView to scroll horizontally.
     * By default, RecyclerView scrolls vertically — you must explicitly set horizontal.
     * The third parameter (false) means don't reverse the layout direction.
     */
    private void setupCastRecyclerView() {
        castAdapter = new CastAdapter();
        rvCast.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvCast.setAdapter(castAdapter);
    }

    /**
     * Sets up click listeners for interactive elements.
     *
     * CLICK LISTENER PATTERNS:
     * We use anonymous inner classes (new View.OnClickListener() { ... }) which is
     * the traditional Java approach. Alternatively, you could use lambda expressions
     * (v -> { ... }) if your minSdk >= 24 or you have desugaring enabled.
     */
    private void setupClickListeners() {
        // "WATCH TRAILER" text and play icon both open the trailer screen
        View.OnClickListener openTrailer = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTrailerActivity();
            }
        };
        tvWatchTrailer.setOnClickListener(openTrailer);
        ivPlayIcon.setOnClickListener(openTrailer);

        // Favourite toggle button — adds/removes from SQLite database
        btnFavourite.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleFavourite();
            }
        });
    }

    // ==================== NETWORK CALLS ====================

    /**
     * Fetches complete movie details from TMDb API.
     *
     * ANATOMY OF A RETROFIT CALL:
     * 1. TMDbApi.getMovieService() — Returns an implementation of the MovieService interface
     * 2. .getMovieDetails(movieId, API_KEY) — Builds the HTTP request (doesn't send it yet!)
     *    This returns a Call<MovieDetail> object — a pending request.
     * 3. .enqueue(callback) — Actually sends the request asynchronously.
     *    enqueue = "put in the queue" — the request will be executed when a thread is available.
     *
     * THE CALLBACK:
     * - onResponse() is called when we get ANY HTTP response (even 404 errors!)
     *   That's why we check response.isSuccessful() — this returns true only for 2xx status codes.
     * - onFailure() is called when the request completely fails (no internet, DNS error, timeout).
     *
     * BOTH callbacks run on the MAIN (UI) thread, so it's safe to update views directly.
     */
    private void loadMovieDetails() {
        TMDbApi.getMovieService().getMovieDetails(movieId, TMDbApi.API_KEY)
                .enqueue(new Callback<MovieDetail>() {
                    @Override
                    public void onResponse(Call<MovieDetail> call, Response<MovieDetail> response) {
                        /*
                         * response.isSuccessful() — HTTP status 200-299
                         * response.body() — The deserialized Java object (MovieDetail)
                         *   Gson automatically converted the JSON response into a MovieDetail object
                         *   using the @SerializedName annotations in the model class.
                         */
                        if (response.isSuccessful() && response.body() != null) {
                            displayMovieDetails(response.body());
                        } else {
                            // HTTP error (4xx or 5xx) — API key invalid, movie not found, etc.
                            Log.e(TAG, "API error: " + response.code());
                            Toast.makeText(MovieDetailActivity.this,
                                    "Failed to load movie details", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<MovieDetail> call, Throwable t) {
                        /*
                         * Network failure — no internet, server unreachable, timeout, etc.
                         * The Throwable 't' contains the specific error (IOException, etc.)
                         * We log it for debugging and show a user-friendly message.
                         */
                        Log.e(TAG, "Network error loading details: " + t.getMessage());
                        Toast.makeText(MovieDetailActivity.this,
                                "Network error. Check your connection.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Fetches the cast list for this movie.
     * Same pattern as loadMovieDetails() — async Retrofit call with a Callback.
     */
    private void loadMovieCredits() {
        TMDbApi.getMovieService().getMovieCredits(movieId, TMDbApi.API_KEY)
                .enqueue(new Callback<CreditsResponse>() {
                    @Override
                    public void onResponse(Call<CreditsResponse> call, Response<CreditsResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<CastMember> cast = response.body().getCast();
                            if (cast != null && !cast.isEmpty()) {
                                /*
                                 * Limit to first 15 cast members — movies can have 50+ actors,
                                 * but showing all of them would be overwhelming. The most important
                                 * actors are listed first in the API response.
                                 *
                                 * subList(fromIndex, toIndex) creates a VIEW of the original list
                                 * (not a copy), which is memory-efficient.
                                 * Math.min() prevents IndexOutOfBoundsException if there are < 15 actors.
                                 */
                                int limit = Math.min(cast.size(), 15);
                                castAdapter.setCast(cast.subList(0, limit));
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<CreditsResponse> call, Throwable t) {
                        Log.e(TAG, "Failed to load credits: " + t.getMessage());
                        // Not showing a Toast here — cast is supplementary info,
                        // the user can still view the movie details without it.
                    }
                });
    }

    /**
     * Fetches videos (trailers, teasers) for this movie.
     *
     * We look for a YouTube trailer specifically because:
     * 1. YouTube is the most common source for movie trailers on TMDb
     * 2. We can construct a playable URL from just the video "key"
     * 3. Every Android device can open YouTube URLs (either in the YouTube app or browser)
     */
    private void loadMovieVideos() {
        TMDbApi.getMovieService().getMovieVideos(movieId, TMDbApi.API_KEY)
                .enqueue(new Callback<VideosResponse>() {
                    @Override
                    public void onResponse(Call<VideosResponse> call, Response<VideosResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<VideoResult> videos = response.body().getResults();
                            if (videos != null) {
                                /*
                                 * Search through all videos to find an official YouTube trailer.
                                 * We prioritize "Trailer" type over "Teaser" or "Clip" because
                                 * official trailers give the best movie preview.
                                 *
                                 * The search uses .equalsIgnoreCase() for case-insensitive
                                 * comparison — APIs might return "YouTube" or "youtube".
                                 */
                                for (VideoResult video : videos) {
                                    if ("YouTube".equalsIgnoreCase(video.getSite())
                                            && "Trailer".equalsIgnoreCase(video.getType())) {
                                        trailerUrl = video.getYouTubeUrl();
                                        break;  // Found it — stop searching
                                    }
                                }
                                // If no official trailer found, fall back to any YouTube video
                                if (trailerUrl == null) {
                                    for (VideoResult video : videos) {
                                        if ("YouTube".equalsIgnoreCase(video.getSite())) {
                                            trailerUrl = video.getYouTubeUrl();
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<VideosResponse> call, Throwable t) {
                        Log.e(TAG, "Failed to load videos: " + t.getMessage());
                    }
                });
    }

    // ==================== UI UPDATES ====================

    /**
     * Populates the UI with movie data after the API call succeeds.
     *
     * This method is called from onResponse() which runs on the main thread,
     * so it's safe to update views directly. If we tried to update views from
     * a background thread, we'd get a CalledFromWrongThreadException.
     */
    private void displayMovieDetails(MovieDetail movie) {
        // Store data we'll need later for the Trailer Activity
        movieTitle = movie.getTitle();
        backdropUrl = movie.getFullBackdropUrl();

        // Set text fields
        tvMovieTitle.setText(movie.getTitle());
        tvDescription.setText(movie.getOverview());
        tvGenre.setText(movie.getGenreString());

        // Format the rating with a star emoji for visual appeal
        String ratingText = "⭐ " + String.format("%.1f", movie.getVoteAverage());
        tvRating.setText(ratingText);

        // Format the release date (API returns "YYYY-MM-DD", we show it more readably)
        tvReleaseDate.setText(formatReleaseDate(movie.getReleaseDate()));

        /*
         * Load the backdrop image using Glide.
         *
         * .placeholder() shows while the image downloads (better UX than blank space)
         * .error() shows if the download fails (so the user sees something, not blank)
         * .into(ivBackdrop) tells Glide which ImageView to put the loaded image into
         *
         * Glide automatically:
         * - Downloads on a background thread
         * - Caches the result (won't re-download if you revisit this screen)
         * - Handles Activity lifecycle (cancels the request if Activity is destroyed)
         */
        Glide.with(this)
                .load(movie.getFullBackdropUrl())
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(ivBackdrop);
    }

    /**
     * Formats a date string from "YYYY-MM-DD" to a more readable format.
     * Returns the raw string if parsing fails (defensive programming).
     */
    private String formatReleaseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "Unknown";
        try {
            // Split "2026-07-12" into ["2026", "07", "12"]
            String[] parts = dateStr.split("-");
            if (parts.length == 3) {
                int day = Integer.parseInt(parts[2]);
                int month = Integer.parseInt(parts[1]);
                int year = Integer.parseInt(parts[0]);
                String[] months = {"January", "February", "March", "April", "May", "June",
                        "July", "August", "September", "October", "November", "December"};
                // Add ordinal suffix (1st, 2nd, 3rd, 4th, etc.)
                String suffix = getDaySuffix(day);
                return day + suffix + " " + months[month - 1] + " " + year;
            }
        } catch (Exception e) {
            // If anything goes wrong parsing, just return the original string
            Log.w(TAG, "Date parse failed: " + e.getMessage());
        }
        return dateStr;
    }

    /**
     * Returns the ordinal suffix for a day number (1st, 2nd, 3rd, 4th, etc.)
     * English ordinal rules:
     * - 11th, 12th, 13th are exceptions (not 11st, 12nd, 13rd)
     * - Otherwise: 1→st, 2→nd, 3→rd, everything else→th
     */
    private String getDaySuffix(int day) {
        if (day >= 11 && day <= 13) return "th";
        switch (day % 10) {
            case 1: return "st";
            case 2: return "nd";
            case 3: return "rd";
            default: return "th";
        }
    }

    // ==================== FAVOURITE LOGIC ====================

    /**
     * Toggles the favourite state for this movie.
     *
     * FLOW:
     * 1. Check if this movie is already a favourite using SQLite query
     * 2. If yes → remove it from the database
     * 3. If no → add it to the database
     * 4. Update the icon to reflect the new state
     * 5. Show a Toast confirmation so the user knows the action worked
     */
    private void toggleFavourite() {
        if (currentUsername.isEmpty()) {
            Toast.makeText(this, "Please log in to save favourites", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dbHelper.isFavourite(currentUsername, movieId)) {
            // Currently a favourite → remove it
            dbHelper.removeFavourite(currentUsername, movieId);
            Toast.makeText(this, "Removed from favourites", Toast.LENGTH_SHORT).show();
        } else {
            // Not a favourite → add it
            // We need the movie title and poster path for the favourites list display
            String title = tvMovieTitle.getText().toString();
            // Construct poster path from movieId — we'll get the actual path from the MovieDetail
            dbHelper.addFavourite(currentUsername, movieId, title, "");
            Toast.makeText(this, "Added to favourites", Toast.LENGTH_SHORT).show();
        }

        // Update the heart/star icon appearance
        updateFavouriteIcon();
    }

    /**
     * Updates the favourite button icon based on the current database state.
     *
     * We use Android's built-in star drawables:
     * - btn_star_big_on = filled yellow star (is a favourite)
     * - btn_star_big_off = empty star outline (not a favourite)
     *
     * setImageResource() replaces the current image in the ImageView.
     */
    private void updateFavouriteIcon() {
        if (currentUsername.isEmpty()) return;

        if (dbHelper.isFavourite(currentUsername, movieId)) {
            btnFavourite.setImageResource(android.R.drawable.btn_star_big_on);
        } else {
            btnFavourite.setImageResource(android.R.drawable.btn_star_big_off);
        }
    }

    /**
     * Called when the Activity returns to the foreground (e.g., after coming back
     * from CastDetailActivity). We refresh the favourite state in case it changed
     * in another screen, though in this app that's unlikely.
     */
    @Override
    protected void onResume() {
        super.onResume();
        updateFavouriteIcon();
    }

    // ==================== NAVIGATION ====================

    /**
     * Opens the TrailerActivity to show/play the movie's trailer.
     *
     * We pass data via Intent extras:
     * - movie_title: Displayed as a heading in the trailer screen
     * - trailer_url: The YouTube URL to open when the user taps "play"
     * - backdrop_url: Used as a thumbnail image on the trailer screen
     *
     * If no trailer was found (trailerUrl is null), we inform the user
     * instead of navigating to an empty screen.
     */
    private void openTrailerActivity() {
        if (trailerUrl == null) {
            Toast.makeText(this, "No trailer available for this movie", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, TrailerActivity.class);
        intent.putExtra("movie_title", movieTitle);
        intent.putExtra("trailer_url", trailerUrl);
        intent.putExtra("backdrop_url", backdropUrl);
        startActivity(intent);
    }

    /**
     * Sets up the bottom navigation bar click listeners.
     *
     * Each nav item opens its corresponding Activity. We use finish() after
     * startActivity() for the current screen's tab to prevent stacking
     * duplicate Activities in the back stack.
     *
     * NOTE: In a production app, you'd use a BottomNavigationView (Material component)
     * or Jetpack Navigation for proper back stack handling. This manual approach
     * is simpler for learning but doesn't handle the back stack perfectly.
     */
    private void setupBottomNavigation() {
        findViewById(R.id.navHome).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MovieDetailActivity.this, HomeActivity.class));
                finish();
            }
        });

        findViewById(R.id.navSearch).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MovieDetailActivity.this, SearchActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
        });

        findViewById(R.id.navFavourites).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MovieDetailActivity.this, FavouritesActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
        });

        findViewById(R.id.navProfile).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MovieDetailActivity.this, ProfileActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
        });
    }
}
