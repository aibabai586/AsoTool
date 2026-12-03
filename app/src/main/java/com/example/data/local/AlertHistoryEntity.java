package com.example.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "alert_history")
public class AlertHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String appId = "";

    @NonNull
    public String appTitle = "";

    @NonNull
    public String changeType = ""; // TITLE_CHANGED, APP_UPDATED, PRICE_CHANGED, APP_REMOVED

    @NonNull
    public String summary = "";

    public long detectedAt;

    public AlertHistoryEntity() {
    }
}
