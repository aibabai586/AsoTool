package com.example.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "app_snapshots")
public class AppSnapshotEntity {
    @PrimaryKey
    @NonNull
    public String appId = "";

    @NonNull
    public String title = "";

    @NonNull
    public String developer = "";

    @NonNull
    public String storeName = "";

    @NonNull
    public String version = "";

    @NonNull
    public String updatedDate = "";

    @NonNull
    public String priceLabel = "Free";

    @NonNull
    public String iconUrl = "";

    @NonNull
    public String category = "";

    @NonNull
    public String contentRating = "";

    @NonNull
    public String releaseDate = "";

    public double rating;
    public long reviewCount;
    public boolean isAvailable = true;
    public long lastCheckedAt;
    public long removedAt;

    public AppSnapshotEntity() {
    }
}
