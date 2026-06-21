package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.SearchResultAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.MovieResponse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * SearchActivity — The main search screen of the Cinema App.
 *
 * WHAT THIS SCREEN DOES:
 * =======================
 * 1. Shows a search bar that queries the TMDb API as the user types (with debounce)
 * 2. Displays recent searches as clickable gray chips (stored in SharedPreferences)
 * 3. Shows "Browse Genres" chips that navigate to the FilterActivity
 * 4. Displays search results in a 3-column grid using RecyclerView
 * 5. Has a bottom navigation bar for app-wide navigation
 *
 * KEY CONCEPTS COVERED:
 * =====================
 * - TextWatcher: Listening to text changes in an EditText in real-time
 * - Handler + postDelayed: Debouncing — waiting for the user to stop typing before searching
 * - SharedPreferences: Simple key-value storage that persists across app restarts
 * - Retrofit Callbacks: Making async network requests and handling success/failure
 * - RecyclerView + GridLayoutManager: Displaying items in a multi-column grid
 * - Intent + startActivity: Navigating between Activities
 * - View.GONE vs View.VISIBLE: Showing/hiding UI sections dynamically
 *
 * ARCHITECTURE NOTE:
 * ==================
 * This Activity follows the "fat Activity" pattern common in beginner Android apps.
 * In production, you'd typically use MVVM (ViewModel + LiveData) or MVP to separate
 * business logic from UI code. But for learning, keeping everything in one file
 * makes the flow easier to follow from top to bottom.
 */
public class SearchActivity extends AppCompatActivity implements SearchResultAdapter.OnMovieClickListener {

    // ==================== CONSTANTS ====================

    /**
     * Debounce delay in milliseconds.
     *
     * LEARNING NOTE — What is debouncing?
     * Without debounce: typing "batman" triggers 6 API calls: "b", "ba", "bat", "batm", "batma", "batman"
     * With debounce: we WAIT 500ms after the last keystroke before making the API call.
     * If the user is still typing, we cancel the previous pending call and restart the timer.
     * Result: usually just 1 API call for "batman" instead of 6. Saves bandwidth and API quota.
     */
    private static final int SEARCH_DEBOUNCE_MS = 500;

    /**
     * SharedPreferences file name for storing recent searches.
     * SharedPreferences is Android's simplest persistence mechanism — it stores
     * key-value pairs in an XML file on the device. Perfect for small data like
     * user settings, login state, or recent searches.
     */
    private static final String PREFS_NAME = "cinema_prefs";
    private static final String KEY_RECENT_SEARCHES = "recent_searches";

    /**
     * Maximum number of recent searches to store.
     * We limit this to keep the UI clean and SharedPreferences small.
     */
    private static final int MAX_RECENT_SEARCHES = 5;

    // ==================== UI REFERENCES ====================
    // These are references to the views defined in activity_search.xml.
    // We find them once in onCreate() and reuse them throughout the Activity's life.

    private EditText etSearch;
    private LinearLayout recentSearchesSection;
    private LinearLayout recentChipsContainer;
    private TextView tvSearchResultsHeader;
    private RecyclerView rvSearchResults;

    // ==================== DATA & HELPERS ====================

    /** Retrofit service for making TMDb API calls */
    private TMDbApi.MovieService movieService;

    /** Adapter that binds movie data to the RecyclerView grid */
    private SearchResultAdapter searchAdapter;

    /**
     * Handler for debouncing search input.
     *
     * LEARNING NOTE — What is a Handler?
     * A Handler is tied to a thread's message queue (here, the main/UI thread via Looper.getMainLooper()).
     * It lets you schedule code to run after a delay: handler.postDelayed(runnable, delayMs).
     * You can also cancel pending code: handler.removeCallbacks(runnable).
     * This is how we implement debounce — schedule a search, cancel it if the user types again.
     */
    private Handler searchHandler = new Handler(Looper.getMainLooper());

