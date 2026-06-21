package com.example.cinemaapp.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.example.cinemaapp.R;
import com.example.cinemaapp.activities.CastDetailActivity;
import com.example.cinemaapp.models.CastMember;

import java.util.ArrayList;
import java.util.List;

/**
 * CastAdapter — RecyclerView adapter that displays a horizontal list of cast members.
 *
 * KEY LEARNING CONCEPTS:
 *
 * 1. THE ADAPTER PATTERN (RecyclerView.Adapter)
 *    RecyclerView doesn't know how to display your data — it delegates that job to an Adapter.
 *    The adapter acts as a bridge between your data (List<CastMember>) and the views on screen.
 *    You must implement three methods:
 *    - onCreateViewHolder(): Creates new view instances (called when RecyclerView needs a fresh view)
 *    - onBindViewHolder(): Fills an existing view with data for a specific position
 *    - getItemCount(): Tells RecyclerView how many items exist
 *
 * 2. THE VIEWHOLDER PATTERN
 *    Finding views with findViewById() is expensive. ViewHolder stores references to the views
 *    once, so we don't have to look them up every time RecyclerView recycles a view.
 *    RecyclerView REQUIRES this pattern (unlike the old ListView where it was optional).
 *
 * 3. VIEW RECYCLING
 *    RecyclerView only creates enough ViewHolders to fill the screen + a small buffer.
 *    As items scroll off screen, their ViewHolder is recycled (reused) for new items scrolling in.
 *    This is why it's called RecyclerView! This saves memory — even with 1000 items,
 *    only ~10-15 ViewHolders are ever created.
 *
 * 4. CLICK LISTENERS IN ADAPTERS
 *    We set click listeners in onBindViewHolder() because that's where we know which data item
 *    the clicked view corresponds to. We create an Intent to navigate to CastDetailActivity,
 *    passing the person_id so the detail screen knows which actor to load.
 *
 * 5. GLIDE IMAGE LOADING
 *    Glide handles the complex work of:
 *    - Downloading the image from the URL on a background thread
 *    - Caching it in memory and on disk so it doesn't re-download
 *    - Decoding the bitmap and setting it on the ImageView
 *    - CircleCrop() transforms the rectangular image into a circle
 */
public class CastAdapter extends RecyclerView.Adapter<CastAdapter.CastViewHolder> {

    /**
     * The list of cast members to display.
     * We initialize it as an empty ArrayList so it's never null — this prevents
     * NullPointerException if getItemCount() is called before setCast().
     */
    private List<CastMember> castList = new ArrayList<>();

    /**
     * Updates the data and refreshes the RecyclerView.
     *
     * notifyDataSetChanged() tells the RecyclerView that ALL items may have changed,
     * so it re-binds every visible item. For small lists this is fine.
     * For large lists or animations, you'd use DiffUtil or notifyItemInserted/Removed
     * for better performance and smooth animations.
     */
    public void setCast(List<CastMember> cast) {
        this.castList = cast;
        notifyDataSetChanged();
    }

    /**
     * Called when RecyclerView needs a NEW ViewHolder (not a recycled one).
     * This only happens when there aren't enough ViewHolders to fill the screen.
     *
     * LayoutInflater converts the XML layout (item_cast.xml) into actual View objects.
     * We pass 'parent' so the inflated view inherits the correct layout params,
     * and 'false' because RecyclerView will attach the view itself (not us).
     */
    @NonNull
    @Override
    public CastViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cast, parent, false);
        return new CastViewHolder(view);
    }

    /**
     * Called to display data at the given position.
     * This is called both for new items AND for recycled items that need new data.
     *
     * IMPORTANT: Because views are recycled, you MUST set ALL fields every time.
     * If you forget to set the image, a recycled view might still show the previous actor's photo!
     */
    @Override
    public void onBindViewHolder(@NonNull CastViewHolder holder, int position) {
        CastMember cast = castList.get(position);
        Context context = holder.itemView.getContext();

        // Set the actor's name
        holder.tvCastName.setText(cast.getName());

        /*
         * Load the actor's profile photo with Glide.
         *
         * .transform(new CircleCrop()) — Crops the image into a perfect circle.
         *   Glide's CircleCrop is a BitmapTransformation that:
         *   1. Measures the shortest side of the image
         *   2. Crops to a square centered on the image
         *   3. Masks it with a circular shape
         *   The result is cached, so the circle transformation only happens once per image.
         *
         * .placeholder() — Shows a default image while the real photo downloads.
         *   This prevents the "blank flash" that happens if you show nothing while loading.
         *
         * getFullProfileUrl() may return null if the actor has no photo on TMDb.
         * Glide handles null URLs gracefully by showing the placeholder/error image.
         */
        Glide.with(context)
                .load(cast.getFullProfileUrl())
                .transform(new CircleCrop())
                .placeholder(android.R.drawable.ic_menu_myplaces)
                .error(android.R.drawable.ic_menu_myplaces)
                .into(holder.ivCastPhoto);

        /*
         * Set up click listener to navigate to CastDetailActivity.
         *
         * WHY we use holder.itemView (not individual views):
         * itemView is the root view of the entire item layout. Setting the click listener
         * on it means tapping ANYWHERE on the item (photo or name) triggers navigation.
         *
         * We create an Intent and pass the person's TMDb ID as an "extra".
         * CastDetailActivity will read this ID to fetch the actor's full details.
         */
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                /*
                 * Intent is Android's mechanism for navigating between screens (Activities).
                 * putExtra("key", value) attaches data to the Intent — like putting a note
                 * in an envelope before mailing it. The receiving Activity reads it with
                 * getIntent().getIntExtra("key", defaultValue).
                 */
                Intent intent = new Intent(context, CastDetailActivity.class);
                intent.putExtra("person_id", cast.getId());
                context.startActivity(intent);
            }
        });
    }

    /**
     * Returns the total number of items in the data set.
     * RecyclerView calls this to know when to stop creating/binding views.
     */
    @Override
    public int getItemCount() {
        return castList.size();
    }

    /**
     * ViewHolder caches references to the views inside each item layout.
     *
     * Without ViewHolder, we'd call findViewById() every time a view is recycled —
     * that method traverses the entire view tree to find the matching ID, which is slow.
     * By storing references in the constructor (called once per ViewHolder creation),
     * we avoid this overhead during scrolling.
     *
     * static inner class: We make it static so it doesn't hold an implicit reference
     * to the outer CastAdapter class, which could cause memory leaks.
     */
    static class CastViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCastPhoto;
        TextView tvCastName;

        CastViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCastPhoto = itemView.findViewById(R.id.ivCastPhoto);
            tvCastName = itemView.findViewById(R.id.tvCastName);
        }
    }
}
