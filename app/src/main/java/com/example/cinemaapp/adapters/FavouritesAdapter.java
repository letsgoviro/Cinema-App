package com.example.cinemaapp.adapters;

import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.example.cinemaapp.R;

/**
 * FavouritesAdapter connects favourite movie data (from SQLite) to the RecyclerView UI.
 *
 * KEY CONCEPTS DEMONSTRATED:
 *
 * 1. RECYCLER VIEW ADAPTER PATTERN:
 *    RecyclerView is the most efficient way to display scrollable lists in Android.
 *    The Adapter acts as a bridge between the data and the UI:
 *    - It tells the RecyclerView how many items exist (getItemCount)
 *    - It creates the views for each item (onCreateViewHolder)
 *    - It fills those views with data (onBindViewHolder)
 *
 * 2. VIEW HOLDER PATTERN:
 *    ViewHolder caches the view references (findViewById is expensive).
 *    Instead of calling findViewById every time an item scrolls into view,
 *    we do it once when the ViewHolder is created and reuse those references.
 *    This is what makes RecyclerView smooth even with hundreds of items.
 *
 * 3. CURSOR-BASED DATA:
 *    Unlike typical adapters that use a List<Object>, this adapter reads data
 *    from a SQLite Cursor. A Cursor is a pointer to database query results —
 *    you move it to a row (moveToPosition) and read column values.
 *    This avoids creating a separate List when the data is already in the DB.
 *
 * 4. LISTENER INTERFACE (CALLBACK PATTERN):
 *    The adapter doesn't handle button clicks itself — it delegates to the Activity
 *    via a listener interface. This keeps the adapter focused on display logic only.
 *    The Activity implements the interface and handles the actual business logic
 *    (removing from DB, opening trailer, etc.).
 */
public class FavouritesAdapter extends RecyclerView.Adapter<FavouritesAdapter.ViewHolder> {

    // The Cursor pointing to SQLite query results (favourite movies)
    private Cursor cursor;

    // Listener for button clicks — the Activity will implement this interface
    private final OnFavouriteActionListener listener;

    /**
     * Listener interface — defines the actions the adapter can trigger.
     *
     * WHY USE AN INTERFACE?
     * - Separation of concerns: the adapter handles display, the activity handles logic.
     * - Testability: you can swap in a mock listener for testing.
     * - Reusability: the adapter works with any class that implements this interface.
     *
     * This is the "Observer" or "Callback" design pattern in action.
     */
    public interface OnFavouriteActionListener {
        /**
         * Called when the user taps the "Remove" button on a favourite movie.
         * @param movieId The TMDb movie ID to remove from favourites
         */
        void onRemove(int movieId);

        /**
         * Called when the user taps the "Watch Trailer" button.
         * @param movieId The TMDb movie ID to fetch the trailer for
         * @param title The movie title (used for display in the trailer screen)
         */
        void onWatchTrailer(int movieId, String title);
    }

    /**
     * Constructor — the Activity passes itself as the listener.
     *
     * @param cursor   SQLite Cursor containing favourite movies
     * @param listener The Activity that will handle button clicks
     */
    public FavouritesAdapter(Cursor cursor, OnFavouriteActionListener listener) {
        this.cursor = cursor;
        this.listener = listener;
    }

