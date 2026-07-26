package com.example.cinemaapp.location;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;

/**
 * Detects the user's country via the device's last known location + reverse geocoding,
 * then stores a region code and TMDb language tag in SharedPreferences so home-screen
 * API requests can be personalised (SRS "Sensors" requirement — GPS-based region/language).
 *
 * This intentionally uses the plain LocationManager (no Play Services dependency) and
 * only reads the last known fix rather than starting a live location stream, since a
 * rough one-time region guess is all the personalisation needs.
 */
public class LocationRegionHelper {

    public static final String PREFS_NAME = "cinema_prefs";
    public static final String KEY_REGION = "region";
    public static final String KEY_LANGUAGE = "language";
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    public interface RegionListener {
        void onRegionDetected(String region, String language);
    }

    private LocationRegionHelper() {
    }

    public static int getPermissionRequestCode() {
        return LOCATION_PERMISSION_REQUEST_CODE;
    }

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void requestLocationPermission(Activity activity) {
        ActivityCompat.requestPermissions(activity,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST_CODE);
    }

    /** Previously detected region (ISO country code), or null if never detected. */
    public static String getSavedRegion(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_REGION, null);
    }

    /** Previously detected TMDb language tag, defaulting to en-US. */
    public static String getSavedLanguage(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, RegionLanguageMapper.DEFAULT_LANGUAGE_TAG);
    }

    /**
     * Reads the last known location (if permission is already granted) and reverse-geocodes
     * it into a country code, saving the result to SharedPreferences. Safe no-op — calls back
     * with (null, null) — when permission is missing, no provider has a fix yet, or the
     * device's geocoder is unavailable.
     */
    @SuppressWarnings("MissingPermission")
    public static void detectRegion(Context context, RegionListener listener) {
        if (!hasLocationPermission(context)) {
            listener.onRegionDetected(null, null);
            return;
        }

        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        Location bestLocation = null;
        if (locationManager != null) {
            for (String provider : locationManager.getProviders(true)) {
                Location candidate = locationManager.getLastKnownLocation(provider);
                if (candidate != null && (bestLocation == null || candidate.getTime() > bestLocation.getTime())) {
                    bestLocation = candidate;
                }
            }
        }

        if (bestLocation == null) {
            listener.onRegionDetected(null, null);
            return;
        }

        String countryCode = null;
        try {
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(
                    bestLocation.getLatitude(), bestLocation.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                countryCode = addresses.get(0).getCountryCode();
            }
        } catch (Exception e) {
            // Geocoder network/service can be unavailable on some devices — treat as unknown region
            countryCode = null;
        }

        String language = RegionLanguageMapper.buildLanguageTag(Locale.getDefault().getLanguage(), countryCode);

        if (countryCode != null) {
            SharedPreferences.Editor editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
            editor.putString(KEY_REGION, countryCode);
            editor.putString(KEY_LANGUAGE, language);
            editor.apply();
        }

        listener.onRegionDetected(countryCode, language);
    }
}