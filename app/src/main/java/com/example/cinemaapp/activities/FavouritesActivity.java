package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.FavouritesAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.db.UserDbHelper;
import com.example.cinemaapp.models.VideoResult;
import com.example.cinemaapp.models.VideosResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * FavouritesActivity displays the user's saved favourite movies.
 *
 * KEY CONCEPTS DEMONSTRATED:
 *
 * 1. SHARED PREFERENCES — Lightweight key-value storage:
 *    SharedPreferences stores simple data (strings, booleans, ints) that persists
 *    across app restarts. It's ideal for user session data like "who is logged in."
 *    NOT suitable for large data — use SQLite (like UserDbHelper) for that.
 *    Data is stored in an XML file on the device's internal storage.
 *
 * 2. SQLITE + CURSOR — Querying the local database:
 *    UserDbHelper.getFavourites() runs a SQL query and returns a Cursor.
 *    A Cursor is a pointer to the result rows — you navigate it row by row.
 *    ALWAYS close Cursors when done to prevent memory leaks!
 *
 * 3. RECYCLERVIEW + ADAPTER — Efficient list display:
 *    RecyclerView recycles off-screen item views to display new items.
 *    The Adapter bridges data (Cursor) and UI (item views).
 *    LinearLayoutManager arranges items in a vertical scrollable list.
 *
 * 4. INTERFACE CALLBACKS — Handling adapter button clicks:
 *    The adapter defines an interface (OnFavouriteActionListener) with methods
 *    for each action. This Activity implements it, receiving callbacks when
 *    buttons are clicked. This keeps business logic in the Activity, not the adapter.
 *
 * 5. INTENT NAVIGATION — Moving between screens:
 *    Intents tell Android "I want to go to this Activity" or "I want to send data."
 *    FLAG_ACTIVITY_CLEAR_TOP prevents duplicate activities on the back stack.
 */
