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
import com.example.cinemaapp.R;
import com.example.cinemaapp.models.Movie;

import java.util.ArrayList;
import java.util.List;

/**
 * PopularMovieAdapter displays popular movies in a horizontal carousel.
 *
 * KEY CONCEPTS:
 * - RecyclerView.Adapter: The base class for all RecyclerView adapters. You MUST override:
 *   1. onCreateViewHolder() — inflates the XML layout for each item
 *   2. onBindViewHolder() — populates the views with data for a specific position
 *   3. getItemCount() — returns how many items are in the list
 *
 * - ViewHolder pattern: Instead of calling findViewById() every time a row appears,
 *   ViewHolder stores references to the views once. This makes scrolling much smoother.
 *
 * - Glide: An image loading library that handles downloading, caching, and displaying images.
 *   Without it, you'd need to manually download images on a background thread,
 *   cache them, and handle memory management — Glide does all of this for you.
 *
 * - Listener interface: A callback pattern that lets the adapter notify the Activity
 *   when a movie is clicked, without the adapter needing to know about the Activity.
 */
public class PopularMovieAdapter extends RecyclerView.Adapter<PopularMovieAdapter.ViewHolder> {

    private List<Movie> movies = new ArrayList<>();
    private OnItemClickListener listener;  // Optional click listener

    /**
     * Functional interface for click events.
     * Using an interface decouples the adapter from the activity —
     * the adapter doesn't need to know what happens when a movie is clicked.
     */
    public interface OnItemClickListener {
        void onItemClick(Movie movie);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    /**
     * Updates the movie list and refreshes the RecyclerView.
     * notifyDataSetChanged() tells the RecyclerView to re-draw all visible items.
     */
    public void setMovies(List<Movie> movies) {
        this.movies = movies;
        notifyDataSetChanged();
    }

    /**
     * Called when RecyclerView needs a NEW ViewHolder (i.e., a new item view).
     * This only happens for items that are visible + a small buffer.
     * For example, if 3 items are visible, only ~5 ViewHolders are created total.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // LayoutInflater converts XML layout files into actual View objects
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie_popular, parent, false);
        return new ViewHolder(view);
    }

    /**
     * Called when RecyclerView wants to display data at a specific position.
     * The ViewHolder might be recycled from a previous position, so we MUST
     * set ALL fields (don't assume any previous state).
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Movie movie = movies.get(position);

        holder.tvTitle.setText(movie.getTitle());
        holder.tvRating.setText(String.valueOf(movie.getVoteAverage()));

        // Use backdrop for wider images, fall back to poster
        String imageUrl = movie.getBackdropPath() != null
                ? movie.getFullBackdropUrl()
                : movie.getFullPosterUrl();

        // Glide loads the image asynchronously and caches it for reuse
        Glide.with(holder.itemView.getContext())
                .load(imageUrl)
                .transform(new CenterCrop())  // Crop to fill the ImageView
                .into(holder.ivPoster);

        // Set click listener on the entire item view
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(movie);
        });
    }

    @Override
    public int getItemCount() {
        return movies.size();
    }

    /**
     * ViewHolder caches view references so we don't call findViewById() repeatedly.
     * Each ViewHolder corresponds to one visible item in the RecyclerView.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPoster;
        TextView tvTitle, tvRating;

        ViewHolder(View itemView) {
            super(itemView);
            // Find views ONCE and store them as fields
            ivPoster = itemView.findViewById(R.id.ivMoviePoster);
            tvTitle = itemView.findViewById(R.id.tvMovieTitle);
            tvRating = itemView.findViewById(R.id.tvRating);
        }
    }
}
