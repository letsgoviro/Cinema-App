package com.example.cinemaapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cinemaapp.R;
import com.example.cinemaapp.adapters.SearchResultAdapter;
import com.example.cinemaapp.api.TMDbApi;
import com.example.cinemaapp.location.LocationRegionHelper;
import com.example.cinemaapp.models.Movie;
import com.example.cinemaapp.models.MovieResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * SeeAllActivity — shows the full list of movies for one Home section
 * (Popular, Top Rated, or New Releases) in a 3-column grid.
 *
 * One shared screen handles all three sections: the caller passes which
 * TMDb list to load via the "category" extra ("popular" / "top_rated" /
 * "now_playing") and a display "title" extra, instead of us needing three
 * near-identical Activities.
 */
public class SeeAllActivity extends AppCompatActivity implements SearchResultAdapter.OnMovieClickListener {

    private static final String TAG = "SeeAllActivity";

    private RecyclerView rvResults;
    private SearchResultAdapter adapter;
    private String category;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_see_all);

        category = getIntent().getStringExtra("category");
        String title = getIntent().getStringExtra("title");

        TextView tvTitle = findViewById(R.id.tvSeeAllTitle);
        if (title != null) tvTitle.setText(title);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvResults = findViewById(R.id.rvSeeAllResults);
        rvResults.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new SearchResultAdapter(this);
        rvResults.setAdapter(adapter);

        loadMovies();
    }

    @Override
    public void onMovieClick(Movie movie) {
        Intent intent = new Intent(this, MovieDetailActivity.class);
        intent.putExtra("movie_id", movie.getId());
        startActivity(intent);
    }

    /** Loads the full list for the requested category from TMDb. */
    private void loadMovies() {
        TMDbApi.MovieService movieService = TMDbApi.getMovieService();
        String region = LocationRegionHelper.getSavedRegion(this);

        Callback<MovieResponse> callback = new Callback<MovieResponse>() {
            @Override
            public void onResponse(Call<MovieResponse> call, Response<MovieResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Movie> movies = response.body().getResults();
                    adapter.setMovies(movies);
                } else {
                    Toast.makeText(SeeAllActivity.this, "Failed to load movies", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<MovieResponse> call, Throwable t) {
                Toast.makeText(SeeAllActivity.this, "Offline — check your connection", Toast.LENGTH_SHORT).show();
            }
        };

        if ("top_rated".equals(category)) {
            movieService.getTopRatedMovies(TMDbApi.API_KEY, region).enqueue(callback);
        } else if ("now_playing".equals(category)) {
            movieService.getNowPlayingMovies(TMDbApi.API_KEY, region).enqueue(callback);
        } else {
            movieService.getPopularMovies(TMDbApi.API_KEY, region).enqueue(callback);
        }
    }
}
