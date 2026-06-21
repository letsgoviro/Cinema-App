package com.example.cinemaapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cinemaapp.R;
import com.example.cinemaapp.db.UserDbHelper;

/**
 * SignUpActivity lets new users create an account.
 * It collects: First Name, Last Name, Username, Email, Password, Confirm Password.
 * Data is validated and then stored in the local SQLite database.
 *
 * KEY CONCEPTS:
 * - Input validation: Checking user input before processing (empty fields, email format, password match).
 * - Patterns.EMAIL_ADDRESS: Android's built-in regex pattern for validating email addresses.
 * - Toast: A small popup message that appears briefly at the bottom of the screen.
 * - FLAG_ACTIVITY_CLEAR_TOP: If LoginActivity already exists in the stack, it brings it to the front
 *   and destroys all activities on top of it.
 */
public class SignUpActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName, etUserName, etEmail, etPassword, etConfirmPassword;
    private Button btnCreate;
    private TextView tvLoginHere, tvError;
    private UserDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        dbHelper = new UserDbHelper(this);

        // Connect all EditText fields to their XML counterparts
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etUserName = findViewById(R.id.etUserName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnCreate = findViewById(R.id.btnCreate);
        tvLoginHere = findViewById(R.id.tvLoginHere);
        tvError = findViewById(R.id.tvError);

        btnCreate.setOnClickListener(v -> attemptSignUp());

        // finish() closes this activity, returning to the previous one (LoginActivity)
        tvLoginHere.setOnClickListener(v -> finish());
    }

    /**
     * Validates all 6 input fields, checks for duplicate username,
     * then inserts the new user into the SQLite database.
     */
    private void attemptSignUp() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String userName = etUserName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        // Chain of validation checks — each returns early if it fails
        if (TextUtils.isEmpty(firstName)) { showError("Please enter your first name"); return; }
        if (TextUtils.isEmpty(lastName)) { showError("Please enter your last name"); return; }
        if (TextUtils.isEmpty(userName)) { showError("Please enter a username"); return; }
        if (TextUtils.isEmpty(email)) { showError("Please enter your email"); return; }

        // Patterns.EMAIL_ADDRESS is a prebuilt regex that validates email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Please enter a valid email");
            return;
        }
        if (TextUtils.isEmpty(password)) { showError("Please enter a password"); return; }
        if (password.length() < 6) { showError("Password must be at least 6 characters"); return; }
        if (!password.equals(confirmPassword)) { showError("Passwords do not match"); return; }

        // Check if someone already registered with this username
        if (dbHelper.checkUserExists(userName)) {
            showError("Username already taken");
            return;
        }

        // Insert the new user into the database
        boolean success = dbHelper.addUser(firstName, lastName, userName, email, password);
        if (success) {
            // Toast.LENGTH_SHORT shows for ~2 seconds, LENGTH_LONG for ~3.5 seconds
            Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();

            // Go back to Login screen so user can log in with their new account
            Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        } else {
            showError("Registration failed. Please try again.");
        }
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
