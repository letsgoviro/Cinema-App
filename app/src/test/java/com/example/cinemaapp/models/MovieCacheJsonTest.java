package com.example.cinemaapp.models;

import static org.junit.Assert.assertEquals;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Verifies the Gson serialize/deserialize round trip that UserDbHelper's
 * movie cache (cacheMovies/getCachedMovies) relies on to store movie lists as JSON text.
 */
public class MovieCacheJsonTest {

    @Test
    public void movieListSurvivesJsonRoundTrip() {
        Gson gson = new Gson();
        List<Movie> original = new ArrayList<>();
        original.add(gson.fromJson("{\"id\":1,\"title\":\"Inception\",\"poster_path\":\"/a.jpg\"}", Movie.class));
        original.add(gson.fromJson("{\"id\":2,\"title\":\"Interstellar\",\"poster_path\":\"/b.jpg\"}", Movie.class));

        String json = gson.toJson(original);
        Type listType = new TypeToken<ArrayList<Movie>>() {}.getType();
        List<Movie> restored = gson.fromJson(json, listType);

        assertEquals(2, restored.size());
        assertEquals(1, restored.get(0).getId());
        assertEquals("Inception", restored.get(0).getTitle());
        assertEquals(2, restored.get(1).getId());
        assertEquals("Interstellar", restored.get(1).getTitle());
    }
}
