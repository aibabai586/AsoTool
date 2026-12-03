package com.example.model;

public enum StorePlatform {
    ALL("All Stores", "ALL"),
    APP_STORE("App Store", "iOS"),
    GOOGLE_PLAY("Google Play", "Android"),
    ASOSPY_INDEX("ASOSpy Index", "ASOSpy");

    private final String label;
    private final String shortLabel;

    StorePlatform(String label, String shortLabel) {
        this.label = label;
        this.shortLabel = shortLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public static StorePlatform fromString(String value) {
        if (value == null) return GOOGLE_PLAY;
        for (StorePlatform platform : values()) {
            if (platform.name().equalsIgnoreCase(value) || platform.label.equalsIgnoreCase(value)) {
                return platform;
            }
        }
        return GOOGLE_PLAY;
    }
}
