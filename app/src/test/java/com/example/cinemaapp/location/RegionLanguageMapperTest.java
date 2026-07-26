package com.example.cinemaapp.location;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RegionLanguageMapperTest {

    @Test
    public void buildLanguageTag_withCountryAndLanguage_combinesBoth() {
        assertEquals("sw-TZ", RegionLanguageMapper.buildLanguageTag("sw", "TZ"));
    }

    @Test
    public void buildLanguageTag_normalizesCase() {
        assertEquals("en-US", RegionLanguageMapper.buildLanguageTag("EN", "us"));
    }

    @Test
    public void buildLanguageTag_missingCountry_fallsBackToDefault() {
        assertEquals(RegionLanguageMapper.DEFAULT_LANGUAGE_TAG,
                RegionLanguageMapper.buildLanguageTag("fr", null));
        assertEquals(RegionLanguageMapper.DEFAULT_LANGUAGE_TAG,
                RegionLanguageMapper.buildLanguageTag("fr", "  "));
    }

    @Test
    public void buildLanguageTag_missingDeviceLanguage_defaultsToEnglish() {
        assertEquals("en-TZ", RegionLanguageMapper.buildLanguageTag(null, "TZ"));
        assertEquals("en-TZ", RegionLanguageMapper.buildLanguageTag("", "TZ"));
    }
}
