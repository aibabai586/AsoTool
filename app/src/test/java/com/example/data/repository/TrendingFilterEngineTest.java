package com.example.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.model.AppItem;
import com.example.model.GrowthPeriod;
import com.example.model.GrowthSignal;
import com.example.model.LaunchDateRange;
import com.example.model.StorePlatform;
import com.example.model.TrendingAppItem;
import com.example.model.TrendingFilterCriteria;

import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class TrendingFilterEngineTest {

    private static final long NOW_MS = 1_796_200_000_000L; // Fixed deterministic timestamp
    private static final long DAY_MS = 86_400_000L;

    private List<AppItem> testPool;
    private Map<String, Integer> sourceCounts;

    @Before
    public void setUp() {
        testPool = new ArrayList<>();
        sourceCounts = new HashMap<>();

        // 1. Fresh Launch + Early Winner + Big Launch (App Store, Games, Free)
        AppItem freshWinner = makeApp(
            "1001", "Pixel Rush Royale", "Nova Arcade", StorePlatform.APP_STORE,
            "Games", 4.8, 1_400L, 450L, true, "$0.00", 4, daysAgoIso(6), daysAgoIso(2), "New App RSS"
        );
        sourceCounts.put(freshWinner.getId(), 2);
        testPool.add(freshWinner);

        // 2. Breakout + Accelerating (Play Store, Productivity, Paid)
        AppItem breakoutPro = makeApp(
            "com.focus.grid", "FocusGrid Pro", "GridLabs", StorePlatform.GOOGLE_PLAY,
            "Productivity", 4.6, 4_200L, 1_300L, false, "$4.99", 10, daysAgoIso(40), daysAgoIso(3), "Google Play Live"
        );
        sourceCounts.put(breakoutPro.getId(), 2);
        testPool.add(breakoutPro);

        // 3. Comeback (App Store, Utilities, Free, launched 400d ago, updated 5d ago)
        AppItem comebackUtil = makeApp(
            "1002", "DiskSweep Classic", "CleanTech", StorePlatform.APP_STORE,
            "Utilities", 4.1, 8_500L, 320L, true, "Free", 19, daysAgoIso(400), daysAgoIso(5), "iTunes Live API"
        );
        sourceCounts.put(comebackUtil.getId(), 1);
        testPool.add(comebackUtil);

        // 4. Sustained Growth (Play Store, Finance, Free, launched 600d ago, top ranked)
        AppItem sustainedFin = makeApp(
            "com.ledger.vault", "LedgerVault", "VaultCo", StorePlatform.GOOGLE_PLAY,
            "Finance", 4.7, 92_000L, 4_000L, true, "Free", 12, daysAgoIso(600), daysAgoIso(18), "Google Play Live"
        );
        sourceCounts.put(sustainedFin.getId(), 1);
        testPool.add(sustainedFin);

        // 5. Declining (App Store, Utilities, Free, low rating + stale update)
        AppItem decliningApp = makeApp(
            "1003", "Old Battery Saver", "Legacy Soft", StorePlatform.APP_STORE,
            "Utilities", 3.1, 90L, 0L, true, "Free", 48, daysAgoIso(500), daysAgoIso(260), "iTunes Live API"
        );
        sourceCounts.put(decliningApp.getId(), 1);
        testPool.add(decliningApp);
    }

    @Test
    public void testStoreFilter_AppStorePlayStoreAndBoth() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();

        criteria.storeFilter = StorePlatform.ALL;
        TrendingFilterEngine.TrendingFilterResult both = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(5, both.items.size());

        criteria.storeFilter = StorePlatform.APP_STORE;
        TrendingFilterEngine.TrendingFilterResult ios = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(3, ios.items.size());
        for (TrendingAppItem item : ios.items) {
            assertEquals(StorePlatform.APP_STORE, item.app.getStore());
        }

        criteria.storeFilter = StorePlatform.GOOGLE_PLAY;
        TrendingFilterEngine.TrendingFilterResult play = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(2, play.items.size());
        for (TrendingAppItem item : play.items) {
            assertEquals(StorePlatform.GOOGLE_PLAY, item.app.getStore());
        }
    }

    @Test
    public void testAllTenGrowthSignalsAndDynamicCounts() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();
        TrendingFilterEngine.TrendingFilterResult base = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);

        // Verify dynamic counts match real properties (non-hardcoded)
        assertTrue(base.signalCounts.get(GrowthSignal.FRESH_LAUNCH) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.NEW_THIS_MONTH) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.EARLY_WINNER) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.BIG_LAUNCH) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.FAST_MOVER) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.ACCELERATING) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.BREAKOUT) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.SUSTAINED_GROWTH) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.COMEBACK) >= 1);
        assertTrue(base.signalCounts.get(GrowthSignal.DECLINING) >= 1);

        // Filter specifically for Declining
        criteria.selectedSignals.add(GrowthSignal.DECLINING);
        TrendingFilterEngine.TrendingFilterResult declining = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, declining.items.size());
        assertEquals("Old Battery Saver", declining.items.get(0).app.getTitle());

        // Filter specifically for Fresh Launch
        criteria.selectedSignals.clear();
        criteria.selectedSignals.add(GrowthSignal.FRESH_LAUNCH);
        TrendingFilterEngine.TrendingFilterResult fresh = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, fresh.items.size());
        assertEquals("Pixel Rush Royale", fresh.items.get(0).app.getTitle());
    }

    @Test
    public void testDynamicCategoryExtractionAndFiltering() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();

        TrendingFilterEngine.TrendingFilterResult all = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertTrue(all.availableCategories.contains("All Categories"));
        assertTrue(all.availableCategories.contains("Games"));
        assertTrue(all.availableCategories.contains("Productivity"));
        assertTrue(all.availableCategories.contains("Utilities"));

        criteria.categoryFilter = "Utilities";
        TrendingFilterEngine.TrendingFilterResult utilities = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(2, utilities.items.size());
        for (TrendingAppItem item : utilities.items) {
            assertEquals("Utilities", item.app.getCategory());
        }
    }

    @Test
    public void testGrowthPeriodChangesCalculatedScores() {
        List<TrendingAppItem> day1 = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_1, NOW_MS);
        List<TrendingAppItem> day90 = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_90, NOW_MS);

        double freshScore1d = day1.get(0).growthScore;
        double freshScore90d = day90.get(0).growthScore;
        assertFalse("Growth scores should respond dynamically to growth period", Double.compare(freshScore1d, freshScore90d) == 0);
    }

    @Test
    public void testLaunchDateFilter() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();

        criteria.launchDateRange = LaunchDateRange.LAST_7_DAYS;
        assertEquals(1, TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS).items.size());

        criteria.launchDateRange = LaunchDateRange.LAST_90_DAYS;
        assertEquals(2, TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS).items.size());

        criteria.launchDateRange = LaunchDateRange.ANY;
        assertEquals(5, TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS).items.size());
    }

    @Test
    public void testSortByGrowthAscendingAndDescendingWithDynamicRanks() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();
        criteria.sortBy = TrendingFilterCriteria.SortBy.GROWTH;

        // Descending (highest growth first)
        criteria.ascending = false;
        TrendingFilterEngine.TrendingFilterResult desc = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        for (int i = 0; i < desc.items.size(); i++) {
            assertEquals(i + 1, desc.items.get(i).dynamicRank);
            if (i > 0) {
                assertTrue(desc.items.get(i - 1).growthScore >= desc.items.get(i).growthScore);
            }
        }

        // Ascending (lowest growth first)
        criteria.ascending = true;
        TrendingFilterEngine.TrendingFilterResult asc = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        for (int i = 0; i < asc.items.size(); i++) {
            assertEquals(i + 1, asc.items.get(i).dynamicRank);
            if (i > 0) {
                assertTrue(asc.items.get(i - 1).growthScore <= asc.items.get(i).growthScore);
            }
        }
        assertEquals("Old Battery Saver", asc.items.get(0).app.getTitle());
    }

    @Test
    public void testAdvancedFiltersAndReset() {
        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(testPool, sourceCounts, GrowthPeriod.DAY_7, NOW_MS);
        TrendingFilterCriteria criteria = new TrendingFilterCriteria();

        criteria.priceFilter = TrendingFilterCriteria.PriceFilter.PAID;
        criteria.minRating = 4.5;
        criteria.minReviews = 1_000L;
        criteria.searchQuery = "Grid";
        assertEquals(4, criteria.getActiveAdvancedFilterCount());

        TrendingFilterEngine.TrendingFilterResult filtered = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, filtered.items.size());
        assertEquals("FocusGrid Pro", filtered.items.get(0).app.getTitle());

        criteria.resetAll();
        assertEquals(0, criteria.getActiveAdvancedFilterCount());
        assertEquals(5, TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS).items.size());
    }

    @Test
    public void testAsospyGrowthAndInstallFiltersAndSorting() {
        List<AppItem> mixed = new ArrayList<>();
        AppItem a1 = makeApp("com.tv.cast", "TV Cast Pro", "CastCo", StorePlatform.GOOGLE_PLAY,
            "Tools", 4.5, 5_000L, 400L, true, "Free", 1, daysAgoIso(10), daysAgoIso(1), "ASOSpy Radar");
        a1.setMinInstalls(500_000L);
        a1.setDailyInstalls(42_000L);
        a1.setAsospyGrowthPct(1450.5);
        a1.setAsospyMatchedPattern("early-winner,fresh-launch");
        mixed.add(a1);

        AppItem a2 = makeApp("com.arcade.bus", "Bus Jam 3D", "PlayStudio", StorePlatform.GOOGLE_PLAY,
            "Puzzle", 4.2, 1_200L, 200L, true, "Free", 2, daysAgoIso(25), daysAgoIso(3), "ASOSpy Radar");
        a2.setMinInstalls(1_500_000L);
        a2.setDailyInstalls(12_000L);
        a2.setAsospyGrowthPct(320.0);
        a2.setAsospyMatchedPattern("big-launch");
        mixed.add(a2);

        List<TrendingAppItem> enriched = TrendingFilterEngine.enrichPool(mixed, sourceCounts, GrowthPeriod.DAY_30, NOW_MS);
        assertEquals(1450.5, enriched.get(0).growthScore, 0.01);
        assertEquals(GrowthSignal.EARLY_WINNER, enriched.get(0).primarySignal);
        assertTrue(enriched.get(0).matchedSignals.contains(GrowthSignal.FRESH_LAUNCH));

        TrendingFilterCriteria criteria = new TrendingFilterCriteria();
        criteria.appTypeFilter = TrendingFilterCriteria.AppTypeFilter.GAMES_ONLY;
        TrendingFilterEngine.TrendingFilterResult gamesOnly = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, gamesOnly.items.size());
        assertEquals("Bus Jam 3D", gamesOnly.items.get(0).app.getTitle());

        criteria.resetAll();
        criteria.minInstalls = 1_000_000L;
        TrendingFilterEngine.TrendingFilterResult millionInstalls = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, millionInstalls.items.size());
        assertEquals("Bus Jam 3D", millionInstalls.items.get(0).app.getTitle());

        criteria.resetAll();
        criteria.minDailyInstalls = 25_000L;
        TrendingFilterEngine.TrendingFilterResult highDaily = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals(1, highDaily.items.size());
        assertEquals("TV Cast Pro", highDaily.items.get(0).app.getTitle());

        criteria.resetAll();
        criteria.sortBy = TrendingFilterCriteria.SortBy.INSTALLS;
        criteria.ascending = false;
        TrendingFilterEngine.TrendingFilterResult byInstalls = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals("Bus Jam 3D", byInstalls.items.get(0).app.getTitle());

        criteria.sortBy = TrendingFilterCriteria.SortBy.DAILY_INSTALLS;
        TrendingFilterEngine.TrendingFilterResult byDaily = TrendingFilterEngine.applyFilters(enriched, criteria, NOW_MS);
        assertEquals("TV Cast Pro", byDaily.items.get(0).app.getTitle());
    }

    private AppItem makeApp(
        String id,
        String title,
        String developer,
        StorePlatform store,
        String category,
        double rating,
        long reviews,
        long currentVerReviews,
        boolean free,
        String priceLabel,
        int rank,
        String releaseIso,
        String updatedIso,
        String sourceTag
    ) {
        AppItem item = new AppItem();
        item.setId(id);
        item.setTitle(title);
        item.setDeveloper(developer);
        item.setStore(store);
        item.setCategory(category);
        item.setRating(rating);
        item.setReviewCount(reviews);
        item.setCurrentVersionReviewCount(currentVerReviews);
        item.setFree(free);
        item.setPriceLabel(priceLabel);
        item.setRankPosition(rank);
        item.setReleaseDate(releaseIso);
        item.setUpdatedDate(updatedIso);
        item.setSourceTag(sourceTag);
        return item;
    }

    private String daysAgoIso(int days) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date(NOW_MS - days * DAY_MS));
    }
}
