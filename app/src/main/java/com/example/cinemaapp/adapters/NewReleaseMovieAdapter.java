package com.example.cinemaapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.example.cinemaapp.R;
import com.example.cinemaapp.models.Movie;

import java.util.ArrayList;
import java.util.List;

/**
 * NewReleaseMovieAdapter displays new release movies in a grid layout.
 * Only shows the poster image with no text overlay.
 */
public class NewReleaseMovieAdapter extends RecyclerView.Adapter<NewReleaseMovieAdapter.ViewHolder> {

    private List<Movie> movies = new ArrayList<>();
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Movie movie);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setMovies(List<Movie> movies) {
        this.movies = movies;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie_new_release, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Movie movie = movies.get(position);

        Glide.with(holder.itemView.getContext())
                .load(movie.getFullPosterUrl())
                .transform(new CenterCrop())
                .into(holder.ivPoster);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(movie);
        });
    }

    @Override
    public int getItemCount() { return movies.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPoster;

        ViewHolder(View itemView) {
            super(itemView);
            ivPoster = itemView.findViewById(R.id.ivMoviePoster);
        }
    }
}
