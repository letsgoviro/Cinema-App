package com.example.cinemaapp.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.cinemaapp.models.Movie;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * UserDbHelper manages the local SQLite database for user accounts and favourites.
 *
 * KEY CONCEPTS:
 * - SQLiteOpenHelper: Android's built-in helper class for creating and managing SQLite databases.
 *   You override onCreate() to create tables and onUpgrade() to handle schema changes.
 * - ContentValues: A key-value map used to insert/update rows in SQLite (like a HashMap for database rows).
 * - Cursor: The result of a database query — you iterate through rows using moveToFirst()/moveToNext().
 * - Password hashing: We never store plain-text passwords! We use SHA-256 to create a one-way hash.
 *   When checking login, we hash the entered password and compare it to the stored hash.
 */
public class UserDbHelper extends SQLiteOpenHelper {

    // Database configuration constants
    private static final String DATABASE_NAME = "cinema_users.db";  // File name on device
    private static final int DATABASE_VERSION = 3;  // Increment this when you change the schema

    // Users table column names as constants (avoids typos and makes refactoring easier)
    private static final String TABLE_USERS = "users";
    private static final String COL_ID = "id";
    private static final String COL_FIRST_NAME = "first_name";
    private static final String COL_LAST_NAME = "last_name";
    private static final String COL_USERNAME = "username";
    private static final String COL_EMAIL = "email";
    private static final String COL_PASSWORD = "password";

    // Favourites table for storing saved movies
    private static final String TABLE_FAVOURITES = "favourites";
    private static final String COL_FAV_ID = "id";
    private static final String COL_MOVIE_ID = "movie_id";
    private static final String COL_MOVIE_TITLE = "movie_title";
    private static final String COL_POSTER_PATH = "poster_path";
    private static final String COL_USER_ID = "user_username";

    // Movie cache table — lets the Home screen show a last-known list when offline
    private static final String TABLE_MOVIE_CACHE = "movie_cache";
    private static final String COL_CACHE_CATEGORY = "category";
    private static final String COL_CACHE_JSON = "json";
    private static final String COL_CACHE_TIME = "cached_at";

    /**
     * Constructor — called when creating a new instance.
     * The super() call tells SQLiteOpenHelper the database name and version.
     */
    public UserDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Called ONCE when the database is first created.
     * This is where you define your table structure using SQL CREATE TABLE statements.
     * UNIQUE constraint on username and email prevents duplicate accounts.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FIRST_NAME + " TEXT NOT NULL, " +
                COL_LAST_NAME + " TEXT NOT NULL, " +
                COL_USERNAME + " TEXT UNIQUE NOT NULL, " +
                COL_EMAIL + " TEXT UNIQUE NOT NULL, " +
                COL_PASSWORD + " TEXT NOT NULL)";
        db.execSQL(createUsersTable);

        // Favourites table stores which movies each user has saved
        String createFavouritesTable = "CREATE TABLE " + TABLE_FAVOURITES + " (" +
                COL_FAV_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_MOVIE_ID + " INTEGER NOT NULL, " +
                COL_MOVIE_TITLE + " TEXT NOT NULL, " +
                COL_POSTER_PATH + " TEXT, " +
                COL_USER_ID + " TEXT NOT NULL, " +
                "UNIQUE(" + COL_MOVIE_ID + ", " + COL_USER_ID + "))";
        db.execSQL(createFavouritesTable);

