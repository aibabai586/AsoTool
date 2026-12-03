package com.example.model;

public class PublicSourceInfo {
    public final String title;
    public final String endpoint;
    public final String description;
    public final String badgeText;

    public PublicSourceInfo(String title, String endpoint, String description, String badgeText) {
        this.title = title;
        this.endpoint = endpoint;
        this.description = description;
        this.badgeText = badgeText;
    }
}