    /**
     * The pending search Runnable.
     *
     * LEARNING NOTE — What is a Runnable?
     * A Runnable is just an object with a run() method — it represents "code to execute later."
     * We store it in a variable so we can cancel it with handler.removeCallbacks(searchRunnable).
     * Think of it as a "scheduled task" that we can cancel before it fires.
     */
    private Runnable searchRunnable;

    // ==================== LIFECYCLE ====================

    /**
     * onCreate() is called when the Activity is first created.
     *
     * LEARNING NOTE — Activity Lifecycle:
     * Every Activity goes through a lifecycle: onCreate → onStart → onResume → [running]
     * → onPause → onStop → onDestroy. onCreate() is where you:
     *   1. Set the layout (setContentView)
     *   2. Find views (findViewById)
     *   3. Set up listeners and adapters
     *   4. Load initial data
     *
     * The savedInstanceState Bundle lets you restore state after rotation/recreation,
     * but we're not using it here for simplicity.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        // Initialize the Retrofit service (singleton pattern — same instance reused everywhere)
        movieService = TMDbApi.getMovieService();

        // Set up all UI components
        setupViews();
        setupSearchBar();
        setupGenreChips();
        setupBottomNavigation();
        loadRecentSearches();
    }

    // ==================== SETUP METHODS ====================

    /**
     * Finds all views by their XML IDs and sets up the RecyclerView.
     *
     * LEARNING NOTE — findViewById():
     * Android's view system is a tree of View objects. findViewById() traverses this tree
     * to find the view with the matching ID. It returns a generic View, which we cast to
     * the specific type (EditText, RecyclerView, etc.).
     *
     * After finding views, we set up the RecyclerView with:
     * - GridLayoutManager(context, 3): arranges items in a 3-column grid
     * - SearchResultAdapter: our custom adapter that binds Movie data to item views
     * - "this" as the click listener because SearchActivity implements OnMovieClickListener
     */
    private void setupViews() {
        etSearch = findViewById(R.id.etSearch);
        recentSearchesSection = findViewById(R.id.recentSearchesSection);
        recentChipsContainer = findViewById(R.id.recentChipsContainer);
        tvSearchResultsHeader = findViewById(R.id.tvSearchResultsHeader);
        rvSearchResults = findViewById(R.id.rvSearchResults);

        // Set up the search results grid — 3 columns
        searchAdapter = new SearchResultAdapter(this);
        rvSearchResults.setLayoutManager(new GridLayoutManager(this, 3));
        rvSearchResults.setAdapter(searchAdapter);

        // Filters button — opens FilterActivity
        findViewById(R.id.btnFilters).setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, FilterActivity.class);
            startActivity(intent);
        });
    }

    /**
     * Sets up the search bar with a TextWatcher for real-time search with debounce.
     *
     * LEARNING NOTE — TextWatcher:
     * TextWatcher is an interface with 3 methods that fire during text editing:
     *   1. beforeTextChanged() — called BEFORE the text changes (rarely used)
     *   2. onTextChanged()     — called AS the text is changing
     *   3. afterTextChanged()  — called AFTER the text has changed (most useful!)
     *
     * We use afterTextChanged() because we want the final text the user typed.
     *
     * DEBOUNCE FLOW:
     * 1. User types a character → afterTextChanged() fires
     * 2. We cancel any previously scheduled search (removeCallbacks)
     * 3. We schedule a NEW search to run in 500ms (postDelayed)
     * 4. If user types another character within 500ms → go back to step 1
     * 5. If 500ms passes with no typing → the search finally executes
     */
    private void setupSearchBar() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not needed — we only care about the final text
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Not needed — afterTextChanged gives us the complete new text
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Get the current text (trimmed of leading/trailing spaces)
                String query = s.toString().trim();

                // Cancel any previously scheduled search
                // This is the "debounce" — if we don't cancel, every keystroke triggers a search
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                if (query.isEmpty()) {
                    // If the search bar is empty, hide results and show recent searches
                    hideSearchResults();
                    loadRecentSearches();
                    return;
                }

                // Schedule the search to run after the debounce delay
                // The lambda creates a new Runnable that calls performSearch()
                searchRunnable = () -> performSearch(query);
                searchHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS);
            }
        });
    }

    /**
     * Sets up click listeners on the genre chips in the XML layout.
     *
     * LEARNING NOTE — Genre IDs:
     * TMDb assigns numeric IDs to genres. When we pass a genre ID to the discover
     * endpoint, it returns movies in that genre. The IDs are:
     *   Action=28, Comedy=35, Sci-fi=878, Romance=10749, Horror=27
     *
     * Each chip click creates an Intent with the genre ID as an "extra" and
     * starts FilterActivity. FilterActivity reads this extra to pre-select the genre.
     *
     * INTENT EXTRAS:
     * Intents are Android's way to navigate between Activities. You can attach
     * "extras" (key-value data) to an Intent, which the target Activity reads.
     * It's like passing parameters to a function, but between separate screens.
     */
    private void setupGenreChips() {
        // Each chip navigates to FilterActivity with the genre pre-selected
        findViewById(R.id.chipAction).setOnClickListener(v -> openFilterWithGenre(28, "Action"));
        findViewById(R.id.chipComedy).setOnClickListener(v -> openFilterWithGenre(35, "Comedy"));
        findViewById(R.id.chipScifi).setOnClickListener(v -> openFilterWithGenre(878, "Sci-Fi"));
        findViewById(R.id.chipRomance).setOnClickListener(v -> openFilterWithGenre(10749, "Romance"));
        findViewById(R.id.chipHorror).setOnClickListener(v -> openFilterWithGenre(27, "Horror"));
    }

    /**
     * Opens FilterActivity with a specific genre pre-selected.
     *
     * @param genreId   TMDb numeric genre ID (e.g., 28 for Action)
     * @param genreName Human-readable genre name (e.g., "Action")
     */
    private void openFilterWithGenre(int genreId, String genreName) {
        Intent intent = new Intent(this, FilterActivity.class);
        // putExtra() attaches data to the Intent — FilterActivity reads it with getIntExtra()/getStringExtra()
        intent.putExtra("genre_id", genreId);
        intent.putExtra("genre_name", genreName);
        startActivity(intent);
    }

    /**
     * Sets up bottom navigation bar click listeners.
     *
     * LEARNING NOTE — Navigation Pattern:
     * In a production app, you'd use Jetpack Navigation Component or a single
     * Activity with Fragments. Here we use multiple Activities for simplicity.
     * Each nav item starts its respective Activity. We call finish() when leaving
     * to prevent stacking up Activities in the back stack (otherwise pressing Back
     * many times would cycle through all previously opened screens).
     */
    private void setupBottomNavigation() {
        // HOME — navigate to HomeActivity
        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, HomeActivity.class);
            startActivity(intent);
            finish(); // Remove SearchActivity from the back stack
        });

        // SEARCH — already on this screen, no action needed
        // (the navSearch TextView is already styled as "active")

        // FAVORITES — navigate to FavouritesActivity
        findViewById(R.id.navFavorites).setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, FavouritesActivity.class);
            startActivity(intent);
            finish();
        });

        // PROFILE — navigate to ProfileActivity
        findViewById(R.id.navProfile).setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        });
    }

    // ==================== SEARCH LOGIC ====================

    /**
     * Executes the actual movie search via the TMDb API.
     *
     * LEARNING NOTE — Retrofit async call pattern:
     * 1. Call the service method → returns a Call<MovieResponse> object (the request is NOT sent yet)
     * 2. Call .enqueue(callback) → sends the request on a background thread
     * 3. Retrofit calls onResponse() or onFailure() ON THE MAIN THREAD when done
     *
     * Why async? Network calls take time (100ms–seconds). If we did them on the main thread,
     * the app would freeze (ANR = "Application Not Responding" error). Android actually
     * crashes your app if you try to do network I/O on the main thread (NetworkOnMainThreadException).
     *
     * The Callback interface has two methods:
     *   - onResponse(): HTTP response received (could still be an error like 404!)
     *   - onFailure(): Network error (no internet, timeout, DNS failure, etc.)
     *
     * @param query The search term the user typed.
     */
    private void performSearch(String query) {
        // Save this search term to recent searches
        saveRecentSearch(query);

        // Make the API call — searchMovies() corresponds to GET /search/movie?query=...
        movieService.searchMovies(TMDbApi.API_KEY, query).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                /*
                 * response.isSuccessful() = HTTP status 200-299
                 * response.body() = the deserialized MovieResponse object
                 *
                 * We check both because:
                 * - A 404 error means isSuccessful() is false
                 * - A 200 response could theoretically have a null body (unlikely but safe to check)
                 */
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> results = response.body().getResults();
                    showSearchResults(results);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                /*
                 * This fires when the request couldn't even reach the server:
                 * - No internet connection
                 * - DNS resolution failed
                 * - Server unreachable / timeout
                 * - SSL handshake failure
                 *
                 * Always show a user-friendly error message, not the raw exception.
                 */
                Toast.makeText(SearchActivity.this,
                        "Search failed. Check your internet connection.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows search results in the RecyclerView and hides other sections.
     *
     * LEARNING NOTE — View.VISIBLE vs View.GONE vs View.INVISIBLE:
     *   - VISIBLE:   View is shown and takes up space in the layout
     *   - INVISIBLE: View is hidden but STILL takes up space (empty gap remains)
     *   - GONE:      View is hidden AND takes NO space (as if it doesn't exist)
     *
     * We use GONE for sections we want to hide because we don't want empty gaps.
     *
     * @param movies List of Movie objects from the API response.
     */
    private void showSearchResults(List<Movie> movies) {
        // Show the results section
        tvSearchResultsHeader.setVisibility(View.VISIBLE);
        rvSearchResults.setVisibility(View.VISIBLE);

        // Hide the recent searches section to make room for results
        recentSearchesSection.setVisibility(View.GONE);

        // Update the adapter with new data — this triggers RecyclerView to refresh
        searchAdapter.setMovies(movies);
    }

    /**
     * Hides the search results section.
     * Called when the user clears the search bar.
     */
    private void hideSearchResults() {
        tvSearchResultsHeader.setVisibility(View.GONE);
        rvSearchResults.setVisibility(View.GONE);
        recentSearchesSection.setVisibility(View.VISIBLE);
    }

    // ==================== RECENT SEARCHES (SharedPreferences) ====================

    /**
     * Saves a search term to the recent searches list in SharedPreferences.
     *
     * LEARNING NOTE — SharedPreferences:
     * SharedPreferences stores key-value pairs persistently (survives app restart).
     * It's backed by an XML file on the device. Perfect for small data like:
     *   - User preferences (dark mode on/off)
     *   - Login state (is the user logged in?)
     *   - Small lists (recent searches)
     *
     * Limitations: Not suitable for large data, complex structures, or multi-process access.
     * For those, use Room database or DataStore.
     *
     * We store recent searches as a COMMA-SEPARATED STRING (e.g., "batman,spider,iron man").
     * This is simpler than storing a JSON array for this small use case.
     *
     * EDITING FLOW:
     * 1. Get the SharedPreferences object (a handle to the file)
     * 2. Call .edit() to get an Editor (allows modifications)
     * 3. Make changes with putString(), putInt(), etc.
     * 4. Call .apply() to save asynchronously (or .commit() for synchronous)
     *    - apply() is preferred because it doesn't block the UI thread
     *
     * @param query The search term to save.
     */
    private void saveRecentSearch(String query) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String existing = prefs.getString(KEY_RECENT_SEARCHES, "");

        // Split existing searches into a mutable list
        // Arrays.asList() returns a fixed-size list, so we wrap it in ArrayList for mutability
        List<String> searches = new ArrayList<>();
        if (!existing.isEmpty()) {
            searches.addAll(Arrays.asList(existing.split(",")));
        }

        // Remove the query if it already exists (to avoid duplicates)
        // Then add it at the front (most recent first)
        searches.remove(query);
        searches.add(0, query);

        // Trim to maximum size — remove oldest searches beyond the limit
        while (searches.size() > MAX_RECENT_SEARCHES) {
            searches.remove(searches.size() - 1);
        }

        // Join back into a comma-separated string and save
        // String.join() concatenates list elements with "," between them
        String joined = String.join(",", searches);
        prefs.edit().putString(KEY_RECENT_SEARCHES, joined).apply();
    }

    /**
     * Loads recent searches from SharedPreferences and displays them as chips.
     *
     * LEARNING NOTE — Dynamic View Creation:
     * Instead of defining chips in XML (since we don't know how many there will be),
     * we create TextViews programmatically in Java code:
     *   1. Create a new TextView: new TextView(context)
     *   2. Set its properties: text, background, margins, click listener
     *   3. Add it to a parent ViewGroup: container.addView(chip)
     *
     * removeAllViews() clears the container first to avoid duplicates when
     * this method is called multiple times (e.g., after each search).
     */
    private void loadRecentSearches() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String existing = prefs.getString(KEY_RECENT_SEARCHES, "");

        // Clear any previously displayed chips
        recentChipsContainer.removeAllViews();

        if (existing.isEmpty()) {
            // No recent searches — hide the entire section
            recentSearchesSection.setVisibility(View.GONE);
            return;
        }

        // Show the section and populate chips
        recentSearchesSection.setVisibility(View.VISIBLE);
        String[] searches = existing.split(",");

        for (String search : searches) {
            if (search.trim().isEmpty()) continue;

            // Create a new chip TextView programmatically
            TextView chip = new TextView(this);
            chip.setText(search.trim());
            chip.setBackgroundResource(R.drawable.bg_chip_gray);
            chip.setTextColor(getResources().getColor(R.color.text_dark));
            chip.setTextSize(13);

            // Set layout margins between chips
            // LayoutParams tell the parent how to position this child
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 12, 0); // right margin = 12px gap between chips
            chip.setLayoutParams(params);

            // Clicking a recent search chip fills the search bar and triggers a search
            chip.setOnClickListener(v -> {
                etSearch.setText(search.trim());
                // Move cursor to end of text so the user can continue typing
                etSearch.setSelection(etSearch.getText().length());
            });

            // Add the chip to the container
            recentChipsContainer.addView(chip);
        }
    }

    // ==================== CLICK HANDLER (from SearchResultAdapter.OnMovieClickListener) ====================

    /**
     * Called when the user taps a movie in the search results grid.
     *
     * LEARNING NOTE — Interface Implementation:
     * This Activity implements SearchResultAdapter.OnMovieClickListener, which means
     * it MUST provide this onMovieClick() method. When the adapter detects a click,
     * it calls this method on us. We then navigate to the movie detail screen.
     *
     * We pass the movie ID as an Intent extra so MovieDetailActivity can fetch
     * the full movie details from the API.
     *
     * @param movie The Movie object that was tapped.
     */
    @Override
    public void onMovieClick(Movie movie) {
        /*
         * Navigate to MovieDetailActivity, passing the movie ID.
         * MovieDetailActivity reads this ID and fetches full details from the API.
         *
         * LEARNING NOTE — Why pass just the ID, not the whole Movie object?
         * We COULD make Movie implement Parcelable and pass the entire object.
         * But MovieDetailActivity needs more data than the list response provides
         * (cast, videos, full description), so it makes a fresh API call anyway.
         * Passing just the ID keeps the Intent lightweight and the code simple.
         */
        Intent intent = new Intent(this, MovieDetailActivity.class);
        intent.putExtra("movie_id", movie.getId());
        startActivity(intent);
    }
}
