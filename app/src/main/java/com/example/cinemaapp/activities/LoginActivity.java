package com.example.cinemaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cinemaapp.R;
import com.example.cinemaapp.db.UserDbHelper;

/**
 * LoginActivity handles user authentication.
 * Users enter their username and password, and we check them against the SQLite database.
 *
 * KEY CONCEPTS:
 * - findViewById: Connects Java code to XML layout views using their IDs.
 * - setOnClickListener: Attaches a click handler (lambda) to a button/view.
 * - Intent: Used to navigate between activities (screens).
 * - FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK: Clears the back stack so user can't
 *   press back to return to login after logging in.
 */
public class LoginActivity extends AppCompatActivity {

    // Declare UI elements as class fields so all methods can access them
    private EditText etUsername, etPassword;
    private Button btnLogin;
    private TextView tvForgotPassword, tvSignUp, tvError;
    private UserDbHelper dbHelper;  // Our SQLite database helper

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize the database helper for checking user credentials
        dbHelper = new UserDbHelper(this);

        // Connect Java variables to XML views using their android:id
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvSignUp = findViewById(R.id.tvSignUp);
        tvError = findViewById(R.id.tvError);

        // Lambda expression: shorthand for creating a click listener
        // When LOG IN button is clicked, call attemptLogin()
        btnLogin.setOnClickListener(v -> attemptLogin());

        // Navigate to Sign Up screen when "Sign Up" text is clicked
        tvSignUp.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignUpActivity.class));
        });

        // Navigate to Forgot Password screen
        tvForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
        });
    }

    /**
     * Validates input fields and checks credentials against the database.
     * If valid, saves login state to SharedPreferences and navigates to Home.
     */
    private void attemptLogin() {
        // .trim() removes whitespace from start and end of the string
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Validate that fields are not empty
        if (TextUtils.isEmpty(username)) {
            showError("Please enter your username");
            return;  // Stop execution here if validation fails
        }
        if (TextUtils.isEmpty(password)) {
            showError("Please enter your password");
            return;
        }

        // Check username + password against the SQLite database
        if (dbHelper.checkUser(username, password)) {
            // Save login state so the app remembers the user is logged in
            SharedPreferences prefs = getSharedPreferences("cinema_prefs", MODE_PRIVATE);
            prefs.edit()
                    .putBoolean("is_logged_in", true)   // Mark as logged in
                    .putString("username", username)      // Save username for later use
                    .apply();  // apply() saves asynchronously (faster than commit())

            // Navigate to Home and clear the activity back stack
            Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            showError("Invalid username or password");
        }
    }

    /**
     * Shows an error message to the user by making the error TextView visible.
     */
    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);  // VISIBLE, INVISIBLE, or GONE
    }
}
