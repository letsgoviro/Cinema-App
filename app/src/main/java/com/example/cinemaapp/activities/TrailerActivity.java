package com.example.cinemaapp.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.cinemaapp.R;

/**
 * TrailerActivity — Displays a trailer preview screen with a play button.
 *
 * =====================================================================
 * WHAT THIS SCREEN DOES
 * =====================================================================
 *
 * This is NOT an embedded video player — it's a simple screen that shows:
 * 1. The movie's backdrop image as a thumbnail
 * 2. A large play button overlay
 * 3. When the user taps play, it opens the YouTube video in an external app
 *
 * WHY NOT EMBED THE VIDEO?
 * Embedding a YouTube player requires either:
 * - The YouTube Android Player API (deprecated by Google)
 * - A WebView with the YouTube iframe (complex, has limitations)
 * - ExoPlayer with custom setup (overkill for this use case)
 *
 * Opening in the browser/YouTube app is simpler, more reliable, and gives
 * the user access to YouTube's full player controls (quality, fullscreen, etc.)
 *
 * =====================================================================
 * INTENT.ACTION_VIEW — Opening URLs in External Apps
 * =====================================================================
 *
 * Android's Intent system isn't just for navigating within your own app.
 * Intent.ACTION_VIEW tells Android: "I want to VIEW this data — find me an app that can."
 *
 * When you do:
 *     Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com/..."));
 *     startActivity(intent);
 *
 * Android's system:
 * 1. Looks at the URI scheme and MIME type
 * 2. Finds all installed apps that registered to handle YouTube URLs
 * 3. If only one app matches (e.g., YouTube app installed) → opens it directly
 * 4. If multiple apps match → shows a chooser dialog ("Open with...")
 * 5. If no apps match → throws ActivityNotFoundException (we should handle this!)
 *
 * This is called an IMPLICIT Intent — you don't name the target Activity,
 * you just describe WHAT you want done, and Android figures out WHO can do it.
 *
 * Compare this to EXPLICIT Intents (new Intent(this, TrailerActivity.class))
 * where you name exactly which Activity to open.
 *
 * =====================================================================
 * RECEIVING DATA FROM THE PREVIOUS SCREEN
 * =====================================================================
 *
 * MovieDetailActivity passes us three pieces of data via Intent extras:
 * - "movie_title" — The movie name to display as a heading
 * - "trailer_url" — The YouTube URL to open when play is tapped
 * - "backdrop_url" — The image URL to show as a thumbnail preview
 *
 * getIntent().getStringExtra("key") returns null if the key doesn't exist,
 * so we always null-check before using the values.
 */
public class TrailerActivity extends AppCompatActivity {

    // View references — these are the UI elements we interact with
    private TextView tvTrailerTitle, btnBack;
    private ImageView ivTrailerThumbnail, ivPlayButton;

    // Data received from MovieDetailActivity via Intent extras
    private String trailerUrl;
    private String movieTitle;
    private String backdropUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trailer);

        /*
         * STEP 1: Extract data from the Intent that launched this Activity.
         *
         * getStringExtra() returns the String value associated with the given key,
         * or null if no value was set. This is why we store defaults ("") and check
         * for null/empty before using the values.
         */
        movieTitle = getIntent().getStringExtra("movie_title");
        trailerUrl = getIntent().getStringExtra("trailer_url");
        backdropUrl = getIntent().getStringExtra("backdrop_url");

        // STEP 2: Find and configure views
        initViews();
        displayTrailerInfo();
        setupClickListeners();
    }

    /**
     * Finds all views by their IDs.
     * Same pattern as MovieDetailActivity — do this once in onCreate().
     */
    private void initViews() {
        tvTrailerTitle = findViewById(R.id.tvTrailerTitle);
        btnBack = findViewById(R.id.btnBack);
        ivTrailerThumbnail = findViewById(R.id.ivTrailerThumbnail);
        ivPlayButton = findViewById(R.id.ivPlayButton);
    }

    /**
     * Populates the UI with the movie information received via Intent.
     */
    private void displayTrailerInfo() {
        // Set the movie title (with null safety)
        if (movieTitle != null && !movieTitle.isEmpty()) {
            tvTrailerTitle.setText(movieTitle);
        } else {
            tvTrailerTitle.setText("Trailer");
        }

        /*
         * Load the backdrop image as a trailer thumbnail.
         *
         * Glide handles:
         * - Null URL (shows error drawable instead of crashing)
         * - Memory and disk caching (won't re-download if already cached from detail screen)
         * - Activity lifecycle (cancels load if Activity is destroyed during download)
         */
        if (backdropUrl != null && !backdropUrl.isEmpty()) {
            Glide.with(this)
                    .load(backdropUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(ivTrailerThumbnail);
        }
    }

    /**
     * Sets up click listeners for the Back button and Play button.
     */
    private void setupClickListeners() {
        /*
         * BACK BUTTON — finishes this Activity and returns to the previous one.
         *
         * finish() removes this Activity from the back stack. The user will see
         * whatever Activity was underneath (MovieDetailActivity in our case).
         *
         * This is equivalent to the user pressing the hardware back button.
         * We provide an on-screen back button for better UX — some users don't
         * know about the system back gesture, especially on newer phones.
         */
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        /*
         * PLAY BUTTON and THUMBNAIL — both open the YouTube trailer.
         * We set the same listener on both so the user can tap either one.
         */
        View.OnClickListener playTrailer = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTrailerInBrowser();
            }
        };
        ivPlayButton.setOnClickListener(playTrailer);
        ivTrailerThumbnail.setOnClickListener(playTrailer);
    }

    /**
     * Opens the YouTube trailer URL in an external app (browser or YouTube app).
     *
     * HOW Intent.ACTION_VIEW WORKS:
     *
     * 1. We create an Intent with ACTION_VIEW — this tells Android "I want to view something"
     * 2. We attach the URL as a Uri — this tells Android WHAT we want to view
     * 3. Android's PackageManager searches all installed apps for one that:
     *    - Has an intent-filter with ACTION_VIEW
     *    - Can handle the "https" scheme
     *    - Can handle the "youtube.com" host
     * 4. If the YouTube app is installed, it typically handles youtube.com URLs
     * 5. If not, the default browser opens the URL
     *
     * Uri.parse() converts a String URL into a Uri object that Android can work with.
     * A Uri (Uniform Resource Identifier) is like a URL but more general — it can
     * represent files, content providers, phone numbers (tel:), etc.
     *
     * TRY-CATCH:
     * We wrap startActivity() in a try-catch because if NO app can handle the URL
     * (extremely rare but possible on custom ROMs), it throws ActivityNotFoundException.
     * Crashing would be a terrible user experience, so we show a helpful Toast instead.
     */
    private void openTrailerInBrowser() {
        if (trailerUrl == null || trailerUrl.isEmpty()) {
            Toast.makeText(this, "Trailer URL not available", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Create an implicit Intent to VIEW the YouTube URL
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(trailerUrl));
            startActivity(browserIntent);
        } catch (Exception e) {
            /*
             * ActivityNotFoundException would be thrown if no browser or YouTube app
             * is installed. This is rare but we handle it gracefully.
             */
            Toast.makeText(this, "Unable to open trailer. No browser found.", Toast.LENGTH_SHORT).show();
        }
    }
}
