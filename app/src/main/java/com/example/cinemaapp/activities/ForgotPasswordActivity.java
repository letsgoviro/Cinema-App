package com.example.cinemaapp.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.cinemaapp.R;
import com.example.cinemaapp.db.UserDbHelper;

/**
 * ForgotPasswordActivity lets users request a password reset by entering their email.
 * In a real app, this would send an email via a backend server.
 * Here we just check if the email exists in our local SQLite database.
 *
 * KEY CONCEPTS:
 * - ContextCompat.getColor(): A safe way to get color resources that works on all Android versions.
 * - The ternary operator (? :): A shorthand if-else used here to pick red vs yellow color.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etEmail;
    private Button btnSendReset;
    private TextView tvMessage, tvBackToLogin;
    private UserDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        dbHelper = new UserDbHelper(this);

        etEmail = findViewById(R.id.etEmail);
        btnSendReset = findViewById(R.id.btnSendReset);
        tvMessage = findViewById(R.id.tvMessage);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        btnSendReset.setOnClickListener(v -> attemptReset());

        // finish() pops this activity off the stack, returning to the previous one
        tvBackToLogin.setOnClickListener(v -> finish());
    }

    /**
     * Checks if the entered email exists in the database and shows
     * either a success or error message.
     */
    private void attemptReset() {
        String email = etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            showMessage("Please enter your email", true);
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showMessage("Please enter a valid email", true);
            return;
        }

        // In a real app, you'd send an API request to your backend here
        if (dbHelper.checkEmailExists(email)) {
            showMessage("Password reset instructions sent to your email!", false);
        } else {
            showMessage("No account found with this email", true);
        }
    }

    /**
     * Displays a message in red (error) or yellow/amber (success).
     * @param message The text to display
     * @param isError true = red text, false = amber/success text
     */
    private void showMessage(String message, boolean isError) {
        tvMessage.setText(message);
        // ContextCompat.getColor() safely retrieves a color from resources
        tvMessage.setTextColor(ContextCompat.getColor(this,
                isError ? R.color.red_accent : R.color.yellow_dark));
        tvMessage.setVisibility(View.VISIBLE);
    }
}
