package com.example.model;

public enum LaunchDateRange {
    ANY("Any Launch Date", -1),
    LAST_7_DAYS("Last 7 Days", 7),
    LAST_30_DAYS("Last 1 Month", 30),
    LAST_90_DAYS("Last 3 Months", 90),
    LAST_6_MONTHS("Last 6 Months", 180),
    LAST_1_YEAR("Last 1 Year", 365),
    LAST_2_YEARS("Last 2 Years", 730),
    LAST_3_YEARS("Last 3 Years", 1095);

    private final String label;
    private final int maxAgeDays;

    LaunchDateRange(String label, int maxAgeDays) {
        this.label = label;
        this.maxAgeDays = maxAgeDays;
    }

    public String getLabel() {
        return label;
    }

    public int getMaxAgeDays() {
        return maxAgeDays;
    }
}
