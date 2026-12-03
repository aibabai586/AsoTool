package com.example.model;

public enum GrowthPeriod {
    DAY_1("24h", "Last 24 Hours", 1),
    DAY_7("7d", "Last 7 Days", 7),
    DAY_14("14d", "Last 14 Days", 14),
    DAY_30("30d", "Last 30 Days", 30),
    DAY_60("60d", "Last 60 Days", 60),
    DAY_90("90d", "Last 90 Days", 90);

    private final String shortLabel;
    private final String label;
    private final int days;

    GrowthPeriod(String shortLabel, String label, int days) {
        this.shortLabel = shortLabel;
        this.label = label;
        this.days = days;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public String getLabel() {
        return label;
    }

    public int getDays() {
        return days;
    }
}
