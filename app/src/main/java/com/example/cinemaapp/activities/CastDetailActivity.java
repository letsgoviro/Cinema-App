package com.example.cinemaapp.activities;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.cinemaapp.R;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.PersonCreditsResponse;
import com.example.cinemaapp.models.PersonDetail;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * CastDetailActivity displays detailed information about a single actor/person.
 *
 * KEY CONCEPTS DEMONSTRATED IN THIS FILE:
 *
 * 1. INTENT EXTRAS — How to pass data between activities:
 *    When you navigate from one screen to another, you often need to send data
 *    (like a movie ID or person ID). You put it in the Intent as an "extra"
 *    and retrieve it in the destination activity with getIntent().getIntExtra().
 *
 * 2. RETROFIT CALLBACKS — Asynchronous network calls:
 *    Network calls can't run on the main (UI) thread or the app freezes.
 *    Retrofit's .enqueue() runs the request on a background thread and calls
 *    onResponse() or onFailure() back on the main thread when done.
 *
 * 3. GLIDE IMAGE LOADING — Loading images from URLs:
 *    Glide handles downloading, caching, resizing, and memory management.
 *    circleCrop() is a built-in transformation that clips the image to a circle.
 *
 * 4. DATE PARSING — Calculating age from a birthday string:
 *    TMDb returns dates as "YYYY-MM-DD" strings. We parse them to Date objects
 *    using SimpleDateFormat, then calculate the difference from today.
 *
 * 5. DYNAMIC VIEW CREATION — Adding views programmatically:
 *    Instead of defining every movie title in XML, we create TextViews in Java
 *    code and add them to a LinearLayout container. This is useful when the
 *    number of items is determined by data (API response).
 */
public class CastDetailActivity extends AppCompatActivity {

    // Tag for Logcat messages — helps filter log output during debugging
    private static final String TAG = "CastDetailActivity";

    // UI element references — these will be connected to the XML layout views
    private ImageView ivActorPhoto;
    private TextView tvActorName, tvBiography, tvAge, tvNationality;
    private LinearLayout llKnownForList;

    // The person ID passed from the previous screen via Intent extras
    private int personId;

