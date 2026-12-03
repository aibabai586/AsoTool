package com.example.model;

import java.util.ArrayList;
import java.util.List;

public class AsoAuditReport {
    public int titleLength;
    public int titleMax = 30;
    public int shortDescLength;
    public int shortDescMax = 80;
    public int fullDescLength;
    public int fullDescMax = 4000;
    public int overallScore;
    public List<KeywordDensityEntry> topKeywords = new ArrayList<>();
    public List<String> recommendations = new ArrayList<>();

    public static class KeywordDensityEntry {
        public final String word;
        public final int count;
        public final double densityPercent;

        public KeywordDensityEntry(String word, int count, double densityPercent) {
            this.word = word;
            this.count = count;
            this.densityPercent = densityPercent;
        }
    }
}
