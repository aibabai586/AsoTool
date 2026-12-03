package com.example.model;

public enum GrowthSignal {
    EARLY_WINNER("Early Winner", "Recent release surging quickly in charts"),
    FAST_MOVER("Fast Mover", "High short-term momentum & review velocity"),
    FRESH_LAUNCH("Fresh Launch", "Launched within the last 14 days"),
    NEW_THIS_MONTH("New This Month", "Launched within the last 30 days"),
    BIG_LAUNCH("Big Launch", "New release with strong early traction"),
    SUSTAINED_GROWTH("Sustained Growth", "Established app maintaining top momentum"),
    ACCELERATING("Accelerating", "Current version velocity exceeds baseline"),
    BREAKOUT("Breakout", "Mid-stage app breaking into top charts"),
    COMEBACK("Comeback", "Mature app rebounding after a fresh update"),
    DECLINING("Declining", "Cooling momentum or stale update cycle");

    private final String label;
    private final String description;

    GrowthSignal(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }
}
