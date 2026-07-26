package com.example.cinemaapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.SearchResultAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.location.LocationRegionHelper;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.MovieResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * FilterActivity — Allows users to filter movies by genre and release year range.
 *
 * WHAT THIS SCREEN DOES:
 * =======================
 * 1. Displays toggleable genre buttons (Horror, Romance, Sci-Fi, Action, Comedy)
 * 2. Displays toggleable year range buttons (2000-2010, 2011-2020, 2021-late)
 * 3. When a genre or year is selected, it queries TMDb's discover endpoint
 * 4. Results appear in a 3-column grid below the filters
 * 5. Genres can be pre-selected via Intent extras (from SearchActivity's genre chips)
 *
 * KEY CONCEPTS COVERED:
 * =====================
 * - Toggle state management: Tracking which buttons are selected using boolean variables
 * - Background swapping: Changing a view's drawable background to indicate state
 * - Intent extras (receiving): Reading data passed from the launching Activity
 * - TMDb Discover API: Filtering movies by criteria (genre, year range)
 * - String building for API parameters: Constructing query strings from selected filters
 *
 * DESIGN PATTERN — Toggle Buttons:
 * ================================
 * Android doesn't have a built-in "toggle chip" widget that looks like our design.
 * So we use regular TextViews and manage the toggle state ourselves:
 *   1. Store a boolean for each button (e.g., isHorrorSelected)
 *   2. On click, flip the boolean
 *   3. Update the background drawable based on the new state
 *   4. Trigger a new API call with the updated filter combination
 *
 * This is a common pattern in custom UIs — many apps need toggleable tags/chips
 * that look different from the standard Material Design components.
 */
public class FilterActivity extends AppCompatActivity implements SearchResultAdapter.OnMovieClickListener {

    // ==================== GENRE DATA ====================
    /**
     * Parallel arrays for genre names and their TMDb IDs.
     *
     * LEARNING NOTE — Parallel Arrays:
     * Two arrays where position i in both refers to the same item.
     * GENRE_NAMES[0] = "Horror" corresponds to GENRE_IDS[0] = 27.
     *
     * In production code, you'd use a Genre class or an enum for type safety.
     * Parallel arrays are simpler for small, fixed data like this.
     */
    private static final String[] GENRE_NAMES = {"Horror", "Romance", "Sci-Fi", "Action", "Comedy"};
    private static final int[] GENRE_IDS = {27, 10749, 878, 28, 35};

    // ==================== UI REFERENCES ====================
    // Genre button TextViews
    private TextView filterHorror, filterRomance, filterScifi, filterAction, filterComedy;

    // Year range button TextViews
    private TextView filterYear2000, filterYear2011, filterYear2021;

    // Results section
    private TextView tvFilterResultsHeader;
    private RecyclerView rvFilterResults;
    private SearchResultAdapter resultsAdapter;

    // ==================== STATE TRACKING ====================
    /**
     * Boolean arrays track which genres and years are currently selected.
     *
     * LEARNING NOTE — Why booleans for toggle state?
     * Each button has two states: selected (yellow) or not (gray).
     * A boolean perfectly represents this binary state.
     * We use arrays indexed by position (matching GENRE_NAMES order) to keep things
     * organized without needing a separate variable for each button.
     *
     * genreSelected[0] = is Horror selected?
     * genreSelected[1] = is Romance selected?
     * ... etc.
     */
    private boolean[] genreSelected = new boolean[5]; // 5 genres
    private boolean[] yearSelected = new boolean[3];  // 3 year ranges

    /** Retrofit movie service — same singleton instance used across the app */
    private TMDbApi.MovieService movieService;

    // ==================== LIFECYCLE ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filter);

        movieService = TMDbApi.getMovieService();

        setupViews();
        setupGenreButtons();
        setupYearButtons();
        setupBackButton();
        handleIncomingIntent();
    }

    // ==================== SETUP METHODS ====================

    /**
     * Finds all views and sets up the results RecyclerView.
     */
    private void setupViews() {
        // Genre buttons
        filterHorror = findViewById(R.id.filterHorror);
        filterRomance = findViewById(R.id.filterRomance);
        filterScifi = findViewById(R.id.filterScifi);
        filterAction = findViewById(R.id.filterAction);
        filterComedy = findViewById(R.id.filterComedy);

        // Year buttons
        filterYear2000 = findViewById(R.id.filterYear2000);
        filterYear2011 = findViewById(R.id.filterYear2011);
        filterYear2021 = findViewById(R.id.filterYear2021);

        // Results section
        tvFilterResultsHeader = findViewById(R.id.tvFilterResultsHeader);
        rvFilterResults = findViewById(R.id.rvFilterResults);

        // Set up the results grid — same 3-column layout as SearchActivity
        resultsAdapter = new SearchResultAdapter(this);
        rvFilterResults.setLayoutManager(new GridLayoutManager(this, 3));
        rvFilterResults.setAdapter(resultsAdapter);
    }

    /**
     * Sets up click listeners on all genre buttons.
     *
     * LEARNING NOTE — Toggle Logic:
     * Each genre button's click listener does the same thing:
     *   1. Flip the boolean at the corresponding index
     *   2. Update the button's visual appearance
     *   3. Trigger a new search with the current filter combination
     *
     * We use a helper method (toggleGenre) to avoid repeating this code 5 times.
     * This is the DRY principle: Don't Repeat Yourself.
     */
    private void setupGenreButtons() {
        filterHorror.setOnClickListener(v -> toggleGenre(0, filterHorror));
        filterRomance.setOnClickListener(v -> toggleGenre(1, filterRomance));
        filterScifi.setOnClickListener(v -> toggleGenre(2, filterScifi));
        filterAction.setOnClickListener(v -> toggleGenre(3, filterAction));
        filterComedy.setOnClickListener(v -> toggleGenre(4, filterComedy));
    }

    /**
     * Sets up click listeners on year range buttons.
     */
    private void setupYearButtons() {
        filterYear2000.setOnClickListener(v -> toggleYear(0, filterYear2000));
        filterYear2011.setOnClickListener(v -> toggleYear(1, filterYear2011));
        filterYear2021.setOnClickListener(v -> toggleYear(2, filterYear2021));
    }

    /**
     * Sets up the Back button to close this Activity.
     *
     * LEARNING NOTE — finish():
     * finish() destroys the current Activity and returns to the previous one on the back stack.
     * It's equivalent to the user pressing the device's Back button.
     * After finish(), Android calls onDestroy() on this Activity.
     */
    private void setupBackButton() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    /**
     * Checks if this Activity was opened with a pre-selected genre.
     *
     * LEARNING NOTE — Receiving Intent Extras:
     * When SearchActivity creates an Intent to open FilterActivity, it can attach
     * extra data with putExtra("key", value). We read that data here with:
     *   getIntent().getIntExtra("key", defaultValue)
     *
     * getIntExtra() returns the default value (-1 here) if the key doesn't exist.
     * This happens when the user opens FilterActivity directly (e.g., from the Filters button)
     * without selecting a specific genre first.
     *
     * The -1 default acts as a "no genre pre-selected" sentinel value.
     */
    private void handleIncomingIntent() {
        int preSelectedGenreId = getIntent().getIntExtra("genre_id", -1);

        if (preSelectedGenreId != -1) {
            // Find which index this genre ID corresponds to
            for (int i = 0; i < GENRE_IDS.length; i++) {
                if (GENRE_IDS[i] == preSelectedGenreId) {
                    // Pre-select this genre and update the UI
                    genreSelected[i] = true;
                    updateGenreButtonUI(i, getGenreButton(i));
                    // Immediately search with this genre
                    performFilterSearch();
                    break;
                }
            }
        }
    }

    // ==================== TOGGLE LOGIC ====================

    /**
     * Toggles a genre button's selected state and triggers a search.
     *
     * LEARNING NOTE — State Toggle Pattern:
     * The "!" operator flips a boolean: true → false, false → true.
     * This single line replaces a verbose if/else:
     *   if (genreSelected[index]) { genreSelected[index] = false; }
     *   else { genreSelected[index] = true; }
     *
     * After toggling, we update the visual and search. This creates an
     * immediate feedback loop: tap → visual change + new results.
     *
     * @param index  Position in the genreSelected array (0=Horror, 1=Romance, etc.)
     * @param button The TextView that was clicked (to update its background)
     */
    private void toggleGenre(int index, TextView button) {
        // Flip the selection state
        genreSelected[index] = !genreSelected[index];
        // Update the button's appearance to match the new state
        updateGenreButtonUI(index, button);
        // Search with the new filter combination
        performFilterSearch();
    }

    /**
     * Toggles a year range button's selected state and triggers a search.
     * Same pattern as toggleGenre() but for year buttons.
     *
     * @param index  Position in the yearSelected array (0=2000-2010, 1=2011-2020, 2=2021-late)
     * @param button The TextView that was clicked
     */
    private void toggleYear(int index, TextView button) {
        yearSelected[index] = !yearSelected[index];
        updateYearButtonUI(index, button);
        performFilterSearch();
    }

    /**
     * Updates a genre button's visual appearance based on its selected state.
     *
     * LEARNING NOTE — setBackgroundResource():
     * This method swaps the entire background drawable of a view.
     * We switch between two drawables:
     *   - bg_chip_yellow: bright yellow background (selected)
     *   - bg_chip_gray: light gray background (not selected)
     *
     * We also change the text color for contrast:
     *   - White text on yellow background
     *   - Dark text on gray background
     *
     * getResources().getColor() converts a color resource ID to the actual color int.
     * (In newer APIs you'd use ContextCompat.getColor(), but this works for our minSdk)
     *
     * @param index  The genre's position in the arrays
     * @param button The button to update visually
     */
    private void updateGenreButtonUI(int index, TextView button) {
        if (genreSelected[index]) {
            button.setBackgroundResource(R.drawable.bg_chip_yellow);
            button.setTextColor(getResources().getColor(R.color.white));
        } else {
            button.setBackgroundResource(R.drawable.bg_chip_gray);
            button.setTextColor(getResources().getColor(R.color.text_dark));
        }
    }

    /**
     * Updates a year button's visual appearance based on its selected state.
     * Same logic as updateGenreButtonUI — could be refactored into one method,
     * but kept separate for clarity.
     */
    private void updateYearButtonUI(int index, TextView button) {
        if (yearSelected[index]) {
            button.setBackgroundResource(R.drawable.bg_chip_yellow);
            button.setTextColor(getResources().getColor(R.color.white));
        } else {
            button.setBackgroundResource(R.drawable.bg_chip_gray);
            button.setTextColor(getResources().getColor(R.color.text_dark));
        }
    }

    /**
     * Returns the genre button TextView for a given index.
     *
     * LEARNING NOTE — Helper Method:
     * Instead of keeping the buttons in an array (which we could do!), we use a
     * switch statement for readability. A switch maps each index to its button.
     * In more complex UIs, you'd keep buttons in a TextView[] array for cleaner code.
     */
    private TextView getGenreButton(int index) {
        switch (index) {
            case 0: return filterHorror;
            case 1: return filterRomance;
            case 2: return filterScifi;
            case 3: return filterAction;
            case 4: return filterComedy;
            default: return filterHorror;
        }
    }

    // ==================== API CALL ====================

    /**
     * Queries the TMDb discover endpoint with the currently selected filters.
     *
     * LEARNING NOTE — Building API Parameters:
     * The TMDb discover endpoint accepts:
     *   - with_genres: comma-separated genre IDs (e.g., "28,35" for Action + Comedy)
     *   - primary_release_date.gte: movies released ON OR AFTER this date
     *   - primary_release_date.lte: movies released ON OR BEFORE this date
     *   - sort_by: how to order results (popularity.desc = most popular first)
     *
     * We build the genre string by iterating through selected genres and joining their IDs.
     * For year ranges, we pick the earliest start and latest end across all selected ranges.
     *
     * If NO filters are selected, we don't make an API call (nothing to filter by).
     *
     * StringBuilder vs String concatenation:
     * For building strings in a loop, StringBuilder is more efficient than "+" concatenation.
     * Each "+" creates a new String object; StringBuilder modifies one buffer in place.
     * For small loops (5 genres), the difference is negligible, but it's a good habit.
     */
    private void performFilterSearch() {
        // Build the genre filter string (e.g., "28,35,878")
        StringBuilder genreBuilder = new StringBuilder();
        for (int i = 0; i < GENRE_IDS.length; i++) {
            if (genreSelected[i]) {
                if (genreBuilder.length() > 0) {
                    genreBuilder.append(",");
                }
                genreBuilder.append(GENRE_IDS[i]);
            }
        }

        // Determine the year range from selected year buttons
        // We find the earliest start date and latest end date
        String yearGte = null; // "greater than or equal" date
        String yearLte = null; // "less than or equal" date

        /*
         * LEARNING NOTE — Year Range Logic:
         * If multiple year ranges are selected, we combine them into the widest range.
         * Example: if "2000-2010" AND "2021-late" are selected:
         *   yearGte = "2000-01-01" (earliest start)
         *   yearLte = "2026-12-31" (latest end)
         * This means movies from 2011-2020 also appear — it's a simplified approach.
         * A more precise implementation would make multiple API calls or use OR logic.
         */
        if (yearSelected[0]) { // 2000-2010
            yearGte = "2000-01-01";
            yearLte = "2010-12-31";
        }
        if (yearSelected[1]) { // 2011-2020
            if (yearGte == null) yearGte = "2011-01-01";
            yearLte = "2020-12-31";
        }
        if (yearSelected[2]) { // 2021-late (to present/future)
            if (yearGte == null) yearGte = "2021-01-01";
            yearLte = "2026-12-31";
        }

        // If nothing is selected, hide results and return early
        String genreString = genreBuilder.toString();
        if (genreString.isEmpty() && yearGte == null) {
            tvFilterResultsHeader.setVisibility(View.GONE);
            rvFilterResults.setVisibility(View.GONE);
            return;
        }

        // Make the API call to TMDb's discover endpoint
        // Pass null for parameters we don't want to filter by (Retrofit skips null @Query params)
        movieService.discoverMovies(
                TMDbApi.API_KEY,
                genreString.isEmpty() ? null : genreString,
                yearGte,
                yearLte,
                "popularity.desc",  // Sort by popularity (most popular first)
                LocationRegionHelper.getSavedRegion(this)  // GPS-detected region, or null
        ).enqueue(new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> results = response.body().getResults();
                    showFilterResults(results);
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(FilterActivity.this,
                        "Filter search failed. Check your internet connection.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Displays the filtered movie results.
     *
     * @param movies List of movies matching the selected filters.
     */
    private void showFilterResults(List<Movie> movies) {
        tvFilterResultsHeader.setVisibility(View.VISIBLE);
        rvFilterResults.setVisibility(View.VISIBLE);
        resultsAdapter.setMovies(movies);
    }

    // ==================== CLICK HANDLER ====================

    /**
     * Handles movie clicks from the results grid.
     * Same pattern as SearchActivity — eventually navigates to MovieDetailActivity.
     */
    @Override
    public void onMovieClick(Movie movie) {
        /*
         * Navigate to MovieDetailActivity with the selected movie's ID.
         * Same pattern as SearchActivity — pass the ID, let the detail screen
         * fetch complete data from the API.
         */
        Intent intent = new Intent(this, MovieDetailActivity.class);
        intent.putExtra("movie_id", movie.getId());
        startActivity(intent);
    }
}