    /**
     * Called when RecyclerView needs a new ViewHolder (a new item view).
     * This happens when:
     * - The list first loads and needs to fill the visible area
     * - A new item scrolls into view and there's no recycled ViewHolder available
     *
     * LayoutInflater converts the XML layout file into actual View objects.
     * Think of it as "reading a blueprint and building the actual house."
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favourite, parent, false);
        // parent = the RecyclerView itself
        // false = don't attach to parent yet (RecyclerView handles that)
        return new ViewHolder(view);
    }

    /**
     * Called when a ViewHolder needs to display data for a specific position.
     * This is where you fill the views with actual data from the Cursor.
     *
     * IMPORTANT: This method is called frequently as the user scrolls!
     * Keep it fast — avoid heavy computations, object creation, or network calls here.
     * The only "heavy" operation we allow is Glide image loading because Glide
     * handles caching and async loading internally.
     *
     * @param holder   The ViewHolder to populate with data
     * @param position The position in the list (0-indexed)
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // Move the Cursor to the requested position
        // Cursor is like a pointer — you move it to a row, then read columns from that row
        if (!cursor.moveToPosition(position)) {
            return; // Safety check: if the position is invalid, do nothing
        }

        // Read data from the Cursor columns
        // getColumnIndexOrThrow() finds the column by name — throws if column doesn't exist
        // This is safer than using hardcoded column indices (which break if schema changes)
        int movieId = cursor.getInt(cursor.getColumnIndexOrThrow("movie_id"));
        String title = cursor.getString(cursor.getColumnIndexOrThrow("movie_title"));
        String posterPath = cursor.getString(cursor.getColumnIndexOrThrow("poster_path"));

        // Load the movie backdrop/poster image using Glide
        // IMAGE URL CONSTRUCTION:
        // TMDb stores just the path (e.g., "/abc123.jpg"). We prepend the base URL + size.
        // "w780" = 780px wide image — good for wide backdrop cards.
        if (posterPath != null && !posterPath.isEmpty()) {
            String imageUrl = "https://image.tmdb.org/t/p/w780" + posterPath;
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .transform(new CenterCrop())  // Fill the ImageView, crop overflow
                    .into(holder.ivMovieBackdrop);
        }

        // Set up the "Remove" button click listener
        // When clicked, notify the Activity via the listener interface
        holder.btnRemove.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRemove(movieId);
            }
        });

        // Set up the "Watch Trailer" button click listener
        holder.btnWatchTrailer.setOnClickListener(v -> {
            if (listener != null) {
                listener.onWatchTrailer(movieId, title);
            }
        });
    }

    /**
     * Returns the total number of items in the data set.
     * RecyclerView uses this to know how many items to display and when to stop scrolling.
     *
     * cursor.getCount() returns the number of rows in the query result.
     * If cursor is null (no data loaded yet), we return 0.
     */
    @Override
    public int getItemCount() {
        return cursor != null ? cursor.getCount() : 0;
    }

    /**
     * Swaps the old Cursor with a new one (e.g., after removing a favourite).
     *
     * WHY SWAP INSTEAD OF JUST CALLING notifyDataSetChanged()?
     * When data changes (item removed), we need a fresh Cursor from the database.
     * The old Cursor points to stale data. We close the old one (free resources)
     * and use the new one, then tell the RecyclerView to refresh.
     *
     * @param newCursor Fresh Cursor from a new database query
     */
    public void swapCursor(Cursor newCursor) {
        // Close the old cursor to free database resources
        // Not closing cursors causes memory leaks!
        if (cursor != null) {
            cursor.close();
        }
        cursor = newCursor;
        // notifyDataSetChanged() tells RecyclerView to rebind ALL visible items.
        // For small lists this is fine. For large lists, consider DiffUtil for
        // more efficient updates (only rebinds items that actually changed).
        notifyDataSetChanged();
    }

    /**
     * ViewHolder — caches view references for one list item.
     *
     * Without ViewHolder, we'd call findViewById() every time an item scrolls into view.
     * findViewById() walks the entire view tree looking for the ID — slow with complex layouts.
     * ViewHolder stores the references once, and onBindViewHolder() reuses them.
     *
     * This is why RecyclerView is called "Recycler" — it recycles ViewHolders!
     * When an item scrolls off-screen, its ViewHolder is put in a pool.
     * When a new item scrolls on-screen, a ViewHolder is pulled from the pool
     * and rebound with new data. No need to create new views = smooth scrolling.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivMovieBackdrop;
        TextView btnRemove, btnWatchTrailer;

        ViewHolder(View itemView) {
            super(itemView);
            // Find views once and cache them — these references are reused
            // every time this ViewHolder is bound to a new data item
            ivMovieBackdrop = itemView.findViewById(R.id.ivMovieBackdrop);
            btnRemove = itemView.findViewById(R.id.btnRemove);
            btnWatchTrailer = itemView.findViewById(R.id.btnWatchTrailer);
        }
    }
}