public class FavouritesActivity extends AppCompatActivity
        implements FavouritesAdapter.OnFavouriteActionListener {

    private static final String TAG = "FavouritesActivity";

    // UI references
    private RecyclerView rvFavourites;
    private TextView tvEmptyState;

    // Data layer
    private UserDbHelper dbHelper;
    private FavouritesAdapter adapter;

    // Current logged-in username, read from SharedPreferences
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favourites);

        // Step 1: Read the logged-in username from SharedPreferences
        // SharedPreferences "cinema_prefs" is shared across the entire app.
        // MODE_PRIVATE means only this app can access this preferences file.
        SharedPreferences prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
        username = prefs.getString("username", "");

        // Step 2: Initialize views and database helper
        initViews();
        dbHelper = new UserDbHelper(this);

        // Step 3: Set up the RecyclerView with adapter
        setupRecyclerView();

        // Step 4: Set up bottom navigation
        setupBottomNav();
    }

    /**
     * onResume() is called every time the Activity becomes visible to the user.
     * This includes:
     * - First time the Activity is shown (after onCreate)
     * - Returning from another Activity (e.g., coming back from TrailerActivity)
     *
     * We refresh the favourites list here so that if the user removed a favourite
     * while on another screen, the list is up-to-date when they return.
     */
    @Override
    protected void onResume() {
        super.onResume();
        loadFavourites();
    }

    /**
     * Connects Java variables to XML layout views.
     */
    private void initViews() {
        rvFavourites = findViewById(R.id.rvFavourites);
        tvEmptyState = findViewById(R.id.tvEmptyState);
    }

    /**
     * Configures the RecyclerView with a layout manager and adapter.
     *
     * LAYOUT MANAGER determines how items are arranged:
     * - LinearLayoutManager: vertical or horizontal list (one item per row/column)
     * - GridLayoutManager: grid of items (multiple columns)
     * - StaggeredGridLayoutManager: Pinterest-style varying heights
     *
     * We use LinearLayoutManager (vertical) because each favourite card is full-width.
     */
    private void setupRecyclerView() {
        rvFavourites.setLayoutManager(new LinearLayoutManager(this));

        // Create the adapter with an empty cursor initially
        // We pass 'this' as the listener because FavouritesActivity implements
        // OnFavouriteActionListener (see the 'implements' clause in the class declaration)
        Cursor cursor = dbHelper.getFavourites(username);
        adapter = new FavouritesAdapter(cursor, this);
        rvFavourites.setAdapter(adapter);
    }

    /**
     * Queries the database for the user's favourites and refreshes the UI.
     *
     * DATABASE QUERY FLOW:
     * 1. dbHelper.getFavourites(username) runs: SELECT * FROM favourites WHERE user_username = ?
     * 2. Returns a Cursor pointing to matching rows
     * 3. adapter.swapCursor() gives the new data to the adapter
     * 4. The adapter calls notifyDataSetChanged() → RecyclerView refreshes visible items
     *
     * EMPTY STATE HANDLING:
     * When there are no favourites, we hide the RecyclerView and show a friendly message.
     * This is better UX than showing a blank white screen — the user knows what's happening.
     */
    private void loadFavourites() {
        Cursor cursor = dbHelper.getFavourites(username);

        // Show empty state if no favourites exist
        if (cursor.getCount() == 0) {
            rvFavourites.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvFavourites.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
        }

        // Swap the old cursor with the fresh one
        adapter.swapCursor(cursor);
    }

    /**
     * CALLBACK: Called by the adapter when the user taps "Remove" on a movie.
     *
     * IMPLEMENTATION STEPS:
     * 1. Remove the movie from the SQLite database
     * 2. Reload the favourites list to reflect the change
     * 3. Show a toast confirming the action (user feedback)
     *
     * @param movieId The TMDb ID of the movie to remove
     */
    @Override
    public void onRemove(int movieId) {
        // Delete from database
        dbHelper.removeFavourite(username, movieId);

        // Reload the list — this gets a fresh Cursor and updates the adapter
        loadFavourites();

        // User feedback — always confirm destructive actions so the user
        // knows the action worked (or they can undo if it was a mistake)
        Toast.makeText(this, "Removed from favourites", Toast.LENGTH_SHORT).show();
    }

    /**
     * CALLBACK: Called by the adapter when the user taps "Watch Trailer."
     *
     * FLOW:
     * 1. Call TMDb API to get videos for this movie (trailers, teasers, etc.)
     * 2. Find the first YouTube trailer in the results
     * 3. Open TrailerActivity with the YouTube URL
     *
     * WHY NOT STORE THE TRAILER URL IN THE DATABASE?
     * - Trailer URLs can change or be removed on TMDb's side
     * - Fetching fresh ensures we always have the current trailer
     * - The trade-off is a small network delay, but trailers are rarely time-critical
     *
     * @param movieId The TMDb ID to fetch videos for
     * @param title   The movie title for display in the trailer screen
     */
    @Override
    public void onWatchTrailer(int movieId, String title) {
        // Show loading feedback — API calls take time
        Toast.makeText(this, "Loading trailer...", Toast.LENGTH_SHORT).show();

        TMDbApi.getMovieService()
                .getMovieVideos(movieId, TMDbApi.API_KEY)
                .enqueue(new Callback<VideosResponse>() {
                    @Override
                    public void onResponse(Call<VideosResponse> call,
                                           Response<VideosResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<VideoResult> videos = response.body().getResults();

                            // Find the first YouTube trailer
                            // TMDb can return multiple videos (teasers, clips, behind-the-scenes).
                            // We specifically want type="Trailer" and site="YouTube".
                            String trailerKey = null;
                            for (VideoResult video : videos) {
                                if ("Trailer".equals(video.getType())
                                        && "YouTube".equals(video.getSite())) {
                                    trailerKey = video.getKey();
                                    break; // Found one, stop looking
                                }
                            }

                            // Fallback: if no trailer found, use the first YouTube video
                            if (trailerKey == null) {
                                for (VideoResult video : videos) {
                                    if ("YouTube".equals(video.getSite())) {
                                        trailerKey = video.getKey();
                                        break;
                                    }
                                }
                            }

                            if (trailerKey != null) {
                                // Navigate to TrailerActivity with the video key and title
                                Intent intent = new Intent(FavouritesActivity.this,
                                        TrailerActivity.class);
                                intent.putExtra("video_key", trailerKey);
                                intent.putExtra("movie_title", title);
                                startActivity(intent);
                            } else {
                                Toast.makeText(FavouritesActivity.this,
                                        "No trailer available for this movie",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<VideosResponse> call, Throwable t) {
                        Log.e(TAG, "Failed to load trailer: " + t.getMessage());
                        Toast.makeText(FavouritesActivity.this,
                                "Failed to load trailer. Check your connection.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Sets up click listeners on the bottom navigation bar tabs.
     *
     * NAVIGATION PATTERN:
     * - Each tab starts a new Activity using startActivity(intent).
     * - finish() is called after starting the new Activity to remove this one
     *   from the back stack (prevents accumulating Activities in memory).
     * - We DON'T navigate to FavouritesActivity from here because we're already on it.
     *
     * FLAG_ACTIVITY_CLEAR_TOP:
     * If the target Activity already exists in the back stack, remove everything
     * above it and bring it to the front (instead of creating a new instance).
     * This prevents the "infinite back button" problem.
     */
    private void setupBottomNav() {
        // HOME tab — navigate to HomeActivity
        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        // SEARCH tab — navigate to SearchActivity
        findViewById(R.id.navSearch).setOnClickListener(v -> {
            Intent intent = new Intent(this, SearchActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        // PROFILE tab — navigate to ProfileActivity
        findViewById(R.id.navProfile).setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }
}
