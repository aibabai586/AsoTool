package com.example.model;

public class PopularListCategory {
    public enum Mode {
        ASOSPY_COLLECTION,
        LIVE_NEW_APPS,
        LIVE_NEW_GAMES,
        LIVE_COUNTRY_APPS_VS_US,
        LIVE_COUNTRY_GAMES_VS_US,
        WATCHLIST_DIFF_ALERT,
        NEEDS_PAID_CRAWLER
    }

    public final String title;
    public final String subtitle;
    public final String countryCode;
    public final String feedType;
    public final String collectionSlug;
    public final Mode mode;
    public final boolean isRealFree;

    public PopularListCategory(
        String title,
        String subtitle,
        String countryCode,
        String feedType,
        Mode mode,
        boolean isRealFree
    ) {
        this(title, subtitle, countryCode, feedType, "", mode, isRealFree);
    }

    public PopularListCategory(
        String title,
        String subtitle,
        String countryCode,
        String feedType,
        String collectionSlug,
        Mode mode,
        boolean isRealFree
    ) {
        this.title = title;
        this.subtitle = subtitle;
        this.countryCode = countryCode;
        this.feedType = feedType;
        this.collectionSlug = collectionSlug != null ? collectionSlug : "";
        this.mode = mode;
        this.isRealFree = isRealFree;
    }
}