        // Movie cache table — one row per Home screen section (popular/top_rated/now_playing)
        String createMovieCacheTable = "CREATE TABLE " + TABLE_MOVIE_CACHE + " (" +
                COL_CACHE_CATEGORY + " TEXT PRIMARY KEY, " +
                COL_CACHE_JSON + " TEXT NOT NULL, " +
                COL_CACHE_TIME + " INTEGER NOT NULL)";
        db.execSQL(createMovieCacheTable);
    }

    /**
     * Called when DATABASE_VERSION is incremented.
     * In production apps, you'd write migration logic here.
     * For learning, we just drop and recreate tables (WARNING: this deletes all data!).
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVOURITES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MOVIE_CACHE);
        onCreate(db);
    }

    // ==================== USER METHODS ====================

    /**
     * Inserts a new user into the database.
     * @return true if the insert succeeded, false if it failed (e.g., duplicate username)
     */
    public boolean addUser(String firstName, String lastName, String username, String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();  // Opens DB in write mode

        // ContentValues works like a HashMap — put column name → value pairs
        ContentValues values = new ContentValues();
        values.put(COL_FIRST_NAME, firstName);
        values.put(COL_LAST_NAME, lastName);
        values.put(COL_USERNAME, username);
        values.put(COL_EMAIL, email);
        values.put(COL_PASSWORD, hashPassword(password));  // NEVER store plain text passwords!

        // insert() returns the row ID on success, or -1 on failure
        long result = db.insert(TABLE_USERS, null, values);
        return result != -1;
    }

    /**
     * Checks if a username + password combination exists (for login).
     * We hash the provided password and compare it to the stored hash.
     */
    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();  // Opens DB in read-only mode
        String hashedPassword = hashPassword(password);

        // query() is a safe way to query — it uses parameterized queries to prevent SQL injection
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COL_ID},                           // Columns to return
                COL_USERNAME + "=? AND " + COL_PASSWORD + "=?", // WHERE clause with ? placeholders
                new String[]{username, hashedPassword},          // Values for the ? placeholders
                null, null, null);                               // groupBy, having, orderBy

        boolean exists = cursor.getCount() > 0;  // If any rows matched, the user exists
        cursor.close();  // ALWAYS close cursors to free memory!
        return exists;
    }

    /** Checks if a username is already taken (for registration). */
    public boolean checkUserExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ID},
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    /** Checks if an email is registered (for forgot password). */
    public boolean checkEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_ID},
                COL_EMAIL + "=?", new String[]{email}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    /** Retrieves the first name for a given username (for the home greeting). */
    public String getUserFirstName(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_FIRST_NAME},
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        String firstName = "";
        if (cursor.moveToFirst()) {
            firstName = cursor.getString(0);  // Get the first column (index 0) of the first row
        }
        cursor.close();
        return firstName;
    }

    /** Retrieves the email for a given username (for the profile screen). */
    public String getUserEmail(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_EMAIL},
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        String email = "";
        if (cursor.moveToFirst()) {
            email = cursor.getString(0);
        }
        cursor.close();
        return email;
    }

    /** Retrieves the last name for a given username. */
    public String getUserLastName(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_LAST_NAME},
                COL_USERNAME + "=?", new String[]{username}, null, null, null);
        String lastName = "";
        if (cursor.moveToFirst()) {
            lastName = cursor.getString(0);
        }
        cursor.close();
        return lastName;
    }

    // ==================== FAVOURITES METHODS ====================

    /** Adds a movie to the user's favourites list. Returns true on success. */
    public boolean addFavourite(String username, int movieId, String title, String posterPath) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MOVIE_ID, movieId);
        values.put(COL_MOVIE_TITLE, title);
        values.put(COL_POSTER_PATH, posterPath);
        values.put(COL_USER_ID, username);
        // insertWithOnConflict with CONFLICT_IGNORE prevents crashes on duplicate entries
        long result = db.insertWithOnConflict(TABLE_FAVOURITES, null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
        return result != -1;
    }

    /** Removes a movie from the user's favourites list. */
    public void removeFavourite(String username, int movieId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_FAVOURITES,
                COL_MOVIE_ID + "=? AND " + COL_USER_ID + "=?",
                new String[]{String.valueOf(movieId), username});
    }

    /** Checks if a movie is in the user's favourites. */
    public boolean isFavourite(String username, int movieId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVOURITES, new String[]{COL_FAV_ID},
                COL_MOVIE_ID + "=? AND " + COL_USER_ID + "=?",
                new String[]{String.valueOf(movieId), username}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    /**
     * Returns a Cursor containing all favourites for a user.
     * The caller is responsible for closing this cursor!
     */
    public Cursor getFavourites(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_FAVOURITES, null,
                COL_USER_ID + "=?", new String[]{username},
                null, null, COL_FAV_ID + " DESC");  // DESC = newest first
    }

    // ==================== MOVIE CACHE (offline support) ====================

    /**
     * Saves the given movie list under a category key ("popular", "top_rated", "now_playing")
     * so it can be shown later if the API request fails (e.g. no internet connection).
     * Overwrites any previous cache for that category.
     */
    public void cacheMovies(String category, List<Movie> movies) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CACHE_CATEGORY, category);
        values.put(COL_CACHE_JSON, new Gson().toJson(movies));
        values.put(COL_CACHE_TIME, System.currentTimeMillis());
        db.insertWithOnConflict(TABLE_MOVIE_CACHE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Returns the last cached movie list for a category, or an empty list if nothing
     * has been cached yet.
     */
    public List<Movie> getCachedMovies(String category) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_MOVIE_CACHE, new String[]{COL_CACHE_JSON},
                COL_CACHE_CATEGORY + "=?", new String[]{category}, null, null, null);
        List<Movie> movies = Collections.emptyList();
        if (cursor.moveToFirst()) {
            String json = cursor.getString(0);
            Type listType = new TypeToken<ArrayList<Movie>>() {}.getType();
            List<Movie> parsed = new Gson().fromJson(json, listType);
            if (parsed != null) movies = parsed;
        }
        cursor.close();
        return movies;
    }

    // ==================== SECURITY ====================

    /**
     * Hashes a password using SHA-256 algorithm.
     * SHA-256 is a one-way function: you can hash "password123" → "ef92...",
     * but you CANNOT reverse "ef92..." back to "password123".
     * This means even if the database is stolen, passwords are safe.
     */
    private String hashPassword(String password) {
        try {
            // MessageDigest provides cryptographic hash functions
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());

            // Convert byte array to hexadecimal string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);  // 0xff & b handles signed bytes
                if (hex.length() == 1) hexString.append('0'); // Pad single digits with leading zero
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            // This should never happen as SHA-256 is always available in Java
            return password;
        }
    }
}
