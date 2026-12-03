package com.example.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;

@Entity(
    tableName = "watchlist_entries",
    primaryKeys = {"listId", "appId"}
)
public class WatchlistEntryEntity {
    public long listId;

    @NonNull
    public String appId = "";

    @NonNull
    public String appTitle = "";

    @NonNull
    public String developer = "";

    @NonNull
    public String storeName = "";

    @NonNull
    public String iconUrl = "";

    public double rating;
    public long reviewCount;

    @NonNull
    public String storeUrl = "";

    public long addedAt;

    public WatchlistEntryEntity() {
    }
}
