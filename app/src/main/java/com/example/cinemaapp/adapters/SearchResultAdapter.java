package com.example.cinemaapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.example.cinemaapp.R;
import com.example.cinemaapp.models.Movie;

import java.util.ArrayList;
import java.util.List;

/**
 * SearchResultAdapter - RecyclerView adapter for displaying movie search results in a grid.
 *
 * LEARNING NOTES — RecyclerView Adapter Pattern:
 * ================================================
 * RecyclerView is Android's most important list/grid widget. Unlike the older ListView,
 * it "recycles" item views — when a movie card scrolls off-screen, RecyclerView reuses
 * that same View object for a new movie scrolling into view. This saves memory and
 * makes scrolling smooth even with hundreds of items.
 *
 * An Adapter is the bridge between your DATA (List<Movie>) and the VIEWS (item_search_result.xml).
 * It has three key responsibilities:
 *   1. onCreateViewHolder() — inflate the XML layout to create a new view (called sparingly)
 *   2. onBindViewHolder()   — fill an existing view with data for a specific position
 *   3. getItemCount()       — tell RecyclerView how many items exist
 *
 * The ViewHolder pattern caches findViewById() calls. Without it, Android would search
 * the view tree for each widget EVERY time a row is displayed — expensive with many items.
 * ViewHolder stores references once so subsequent binds just update the widgets directly.
 *
 * CLICK LISTENER PATTERN:
 * ========================
 * We define an interface (OnMovieClickListener) that the Activity implements.
 * This is the "callback" or "listener" pattern — the adapter doesn't know or care
 * what happens when a movie is clicked. It just calls the interface method, and
 * the Activity decides what to do (e.g., open MovieDetailActivity).
 * This keeps the adapter reusable — any Activity can use it with different click behavior.
 */
public class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.ViewHolder> {

    /**
     * The list of movies to display. Initialized as empty ArrayList to avoid
     * NullPointerException if getItemCount() is called before setMovies().
     */
    private List<Movie> movies = new ArrayList<>();

    /**
     * The click listener — set by the Activity that creates this adapter.
     * Can be null if no click handling is needed.
     */
    private OnMovieClickListener listener;

    /**
     * Callback interface for movie click events.
     *
     * LEARNING NOTE — Why use an interface instead of handling clicks in the adapter?
     * The adapter's job is to display data, not to navigate between screens.
     * By defining this interface, we follow the "Single Responsibility Principle":
     *   - Adapter: displays movies
     *   - Activity: handles navigation
     * The Activity implements this interface and passes itself to the adapter.
     */
    public interface OnMovieClickListener {
        /**
         * Called when the user taps on a movie card.
         * @param movie The Movie object that was clicked, containing id, title, etc.
         */
        void onMovieClick(Movie movie);
    }

    /**
     * Constructor that accepts a click listener.
     *
     * @param listener The object (usually an Activity) that will handle movie clicks.
     *                 Pass null if you don't need click handling.
     */
    public SearchResultAdapter(OnMovieClickListener listener) {
        this.listener = listener;
    }

    /**
     * Updates the adapter's data and refreshes the UI.
     *
     * LEARNING NOTE — notifyDataSetChanged():
     * This tells RecyclerView "the data changed, rebind everything."
     * It's simple but not the most efficient — for large lists, consider
     * DiffUtil.calculateDiff() which only updates changed items.
     * For a search screen where the entire list changes at once, this is fine.
     *
     * @param movies New list of movies to display.
     */
    public void setMovies(List<Movie> movies) {
        this.movies = movies;
        notifyDataSetChanged();
    }

    /**
     * Called when RecyclerView needs a NEW ViewHolder (a fresh view to display an item).
     *
     * LEARNING NOTE:
     * This is called only when RecyclerView needs more views than it currently has.
     * For a 3-column grid showing ~6 items on screen, this might be called ~9 times
     * (visible items + a few extras for smooth scrolling). After that, RecyclerView
     * recycles existing ViewHolders via onBindViewHolder() instead of creating new ones.
     *
     * LayoutInflater.from(context).inflate() reads the XML file and creates View objects.
     * "inflate" = "turn XML into actual UI objects in memory."
     *
     * @param parent   The RecyclerView itself (used to get context and for layout params).
     * @param viewType Used for multi-type lists (e.g., headers + items). We only have one type.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_search_result, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Called to display data for a specific position. This is where we "bind" data to the view.
     *
     * LEARNING NOTE:
     * This method is called frequently as the user scrolls. Keep it lightweight!
     * Avoid creating new objects or doing heavy computation here.
     * Glide handles image loading efficiently — it caches images in memory and on disk,
     * so re-scrolling to a previously seen movie loads the poster instantly from cache.
     *
     * @param holder   The ViewHolder containing references to the item's widgets.
     * @param position Index in the movies list (0-based).
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Movie movie = movies.get(position);

        // Set the movie title text
        holder.tvTitle.setText(movie.getTitle());

        /*
         * Load the movie poster image using Glide.
         *
         * Glide chain explained:
         *   .with(context)           — ties the image loading to this View's lifecycle
         *                              (if the Activity is destroyed, Glide cancels the load)
         *   .load(url)               — the image URL to download
         *   .transform(CenterCrop()) — scale the image to fill the ImageView, cropping edges
         *   .into(imageView)         — where to display the loaded image
         *
         * Glide automatically:
         *   - Downloads the image on a background thread (no UI freezing)
         *   - Caches it in memory and on disk (faster next time)
         *   - Handles recycled views (cancels old loads if the ViewHolder is reused)
         */
        Glide.with(holder.itemView.getContext())
                .load(movie.getFullPosterUrl())
                .transform(new CenterCrop())
                .into(holder.ivPoster);

        /*
         * Set the click listener on the entire item view.
         *
         * When the user taps this movie card, we call our listener's onMovieClick()
         * method, passing the Movie object. The Activity can then use movie.getId()
         * to open the detail screen.
         *
         * LEARNING NOTE — null check:
         * We check if listener != null to avoid a crash if the adapter was created
         * without a listener. This is defensive programming — always protect against
         * null when dealing with callbacks.
         */
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMovieClick(movie);
            }
        });
    }

    /**
     * Returns the total number of items. RecyclerView calls this to know how many
     * items to display and when to stop scrolling.
     */
    @Override
    public int getItemCount() {
        return movies.size();
    }

    /**
     * ViewHolder — caches references to the views inside each item layout.
     *
     * LEARNING NOTE — Why "static" class?
     * A static inner class does NOT hold a reference to the outer class (SearchResultAdapter).
     * This prevents potential memory leaks. If ViewHolder held a reference to the adapter,
     * and the adapter held a reference to the Activity (via the listener), the garbage
     * collector couldn't free any of them even after the Activity is destroyed.
     *
     * The ViewHolder pattern:
     * 1. In the constructor, call findViewById() ONCE for each widget
     * 2. Store the results in fields (ivPoster, tvTitle)
     * 3. In onBindViewHolder(), use these fields directly — no more searching!
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPoster;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            // Find views ONCE and cache them — this is the whole point of ViewHolder
            ivPoster = itemView.findViewById(R.id.ivSearchPoster);
            tvTitle = itemView.findViewById(R.id.tvSearchTitle);
        }
    }
}
