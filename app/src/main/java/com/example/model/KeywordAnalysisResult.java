package com.example.model;

import java.util.ArrayList;
import java.util.List;

public class KeywordAnalysisResult {
    public String keyword;
    public String country;
    public int difficultyScore;
    public int opportunityScore;
    public double avgCompetitorRating;
    public long avgCompetitorReviews;
    public int exactTitleMatches;
    public List<String> suggestions = new ArrayList<>();
    public List<AppItem> topCompetitors = new ArrayList<>();
    public String statusMessage;
    public boolean isLive;
}
