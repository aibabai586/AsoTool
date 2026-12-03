package com.example.model;

import java.util.LinkedHashSet;
import java.util.Set;

public class TrendingFilterCriteria {
    public enum SortBy {
        GROWTH("Growth %"),
        DAILY_INSTALLS("Daily Installs"),
        INSTALLS("Total Installs"),
        RANK("Chart Rank"),
        RATING("Rating"),
        REVIEWS("Reviews"),
        LAUNCH_DATE("Launch Date"),
        UPDATED_DATE("Last Updated");

        private final String label;

        SortBy(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum PriceFilter {
        ALL("All Prices"),
        FREE("Free Only"),
        PAID("Paid Only");

        private final String label;

        PriceFilter(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum AppTypeFilter {
        ALL("All Types"),
        APPS_ONLY("Apps Only"),
        GAMES_ONLY("Games Only");

        private final String label;

        AppTypeFilter(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public StorePlatform storeFilter = StorePlatform.ALL;
    public final Set<GrowthSignal> selectedSignals = new LinkedHashSet<>();
    public String categoryFilter = "All Categories";
    public GrowthPeriod growthPeriod = GrowthPeriod.DAY_30;
    public LaunchDateRange launchDateRange = LaunchDateRange.ANY;
    public SortBy sortBy = SortBy.GROWTH;
    public boolean ascending = false;

    // Advanced Filters (expandable "Add Filter" panel)
    public AppTypeFilter appTypeFilter = AppTypeFilter.ALL;
    public PriceFilter priceFilter = PriceFilter.ALL;
    public double minRating = 0.0;
    public long minReviews = 0L;
    public long minInstalls = 0L;
    public long minDailyInstalls = 0L;
    public String searchQuery = "";

    public int getActiveAdvancedFilterCount() {
        int count = 0;
        if (appTypeFilter != AppTypeFilter.ALL) count++;
        if (priceFilter != PriceFilter.ALL) count++;
        if (minRating > 0.0) count++;
        if (minReviews > 0L) count++;
        if (minInstalls > 0L) count++;
        if (minDailyInstalls > 0L) count++;
        if (searchQuery != null && !searchQuery.trim().isEmpty()) count++;
        return count;
    }

    public void resetAll() {
        storeFilter = StorePlatform.ALL;
        selectedSignals.clear();
        categoryFilter = "All Categories";
        growthPeriod = GrowthPeriod.DAY_30;
        launchDateRange = LaunchDateRange.ANY;
        sortBy = SortBy.GROWTH;
        ascending = false;
        appTypeFilter = AppTypeFilter.ALL;
        priceFilter = PriceFilter.ALL;
        minRating = 0.0;
        minReviews = 0L;
        minInstalls = 0L;
        minDailyInstalls = 0L;
        searchQuery = "";
    }
}
