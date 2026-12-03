package com.example.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    entities = {
        WatchlistEntity.class,
        WatchlistEntryEntity.class,
        MonitoredKeywordEntity.class,
        AppSnapshotEntity.class,
        AlertHistoryEntity.class
    },
    version = 4,
    exportSchema = false
)
public abstract class AsoDatabase extends RoomDatabase {
    private static volatile AsoDatabase INSTANCE;

    public abstract AsoDao asoDao();

    public static AsoDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AsoDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AsoDatabase.class,
                        "asospy_free_db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }
}
