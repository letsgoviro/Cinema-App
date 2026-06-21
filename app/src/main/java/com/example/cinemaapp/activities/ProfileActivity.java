package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cinemaapp.R;
import com.example.cinemaapp.db.UserDbHelper;

/**
 * ProfileActivity displays the logged-in user's account information and provides logout.
 *
 * KEY CONCEPTS DEMONSTRATED:
 *
 * 1. SHARED PREFERENCES FOR SESSION MANAGEMENT:
 *    SharedPreferences ("cinema_prefs") stores the current session:
 *    - "username" = who is logged in
 *    - "is_logged_in" = whether someone is logged in (boolean)
 *
 *    This is a simple session mechanism for local-only apps. In production apps
 *    with servers, you'd use tokens (JWT, OAuth) instead.
 *
 *    Reading: prefs.getString("key", "default")
 *    Writing: prefs.edit().putString("key", "value").apply()
 *    Clearing: prefs.edit().clear().apply()
 *
 * 2. LOGOUT FLOW:
 *    Logging out means:
 *    a) Clear SharedPreferences (forget who was logged in)
 *    b) Navigate to LoginActivity
 *    c) Clear the back stack so pressing "Back" doesn't return to the app
 *
 *    FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK creates a fresh task
 *    with LoginActivity as the only Activity. This means pressing "Back" on
 *    the login screen exits the app (correct behavior — user is logged out).
 *
 * 3. DATABASE QUERIES FOR USER INFO:
 *    We store user details (name, email) in SQLite and retrieve them here.
 *    This is more secure than storing everything in SharedPreferences because:
 *    - SharedPreferences is a plain XML file (easily readable on rooted devices)
 *    - SQLite can be encrypted (with SQLCipher library)
 *    - Database is better for structured data with multiple fields
 *
 * 4. BOTTOM NAVIGATION PATTERN:
 *    Same navigation bar on all main screens (Home, Search, Favourites, Profile).
 *    The active tab is visually distinguished (bold + dark color).
 *    This provides consistent UX — the user always knows where they are.
 */
public class ProfileActivity extends AppCompatActivity {

    // UI references
    private TextView tvFullName, tvEmail, tvUsername, btnLogout;

    // Data layer
    private SharedPreferences prefs;
    private UserDbHelper dbHelper;
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Step 1: Get SharedPreferences and read the current username
        // MODE_PRIVATE = only this app can read/write this preferences file
        prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
        username = prefs.getString("username", "");

        // Step 2: Initialize the database helper for user queries
        dbHelper = new UserDbHelper(this);

        // Step 3: Connect views and populate with user data
        initViews();
        displayUserInfo();

        // Step 4: Set up button listeners
        setupLogout();
        setupBottomNav();
    }

    /**
     * Connects Java variables to XML layout views using their resource IDs.
     */
    private void initViews() {
        tvFullName = findViewById(R.id.tvFullName);
        tvEmail = findViewById(R.id.tvEmail);
        tvUsername = findViewById(R.id.tvUsername);
        btnLogout = findViewById(R.id.btnLogout);
    }

    /**
     * Reads user information from the database and displays it on screen.
     *
     * DATA FLOW:
     * 1. username comes from SharedPreferences (set during login)
     * 2. We use the username to query SQLite for firstName, lastName, email
     * 3. Display the data in the TextViews
     *
     * WHY QUERY THE DATABASE INSTEAD OF STORING EVERYTHING IN SHARED PREFS?
     * - Single source of truth: user data lives in one place (the DB)
     * - If user data changes (e.g., name update), SharedPreferences wouldn't be in sync
     * - SharedPreferences is meant for settings/flags, not structured user profiles
     */
    private void displayUserInfo() {
        // Query the database for the user's details
        String firstName = dbHelper.getUserFirstName(username);
        String lastName = dbHelper.getUserLastName(username);
        String email = dbHelper.getUserEmail(username);

        // Display full name (first + last combined)
        tvFullName.setText(firstName + " " + lastName);

        // Display email
        tvEmail.setText(email);

        // Display username with @ prefix for clarity (like social media handles)
        tvUsername.setText("@" + username);
    }

    /**
     * Sets up the logout button click listener.
     *
     * LOGOUT LOGIC EXPLAINED:
     * 1. prefs.edit() gets an Editor object — changes are staged, not immediate.
     * 2. .clear() removes ALL key-value pairs from this SharedPreferences file.
     *    This logs the user out by removing their session data.
     * 3. .apply() saves the changes asynchronously (doesn't block the UI thread).
     *    Alternative: .commit() saves synchronously and returns a boolean (slower).
     *
     * INTENT FLAGS FOR CLEAN LOGOUT:
     * - FLAG_ACTIVITY_NEW_TASK: Starts LoginActivity in a new task (fresh start)
     * - FLAG_ACTIVITY_CLEAR_TASK: Clears the entire back stack (all previous Activities)
     *
     * Combined, these flags ensure:
     * - The user can't press "Back" to return to the app after logout
     * - No old Activities remain in memory (clean slate)
     * - The login screen is the new root of the task
     */
    private void setupLogout() {
        btnLogout.setOnClickListener(v -> {
            // Clear all session data from SharedPreferences
            prefs.edit().clear().apply();

            // Navigate to LoginActivity with a clean back stack
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            // These flags together create a "fresh start" — no going back
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);

            // finish() this activity so it's removed from memory
            finish();
        });
    }

    /**
     * Sets up the bottom navigation bar click listeners.
     *
     * NAVIGATION STRATEGY:
     * Each tab click:
     * 1. Creates an Intent for the target Activity
     * 2. Sets FLAG_ACTIVITY_CLEAR_TOP to avoid Activity duplication
     * 3. Starts the new Activity
     * 4. Calls finish() to remove this Activity from the back stack
     *
     * This approach keeps the back stack clean — the user won't get stuck in
     * an infinite loop of Activities when pressing the back button.
     */
    private void setupBottomNav() {
        // HOME tab
        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        // SEARCH tab
        findViewById(R.id.navSearch).setOnClickListener(v -> {
            Intent intent = new Intent(this, SearchActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        // FAVOURITES tab
        findViewById(R.id.navFavourites).setOnClickListener(v -> {
            Intent intent = new Intent(this, FavouritesActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }
}
