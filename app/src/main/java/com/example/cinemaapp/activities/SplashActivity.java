package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cinemaapp.R;

/**
 * SplashActivity is the first screen users see when the app opens.
 * It shows the cinema logo for 2.5 seconds, then decides where to go next:
 * - If the user is already logged in → go to HomeActivity
 * - If not logged in → go to LoginActivity
 *
 * KEY CONCEPTS:
 * - AppCompatActivity: Base class for activities that use the support library action bar features.
 * - SharedPreferences: A simple key-value storage for saving small pieces of data (like login state).
 * - Handler + postDelayed: A way to run code after a time delay (used here for the splash timer).
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // setContentView links this Activity to its XML layout file (activity_splash.xml)
        setContentView(R.layout.activity_splash);

        // Handler runs code on the main UI thread after a delay
        // Looper.getMainLooper() ensures we're posting to the main thread
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // SharedPreferences stores simple data that persists even when the app is closed
            // "cinema_prefs" is the name of our preferences file
            SharedPreferences prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
            boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);

            // Decide which screen to show based on login state
            Intent intent;
            if (isLoggedIn) {
                intent = new Intent(SplashActivity.this, HomeActivity.class);
            } else {
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }
            startActivity(intent);  // Launch the next activity
            finish();               // Close the splash so user can't go back to it
        }, 2500); // 2500 milliseconds = 2.5 seconds delay
    }
}