    /**
     * onCreate() is called when the activity is first created.
     * This is where you initialize the UI and start loading data.
     *
     * LIFECYCLE NOTE: Activities go through a lifecycle:
     * onCreate → onStart → onResume (visible) → onPause → onStop → onDestroy
     * Most initialization happens in onCreate because it's called once when
     * the activity is created.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cast_detail);

        // Step 1: Get the person ID from the Intent that started this activity.
        // The previous screen (e.g., movie detail) puts the ID as an "extra":
        //   intent.putExtra("person_id", castMember.getId());
        // DEFAULT_VALUE (-1) is returned if the extra doesn't exist — useful for error checking.
        personId = getIntent().getIntExtra("person_id", -1);

        // Validate: if no valid ID was passed, we can't load anything
        if (personId == -1) {
            Toast.makeText(this, "Error: No person ID provided", Toast.LENGTH_SHORT).show();
            finish(); // Close this activity and go back
            return;
        }

        // Step 2: Connect Java variables to XML layout views using their IDs
        initViews();

        // Step 3: Make API calls to load the person's data
        loadPersonDetails();
        loadPersonMovieCredits();
    }

    /**
     * Connects Java variables to their corresponding views in the XML layout.
     *
     * findViewById() searches the current layout for a view with the given ID.
     * It returns a generic View, which we cast to the specific type (ImageView, etc.).
     * If the ID doesn't exist in the layout, it returns null (and your app crashes
     * with a NullPointerException if you try to use it — always double-check IDs!).
     */
    private void initViews() {
        ivActorPhoto = findViewById(R.id.ivActorPhoto);
        tvActorName = findViewById(R.id.tvActorName);
        tvBiography = findViewById(R.id.tvBiography);
        tvAge = findViewById(R.id.tvAge);
        tvNationality = findViewById(R.id.tvNationality);
        llKnownForList = findViewById(R.id.llKnownForList);

        // Set up the Back button click listener
        // finish() closes the current activity and returns to the previous one on the back stack.
        // This is the standard Android pattern for a "Back" button.
        TextView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());
    }

    /**
     * Fetches the person's biography, birthday, and other details from TMDb API.
     *
     * RETROFIT PATTERN:
     * 1. Get the service interface: TMDbApi.getMovieService()
     * 2. Call the endpoint method: .getPersonDetails(id, apiKey)
     * 3. Enqueue the call: .enqueue(callback) — runs async on background thread
     * 4. Handle the result in onResponse() (success) or onFailure() (network error)
     *
     * WHY ENQUEUE AND NOT EXECUTE?
     * - .execute() blocks the current thread until the response arrives.
     *   On the main thread, this would freeze the UI for seconds = terrible UX + ANR crash.
     * - .enqueue() sends the request on a background thread and notifies you when done.
     *   The callback methods run on the main thread, so you can safely update the UI.
     */
    private void loadPersonDetails() {
        TMDbApi.getMovieService()
                .getPersonDetails(personId, TMDbApi.API_KEY)
                .enqueue(new Callback<PersonDetail>() {
                    @Override
                    public void onResponse(Call<PersonDetail> call, Response<PersonDetail> response) {
                        // response.isSuccessful() checks if HTTP status is 200-299
                        // response.body() is the deserialized Java object (PersonDetail)
                        if (response.isSuccessful() && response.body() != null) {
                            displayPersonDetails(response.body());
                        } else {
                            // HTTP error (404, 500, etc.) — the server responded but with an error
                            Log.e(TAG, "API error: " + response.code());
                            Toast.makeText(CastDetailActivity.this,
                                    "Failed to load person details", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<PersonDetail> call, Throwable t) {
                        // Network failure — no internet, DNS error, timeout, etc.
                        // Throwable t contains the error details for debugging
                        Log.e(TAG, "Network error: " + t.getMessage());
                        Toast.makeText(CastDetailActivity.this,
                                "Network error. Check your connection.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Populates the UI with the person's details retrieved from the API.
     *
     * @param person The PersonDetail object containing all the actor's information.
     *               This was automatically deserialized from JSON by Retrofit + Gson.
     */
    private void displayPersonDetails(PersonDetail person) {
        // Set the actor's name
        tvActorName.setText(person.getName());

        // Set biography — show a default message if TMDb doesn't have one
        String biography = person.getBiography();
        if (biography != null && !biography.isEmpty()) {
            tvBiography.setText(biography);
        } else {
            tvBiography.setText("No biography available for this person.");
        }

        // Calculate and display age from birthday
        // TMDb returns birthday as "YYYY-MM-DD" string (e.g., "1996-06-01")
        String birthday = person.getBirthday();
        if (birthday != null && !birthday.isEmpty()) {
            int age = calculateAge(birthday);
            // Format: "30 years (Born in June 1, 1996)"
            String formattedBirthday = formatBirthday(birthday);
            tvAge.setText(age + " years (Born in " + formattedBirthday + ")");
        } else {
            tvAge.setText("Unknown");
        }

        // Display nationality from place of birth
        // TMDb provides "place_of_birth" (e.g., "London, England, UK")
        // We extract the last part as a rough "nationality"
        String placeOfBirth = person.getPlaceOfBirth();
        if (placeOfBirth != null && !placeOfBirth.isEmpty()) {
            // Take the last segment after the last comma as the country/nationality
            String[] parts = placeOfBirth.split(",");
            tvNationality.setText(parts[parts.length - 1].trim());
        } else {
            tvNationality.setText("Unknown");
        }

        // Load the profile photo using Glide with circular cropping
        // Glide handles: downloading → caching → decoding → transforming → displaying
        String photoUrl = person.getFullProfileUrl();
        if (photoUrl != null) {
            Glide.with(this)
                    .load(photoUrl)
                    // RequestOptions.circleCropTransform() clips the image to a perfect circle.
                    // This is much easier than creating a custom circular ImageView class.
                    .apply(RequestOptions.circleCropTransform())
                    // placeholder() shows while the image loads (better UX than a blank space)
                    .placeholder(R.drawable.bg_circle_white)
                    .into(ivActorPhoto);
        }
    }

    /**
     * Calculates a person's age from their birthday string.
     *
     * DATE PARSING EXPLANATION:
     * - SimpleDateFormat parses strings into Date objects using a pattern.
     *   "yyyy-MM-dd" matches "1996-06-01" (year-month-day).
     * - Calendar is Java's date manipulation class — you can get year, month, day,
     *   and do arithmetic (add days, compare dates, etc.).
     * - We compare the birth year to the current year, then adjust down by 1
     *   if they haven't had their birthday yet this year.
     *
     * @param birthday Date string in "yyyy-MM-dd" format from TMDb API
     * @return Calculated age in years, or 0 if parsing fails
     */
    private int calculateAge(String birthday) {
        try {
            // Parse the birthday string into a Date object
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date birthDate = sdf.parse(birthday);
            if (birthDate == null) return 0;

            // Get Calendar instances for birth date and today
            Calendar birthCal = Calendar.getInstance();
            birthCal.setTime(birthDate);
            Calendar today = Calendar.getInstance();

            // Basic age = current year - birth year
            int age = today.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR);

            // Adjust: if birthday hasn't occurred yet this year, subtract 1
            // Example: Born June 1, 1996. If today is March 15, 2026, they're still 29, not 30.
            if (today.get(Calendar.DAY_OF_YEAR) < birthCal.get(Calendar.DAY_OF_YEAR)) {
                age--;
            }

            return age;
        } catch (ParseException e) {
            // If the date string format is unexpected, log it and return 0
            Log.e(TAG, "Failed to parse birthday: " + birthday);
            return 0;
        }
    }

    /**
     * Formats a "yyyy-MM-dd" date string into a human-readable format.
     * Example: "1996-06-01" → "June 1, 1996"
     *
     * SimpleDateFormat patterns:
     * - "MMMM" = full month name (January, February, ...)
     * - "d" = day without leading zero (1, 2, ... 31)
     * - "yyyy" = four-digit year
     */
    private String formatBirthday(String birthday) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMMM d, yyyy", Locale.US);
            Date date = inputFormat.parse(birthday);
            if (date != null) {
                return outputFormat.format(date);
            }
        } catch (ParseException e) {
            Log.e(TAG, "Failed to format birthday: " + birthday);
        }
        return birthday; // Return the original string as fallback
    }

    /**
     * Fetches the list of movies this person has appeared in.
     *
     * This is a second, independent API call. We make it separately from the person
     * details call because:
     * 1. The data comes from a different endpoint (/person/{id}/movie_credits)
     * 2. Running them in parallel (both enqueued at the same time) is faster than
     *    waiting for one to finish before starting the other.
     */
    private void loadPersonMovieCredits() {
        TMDbApi.getMovieService()
                .getPersonMovieCredits(personId, TMDbApi.API_KEY)
                .enqueue(new Callback<PersonCreditsResponse>() {
                    @Override
                    public void onResponse(Call<PersonCreditsResponse> call,
                                           Response<PersonCreditsResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            displayKnownForMovies(response.body().getCast());
                        }
                    }

                    @Override
                    public void onFailure(Call<PersonCreditsResponse> call, Throwable t) {
                        Log.e(TAG, "Failed to load movie credits: " + t.getMessage());
                    }
                });
    }

    /**
     * Displays the "Known for" section with the actor's top 5 movies.
     *
     * DYNAMIC VIEW CREATION:
     * Instead of defining views in XML (which requires knowing the count at design time),
     * we create TextViews in Java code and add them to a container LinearLayout.
     * This pattern is useful when:
     * - The number of items depends on data (API response)
     * - The list is short (< 10 items) — for longer lists, use RecyclerView
     * - Each item is simple (just text) — complex items need RecyclerView + ViewHolder
     *
     * @param movies List of all movies this person has appeared in
     */
    private void displayKnownForMovies(List<Movie> movies) {
        if (movies == null || movies.isEmpty()) return;

        // Show only the top 5 movies (limit the list)
        // Math.min ensures we don't crash if there are fewer than 5 movies
        int limit = Math.min(5, movies.size());

        for (int i = 0; i < limit; i++) {
            Movie movie = movies.get(i);

            // Create a new TextView for each movie title
            TextView movieView = new TextView(this);

            // Add a yellow bullet point before the movie title using SpannableString
            // SpannableString lets you style different parts of a string differently
            // (e.g., bullet in yellow, title in dark gray)
            String bulletText = "•  " + movie.getTitle(); // • is the Unicode bullet character
            SpannableString spannable = new SpannableString(bulletText);

            // Color just the bullet character (index 0) in yellow
            // ForegroundColorSpan changes the text color of the specified range
            spannable.setSpan(
                    new ForegroundColorSpan(Color.parseColor("#FFC107")), // Yellow color
                    0, 1,  // Start and end index (just the bullet character)
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE  // Don't extend the span if text is inserted
            );

            movieView.setText(spannable);
            movieView.setTextSize(15);
            movieView.setTextColor(getResources().getColor(R.color.text_dark));
            movieView.setPadding(0, 12, 0, 12); // Vertical padding between items

            // Add the dynamically created TextView to the LinearLayout container
            llKnownForList.addView(movieView);
        }
    }
}
