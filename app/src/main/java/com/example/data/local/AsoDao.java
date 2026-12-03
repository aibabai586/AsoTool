package com.example.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AsoDao {
    @Query("SELECT * FROM watchlists ORDER BY createdAt DESC")
    LiveData<List<WatchlistEntity>> observeWatchlists();

    @Query("SELECT * FROM watchlists ORDER BY createdAt DESC")
    List<WatchlistEntity> getWatchlistsSync();

    @Query("SELECT COUNT(*) FROM watchlists")
    int getWatchlistCount();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertWatchlist(WatchlistEntity watchlist);

    @Query("DELETE FROM watchlists WHERE id = :listId")
    void deleteWatchlist(long listId);

    @Query("SELECT * FROM watchlist_entries ORDER BY addedAt DESC")
    LiveData<List<WatchlistEntryEntity>> observeAllEntries();

    @Query("SELECT * FROM watchlist_entries ORDER BY addedAt DESC")
    List<WatchlistEntryEntity> getAllEntriesSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertEntry(WatchlistEntryEntity entry);

    @Query("DELETE FROM watchlist_entries WHERE listId = :listId AND appId = :appId")
    void deleteEntry(long listId, String appId);

    @Query("DELETE FROM watchlist_entries WHERE listId = :listId")
    void deleteEntriesForList(long listId);

    @Query("SELECT * FROM monitored_keywords ORDER BY lastCheckedAt DESC")
    LiveData<List<MonitoredKeywordEntity>> observeMonitoredKeywords();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMonitoredKeyword(MonitoredKeywordEntity entity);

    @Query("DELETE FROM monitored_keywords WHERE keyword = :keyword")
    void deleteMonitoredKeyword(String keyword);

    @Query("SELECT * FROM app_snapshots WHERE appId = :appId LIMIT 1")
    AppSnapshotEntity getSnapshotSync(String appId);

    @Query("SELECT * FROM app_snapshots ORDER BY lastCheckedAt DESC")
    List<AppSnapshotEntity> getAllSnapshotsSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertSnapshot(AppSnapshotEntity snapshot);

    @Query("SELECT * FROM app_snapshots WHERE isAvailable = 0 ORDER BY removedAt DESC")
    LiveData<List<AppSnapshotEntity>> observeRemovedSnapshots();

    @Query("SELECT * FROM alert_history ORDER BY detectedAt DESC LIMIT 100")
    LiveData<List<AlertHistoryEntity>> observeAlertHistory();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAlert(AlertHistoryEntity alert);

    @Query("DELETE FROM alert_history")
    void clearAlertHistory();
}
