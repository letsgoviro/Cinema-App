package com.example.cinemaapp.location;

/**
 * Pure logic for turning a detected country code into a TMDb-style language tag.
 * Kept free of Android imports so it can run in plain JVM unit tests.
 */
public final class RegionLanguageMapper {

    public static final String DEFAULT_LANGUAGE_TAG = "en-US";

    private RegionLanguageMapper() {
    }

    /**
     * Builds a TMDb "language" query value (e.g. "en-TZ") from the device's language
     * and a detected ISO 3166-1 alpha-2 country code (e.g. "TZ").
     * Falls back to {@link #DEFAULT_LANGUAGE_TAG} when no country code is available.
     */
    public static String buildLanguageTag(String deviceLanguage, String countryCode) {
        if (countryCode == null || countryCode.trim().isEmpty()) {
            return DEFAULT_LANGUAGE_TAG;
        }
        String lang = (deviceLanguage == null || deviceLanguage.trim().isEmpty())
                ? "en" : deviceLanguage.trim().toLowerCase();
        return lang + "-" + countryCode.trim().toUpperCase();
    }
}