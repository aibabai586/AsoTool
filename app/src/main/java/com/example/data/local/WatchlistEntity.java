package com.example.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "watchlists")
public class WatchlistEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    @NonNull
    public String description = "";

    public long createdAt;

    public WatchlistEntity() {
    }

    @Ignore
    public WatchlistEntity(@NonNull String name, @NonNull String description) {
        this.name = name;
        this.description = description;
        this.createdAt = System.currentTimeMillis();
    }
}
