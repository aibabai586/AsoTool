package com.example.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.data.local.AlertHistoryEntity;
import com.example.data.local.AppSnapshotEntity;
import com.example.data.local.AsoDao;
import com.example.data.local.AsoDatabase;
import com.example.data.local.MonitoredKeywordEntity;
import com.example.data.local.WatchlistEntity;
import com.example.data.local.WatchlistEntryEntity;
import com.example.data.network.PublicAsoFetcher;
import com.example.model.AppAdsTxtReport;
import com.example.model.AppItem;
import com.example.model.KeywordAnalysisResult;
import com.example.model.LocalizationCheckItem;
import com.example.model.StatusCheckResult;
import com.example.model.StorePlatform;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AsoRepository {
    public interface Callback<T> {
        void onResult(T result);
    }

    private static class CachedTrendingPool {
        final PublicAsoFetcher.TrendingPoolResponse response;
        final long fetchedAtMillis;

        CachedTrendingPool(PublicAsoFetcher.TrendingPoolResponse response, long fetchedAtMillis) {
            this.response = response;
            this.fetchedAtMillis = fetchedAtMillis;
        }
    }

    private static final long TRENDING_CACHE_TTL_MS = 5 * 60 * 1000L;
    private final Map<String, CachedTrendingPool> trendingCache = new HashMap<>();
    private final AsoDao dao;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public AsoRepository(Context context) {
        this.dao = AsoDatabase.getInstance(context).asoDao();
        seedDatabaseIfEmpty();
    }

    private void seedDatabaseIfEmpty() {
        executor.execute(() -> {
            if (dao.getWatchlistCount() == 0) {
                long listId = dao.insertWatchlist(new WatchlistEntity(
                    "Featured Free Watchlist",
                    "Apps tracked for live title, update, and removal diffs"
                ));

                List<AppItem> featured = SeedCatalog.getFeaturedApps();
                for (int i = 0; i < Math.min(3, featured.size()); i++) {
                    AppItem app = featured.get(i);
                    dao.insertEntry(toEntry(listId, app));
                    dao.upsertSnapshot(toSnapshot(app, true));
                }

                MonitoredKeywordEntity kw1 = new MonitoredKeywordEntity();
                kw1.keyword = "cast to tv";
                kw1.country = "US";
                kw1.difficultyScore = 61;
                kw1.opportunityScore = 48;
                kw1.competitorsCount = 20;
                kw1.lastCheckedAt = System.currentTimeMillis();
                dao.insertMonitoredKeyword(kw1);

                MonitoredKeywordEntity kw2 = new MonitoredKeywordEntity();
                kw2.keyword = "storage manager";
                kw2.country = "US";
                kw2.difficultyScore = 54;
                kw2.opportunityScore = 56;
                kw2.competitorsCount = 20;
                kw2.lastCheckedAt = System.currentTimeMillis();
                dao.insertMonitoredKeyword(kw2);
            }
        });
    }

    public LiveData<List<WatchlistEntity>> observeWatchlists() {
        return dao.observeWatchlists();
    }

    public LiveData<List<WatchlistEntryEntity>> observeAllEntries() {
        return dao.observeAllEntries();
    }

    public LiveData<List<MonitoredKeywordEntity>> observeMonitoredKeywords() {
        return dao.observeMonitoredKeywords();
    }

    public LiveData<List<AlertHistoryEntity>> observeAlertHistory() {
        return dao.observeAlertHistory();
    }

    public LiveData<List<AppSnapshotEntity>> observeRemovedSnapshots() {
        return dao.observeRemovedSnapshots();
    }

    public void clearAlertHistory() {
        executor.execute(dao::clearAlertHistory);
    }

    public void createWatchlist(String name, String description, Callback<Long> callback) {
        executor.execute(() -> {
            long id = dao.insertWatchlist(new WatchlistEntity(name.trim(), description.trim()));
            if (callback != null) mainHandler.post(() -> callback.onResult(id));
        });
    }

    public void deleteWatchlist(long listId) {
        executor.execute(() -> {
            dao.deleteEntriesForList(listId);
            dao.deleteWatchlist(listId);
        });
    }

    public void addAppToWatchlist(long listId, AppItem app, Callback<Boolean> callback) {
        executor.execute(() -> {
            dao.insertEntry(toEntry(listId, app));
            dao.upsertSnapshot(toSnapshot(app, true));
            if (callback != null) mainHandler.post(() -> callback.onResult(true));
        });
    }

    public void addAppToDefaultWatchlist(AppItem app, Callback<String> callback) {
        executor.execute(() -> {
            List<WatchlistEntity> lists = dao.getWatchlistsSync();
            long targetId;
            String listName;
            if (lists.isEmpty()) {
                listName = "My ASO Watchlist";
                targetId = dao.insertWatchlist(new WatchlistEntity(listName, "Saved public store apps"));
            } else {
                targetId = lists.get(0).id;
                listName = lists.get(0).name;
            }
            dao.insertEntry(toEntry(targetId, app));
            dao.upsertSnapshot(toSnapshot(app, true));
            if (callback != null) mainHandler.post(() -> callback.onResult(listName));
        });
    }

    public void removeAppFromWatchlist(long listId, String appId) {
        executor.execute(() -> dao.deleteEntry(listId, appId));
    }

    public void saveMonitoredKeyword(KeywordAnalysisResult analysis) {
        if (analysis == null || analysis.keyword == null || analysis.keyword.trim().isEmpty()) return;
        executor.execute(() -> {
            MonitoredKeywordEntity entity = new MonitoredKeywordEntity();
            entity.keyword = analysis.keyword.trim().toLowerCase();
            entity.country = analysis.country;
            entity.difficultyScore = analysis.difficultyScore;
            entity.opportunityScore = analysis.opportunityScore;
            entity.competitorsCount = analysis.topCompetitors.size();
            entity.lastCheckedAt = System.currentTimeMillis();
            dao.insertMonitoredKeyword(entity);
        });
    }

    public void deleteMonitoredKeyword(String keyword) {
        executor.execute(() -> dao.deleteMonitoredKeyword(keyword));
    }

    public void searchPublicStores(String query, StorePlatform platform, String country, Callback<PublicAsoFetcher.SearchResponse> callback) {
        searchPublicStores(query, platform, country, false, false, "relevance", callback);
    }

    public void searchPublicStores(
        String query,
        StorePlatform platform,
        String country,
        boolean liveOnly,
        boolean freeOnly,
        String sortBy,
        Callback<PublicAsoFetcher.SearchResponse> callback
    ) {
        executor.execute(() -> {
            PublicAsoFetcher.SearchResponse res = PublicAsoFetcher.searchPublicStores(
                query, platform, country, liveOnly, freeOnly, sortBy);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchQuickSearchSuggestions(String query, StorePlatform platform, String country, Callback<List<String>> callback) {
        executor.execute(() -> {
            List<String> res = PublicAsoFetcher.fetchQuickSearchSuggestions(query, platform, country);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchTopCharts(String country, String chartType, Callback<PublicAsoFetcher.ChartResponse> callback) {
        executor.execute(() -> {
            PublicAsoFetcher.ChartResponse res = PublicAsoFetcher.fetchAppleTopCharts(country, chartType);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchNewLaunches(String country, String feedType, Callback<PublicAsoFetcher.ChartResponse> callback) {
        fetchNewLaunches(country, feedType, null, callback);
    }

    public void fetchNewLaunches(String country, String feedType, String genreId, Callback<PublicAsoFetcher.ChartResponse> callback) {
        executor.execute(() -> {
            PublicAsoFetcher.ChartResponse res = PublicAsoFetcher.fetchNewLaunches(country, feedType, genreId);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchCountryExclusiveReleases(String country, boolean gamesOnly, Callback<PublicAsoFetcher.ChartResponse> callback) {
        executor.execute(() -> {
            PublicAsoFetcher.ChartResponse res = PublicAsoFetcher.fetchCountryExclusiveReleases(country, gamesOnly);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchAsospyCollection(String slugParam, int offset, int pagesToFetch, Callback<PublicAsoFetcher.CollectionPageResponse> callback) {
        executor.execute(() -> {
            PublicAsoFetcher.CollectionPageResponse res = PublicAsoFetcher.fetchAsospyCollection(slugParam, offset, pagesToFetch);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchAsospyRemovalStats(Callback<PublicAsoFetcher.RemovalStatsSummary> callback) {
        executor.execute(() -> {
            PublicAsoFetcher.RemovalStatsSummary res = PublicAsoFetcher.fetchAsospyRemovalStats();
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchTrendingAppsPool(String country, boolean forceRefresh, Callback<PublicAsoFetcher.TrendingPoolResponse> callback) {
        fetchTrendingAppsPool(country, 30, forceRefresh, callback);
    }

    public void fetchTrendingAppsPool(String country, int growthPeriodDays, boolean forceRefresh, Callback<PublicAsoFetcher.TrendingPoolResponse> callback) {
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        String cacheKey = cc + "_" + growthPeriodDays;
        if (!forceRefresh) {
            synchronized (trendingCache) {
                CachedTrendingPool cached = trendingCache.get(cacheKey);
                if (cached != null && (System.currentTimeMillis() - cached.fetchedAtMillis) < TRENDING_CACHE_TTL_MS) {
                    mainHandler.post(() -> callback.onResult(cached.response));
                    return;
                }
            }
        }
        executor.execute(() -> {
            PublicAsoFetcher.TrendingPoolResponse res = PublicAsoFetcher.fetchTrendingAppsPool(cc, growthPeriodDays);
            if (res.isLive) {
                synchronized (trendingCache) {
                    trendingCache.put(cacheKey, new CachedTrendingPool(res, System.currentTimeMillis()));
                }
            }
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void checkAppStatus(String appId, Callback<StatusCheckResult> callback) {
        executor.execute(() -> {
            StatusCheckResult res = PublicAsoFetcher.checkAppLiveStatus(appId);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void fetchAppAdsTxt(String domainOrId, Callback<AppAdsTxtReport> callback) {
        executor.execute(() -> {
            AppAdsTxtReport res = PublicAsoFetcher.fetchAppAdsTxt(domainOrId);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    /**
     * Scans all apps in user's Watchlists against live Google Play & App Store public endpoints,
     * compares against saved Room snapshots, and records REAL Title Changes, Version Updates,
     * Price Changes, and Store Removals into AlertHistoryEntity.
     */
    public void scanTrackedAppsForRealChanges(Callback<String> callback) {
        executor.execute(() -> {
            List<WatchlistEntryEntity> entries = dao.getAllEntriesSync();
            Set<String> checkedIds = new LinkedHashSet<>();
            int scanned = 0;
            int alertsGenerated = 0;

            for (WatchlistEntryEntity entry : entries) {
                if (entry.appId.isEmpty() || checkedIds.contains(entry.appId)) continue;
                checkedIds.add(entry.appId);
                scanned++;

                StatusCheckResult live = PublicAsoFetcher.checkAppLiveStatus(entry.appId);
                AppSnapshotEntity prev = dao.getSnapshotSync(entry.appId);

                if (!live.isAvailable) {
                    if (prev == null || prev.isAvailable) {
                        AlertHistoryEntity alert = new AlertHistoryEntity();
                        alert.appId = entry.appId;
                        alert.appTitle = entry.appTitle;
                        alert.changeType = "APP_REMOVED";
                        alert.summary = "Not found (HTTP 404) on live store check";
                        alert.detectedAt = System.currentTimeMillis();
                        dao.insertAlert(alert);
                        alertsGenerated++;
                    }
                    AppSnapshotEntity updatedSnap = prev != null ? prev : new AppSnapshotEntity();
                    updatedSnap.appId = entry.appId;
                    if (updatedSnap.title.isEmpty()) updatedSnap.title = entry.appTitle;
                    if (updatedSnap.developer.isEmpty()) updatedSnap.developer = entry.developer;
                    if (updatedSnap.storeName.isEmpty()) updatedSnap.storeName = entry.storeName;
                    if (updatedSnap.rating <= 0 && entry.rating > 0) updatedSnap.rating = entry.rating;
                    if (updatedSnap.reviewCount <= 0 && entry.reviewCount > 0) updatedSnap.reviewCount = entry.reviewCount;
                    if (updatedSnap.removedAt <= 0 || (prev != null && prev.isAvailable)) {
                        updatedSnap.removedAt = System.currentTimeMillis();
                    }
                    updatedSnap.isAvailable = false;
                    updatedSnap.lastCheckedAt = System.currentTimeMillis();
                    dao.upsertSnapshot(updatedSnap);
                } else if (live.appItem != null) {
                    AppItem fresh = live.appItem;
                    if (prev != null) {
                        if (!prev.isAvailable) {
                            insertAlert(entry.appId, fresh.getTitle(), "REPUBLISHED", "App is back live on store");
                            alertsGenerated++;
                        }
                        if (!prev.title.isEmpty() && !fresh.getTitle().isEmpty() && !prev.title.equals(fresh.getTitle())) {
                            insertAlert(entry.appId, fresh.getTitle(), "TITLE_CHANGED",
                                "\"" + prev.title + "\" -> \"" + fresh.getTitle() + "\"");
                            alertsGenerated++;
                        }
                        if (!prev.developer.isEmpty() && !fresh.getDeveloper().isEmpty() && !prev.developer.equals(fresh.getDeveloper())) {
                            insertAlert(entry.appId, fresh.getTitle(), "APP_TRANSFER",
                                "Publisher: \"" + prev.developer + "\" -> \"" + fresh.getDeveloper() + "\"");
                            alertsGenerated++;
                        }
                        if (!prev.iconUrl.isEmpty() && !fresh.getIconUrl().isEmpty() && !prev.iconUrl.equals(fresh.getIconUrl())) {
                            insertAlert(entry.appId, fresh.getTitle(), "ICON_CHANGED",
                                "Store icon artwork URL changed");
                            alertsGenerated++;
                        }
                        if (!prev.category.isEmpty() && !fresh.getCategory().isEmpty() && !prev.category.equals(fresh.getCategory())) {
                            insertAlert(entry.appId, fresh.getTitle(), "CATEGORY_CHANGED",
                                prev.category + " -> " + fresh.getCategory());
                            alertsGenerated++;
                        }
                        if (!prev.contentRating.isEmpty() && !fresh.getContentRating().isEmpty() && !prev.contentRating.equals(fresh.getContentRating())) {
                            insertAlert(entry.appId, fresh.getTitle(), "CONTENT_RATING_CHANGED",
                                prev.contentRating + " -> " + fresh.getContentRating());
                            alertsGenerated++;
                        }
                        if (!prev.version.isEmpty() && !"Live".equals(fresh.getVersion()) && !prev.version.equals(fresh.getVersion())) {
                            insertAlert(entry.appId, fresh.getTitle(), "APP_UPDATED",
                                "Version " + prev.version + " -> " + fresh.getVersion());
                            alertsGenerated++;
                        } else if (!prev.updatedDate.isEmpty() && !fresh.getUpdatedDate().isEmpty() && !prev.updatedDate.equals(fresh.getUpdatedDate())) {
                            insertAlert(entry.appId, fresh.getTitle(), "APP_UPDATED",
                                "Updated date " + prev.updatedDate + " -> " + fresh.getUpdatedDate());
                            alertsGenerated++;
                        }
                        if (!prev.priceLabel.isEmpty() && !fresh.getPriceLabel().isEmpty() && !prev.priceLabel.equals(fresh.getPriceLabel())) {
                            insertAlert(entry.appId, fresh.getTitle(), "PRICE_CHANGED",
                                prev.priceLabel + " -> " + fresh.getPriceLabel());
                            alertsGenerated++;
                        }
                    }
                    dao.upsertSnapshot(toSnapshot(fresh, true));
                }
            }

            final String summary = "Scanned " + scanned + " tracked app(s): " + alertsGenerated + " real change(s) detected.";
            mainHandler.post(() -> callback.onResult(summary));
        });
    }

    private void insertAlert(String appId, String title, String type, String summary) {
        AlertHistoryEntity alert = new AlertHistoryEntity();
        alert.appId = appId;
        alert.appTitle = title;
        alert.changeType = type;
        alert.summary = summary;
        alert.detectedAt = System.currentTimeMillis();
        dao.insertAlert(alert);
    }

    public void fetchLiveAppDetails(AppItem current, Callback<AppItem> callback) {
        executor.execute(() -> {
            AppItem fresh = null;
            if (current.getStore() == StorePlatform.APP_STORE) {
                String idToQuery = (current.getTrackId() != null && !current.getTrackId().isEmpty())
                    ? current.getTrackId() : current.getId();
                fresh = PublicAsoFetcher.fetchItunesLookupById(idToQuery, "us");
            } else if (current.getStore() == StorePlatform.GOOGLE_PLAY) {
                fresh = PublicAsoFetcher.fetchGooglePlayAppDetails(current.getId(), "us");
            }
            AppItem finalResult = fresh != null ? mergeItems(current, fresh) : current;
            dao.upsertSnapshot(toSnapshot(finalResult, true));
            mainHandler.post(() -> callback.onResult(finalResult));
        });
    }

    public void analyzeKeyword(String keyword, String country, Callback<KeywordAnalysisResult> callback) {
        executor.execute(() -> {
            KeywordAnalysisResult res = PublicAsoFetcher.analyzeKeyword(keyword, country);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    public void checkLocalization(String appId, Callback<List<LocalizationCheckItem>> callback) {
        executor.execute(() -> {
            List<LocalizationCheckItem> res = PublicAsoFetcher.checkCrossCountryAvailability(appId);
            mainHandler.post(() -> callback.onResult(res));
        });
    }

    private WatchlistEntryEntity toEntry(long listId, AppItem app) {
        WatchlistEntryEntity e = new WatchlistEntryEntity();
        e.listId = listId;
        e.appId = app.getId() != null ? app.getId() : "";
        e.appTitle = app.getTitle() != null ? app.getTitle() : "";
        e.developer = app.getDeveloper() != null ? app.getDeveloper() : "";
        e.storeName = app.getStore().getLabel();
        e.iconUrl = app.getIconUrl();
        e.rating = app.getRating();
        e.reviewCount = app.getReviewCount();
        e.storeUrl = app.getStoreUrl();
        e.addedAt = System.currentTimeMillis();
        return e;
    }

    private AppSnapshotEntity toSnapshot(AppItem app, boolean available) {
        AppSnapshotEntity s = new AppSnapshotEntity();
        s.appId = app.getId() != null ? app.getId() : "";
        s.title = app.getTitle() != null ? app.getTitle() : "";
        s.developer = app.getDeveloper() != null ? app.getDeveloper() : "";
        s.storeName = app.getStore().getLabel();
        s.version = app.getVersion();
        s.updatedDate = app.getUpdatedDate();
        s.priceLabel = app.getPriceLabel();
        s.iconUrl = app.getIconUrl();
        s.category = app.getCategory();
        s.contentRating = app.getContentRating();
        s.releaseDate = app.getReleaseDate();
        s.rating = app.getRating();
        s.reviewCount = app.getReviewCount();
        s.isAvailable = available;
        s.lastCheckedAt = System.currentTimeMillis();
        s.removedAt = available ? 0L : System.currentTimeMillis();
        return s;
    }

    private AppItem mergeItems(AppItem base, AppItem fresh) {
        if (fresh.getTitle() == null || fresh.getTitle().isEmpty()) fresh.setTitle(base.getTitle());
        if (fresh.getDeveloper() == null || fresh.getDeveloper().isEmpty()) fresh.setDeveloper(base.getDeveloper());
        if (fresh.getIconUrl().isEmpty()) fresh.setIconUrl(base.getIconUrl());
        if (fresh.getRating() <= 0) fresh.setRating(base.getRating());
        if (fresh.getReviewCount() <= 0) fresh.setReviewCount(base.getReviewCount());
        if (fresh.getDescription().isEmpty()) fresh.setDescription(base.getDescription());
        if (fresh.getShortDescription().isEmpty()) fresh.setShortDescription(base.getShortDescription());
        if (fresh.getRankPosition() <= 0) fresh.setRankPosition(base.getRankPosition());
        if (fresh.getVersion().isEmpty() || "Live".equals(fresh.getVersion())) fresh.setVersion(base.getVersion());
        if (fresh.getSizeBytes() <= 0) fresh.setSizeBytes(base.getSizeBytes());
        if (fresh.getLanguagesCount() <= 0) fresh.setLanguagesCount(base.getLanguagesCount());
        if (fresh.getStoreUrl().isEmpty()) fresh.setStoreUrl(base.getStoreUrl());
        if (fresh.getDeveloperWebsite().isEmpty()) fresh.setDeveloperWebsite(base.getDeveloperWebsite());
        if (fresh.getReleaseNotes().isEmpty()) fresh.setReleaseNotes(base.getReleaseNotes());
        if (fresh.getContentRating().isEmpty()) fresh.setContentRating(base.getContentRating());
        if (fresh.getMinInstalls() <= 0) fresh.setMinInstalls(base.getMinInstalls());
        if (fresh.getDailyInstalls() <= 0) fresh.setDailyInstalls(base.getDailyInstalls());
        if (fresh.getLastMonthInstalls() <= 0) fresh.setLastMonthInstalls(base.getLastMonthInstalls());
        if (fresh.getLastMonthRevenue() < 0) fresh.setLastMonthRevenue(base.getLastMonthRevenue());
        if (!fresh.isRemovedFromStore()) fresh.setRemovedFromStore(base.isRemovedFromStore());
        if (fresh.getRemovedAtMillis() <= 0) fresh.setRemovedAtMillis(base.getRemovedAtMillis());
        if (fresh.getExtraStatsSummary().isEmpty()) fresh.setExtraStatsSummary(base.getExtraStatsSummary());
        if (!fresh.hasAsospyGrowthPct() && base.hasAsospyGrowthPct()) {
            fresh.setAsospyGrowthPct(base.getAsospyGrowthPct());
        }
        if (fresh.getAsospyMatchedPattern().isEmpty()) {
            fresh.setAsospyMatchedPattern(base.getAsospyMatchedPattern());
        }
        return fresh;
    }
}
