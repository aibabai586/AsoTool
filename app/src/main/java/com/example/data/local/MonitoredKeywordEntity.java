package com.example.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "monitored_keywords")
public class MonitoredKeywordEntity {
    @PrimaryKey
    @NonNull
    public String keyword = "";

    @NonNull
    public String country = "US";

    public int difficultyScore;
    public int opportunityScore;
    public int competitorsCount;
    public long lastCheckedAt;

    public MonitoredKeywordEntity() {
    }
}
