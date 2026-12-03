package com.example.data.repository;

import com.example.data.network.PublicAsoFetcher;
import com.example.model.AppItem;
import com.example.model.GrowthPeriod;
import com.example.model.GrowthSignal;
import com.example.model.LaunchDateRange;
import com.example.model.StorePlatform;
import com.example.model.TrendingAppItem;
import com.example.model.TrendingFilterCriteria;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

public final class TrendingFilterEngine {

    private static final long MILLIS_PER_DAY = 86_400_000L;

    public static class TrendingFilterResult {
        public final List<TrendingAppItem> items = new ArrayList<>();
        public final Map<GrowthSignal, Integer> signalCounts = new EnumMap<>(GrowthSignal.class);
        public final List<String> availableCategories = new ArrayList<>();
        public int totalStoreMatchedCount = 0;
    }

    private TrendingFilterEngine() {}

    public static List<TrendingAppItem> enrichPool(
        List<AppItem> rawApps,
        Map<String, Integer> sourceAppearanceCounts,
        GrowthPeriod period,
        long nowMillis
    ) {
        List<TrendingAppItem> out = new ArrayList<>();
        if (rawApps == null) return out;

        GrowthPeriod activePeriod = period != null ? period : GrowthPeriod.DAY_7;
        for (AppItem app : rawApps) {
            if (app == null) continue;
            int appearances = 1;
            if (sourceAppearanceCounts != null && app.getId() != null) {
                Integer c = sourceAppearanceCounts.get(app.getId());
                if (c != null && c > 0) appearances = c;
            }
            out.add(computeTrendingItem(app, appearances, activePeriod, nowMillis));
        }
        return out;
    }

    public static TrendingAppItem computeTrendingItem(
        AppItem app,
        int chartAppearances,
        GrowthPeriod period,
        long nowMillis
    ) {
        TrendingAppItem item = new TrendingAppItem(app);
        item.chartSourcesCount = Math.max(1, chartAppearances);
        item.releaseTimestampMillis = parseDateMillis(app.getReleaseDate());
        item.updatedTimestampMillis = parseDateMillis(app.getUpdatedDate());

        boolean hasRelease = item.releaseTimestampMillis > 0 && item.releaseTimestampMillis <= nowMillis;
        boolean hasUpdated = item.updatedTimestampMillis > 0 && item.updatedTimestampMillis <= nowMillis;

        double ageDays = hasRelease
            ? Math.max(1.0, (nowMillis - item.releaseTimestampMillis) / (double) MILLIS_PER_DAY)
            : 180.0;
        double updatedDays = hasUpdated
            ? Math.max(1.0, (nowMillis - item.updatedTimestampMillis) / (double) MILLIS_PER_DAY)
            : 45.0;

        long reviews = Math.max(0L, app.getReviewCount());
        long curVerReviews = Math.max(0L, app.getCurrentVersionReviewCount());
        double rating = app.getRating();
        int rank = app.getRankPosition();
        int periodDays = period != null ? period.getDays() : 7;

        double lifetimeDailyRate = reviews / Math.max(1.0, ageDays);
        double currentVerDailyRate = curVerReviews > 0 ? (curVerReviews / Math.max(1.0, updatedDays)) : 0.0;
        double currentVerShare = reviews > 0 ? Math.min(1.0, curVerReviews / (double) reviews) : 0.0;

        // Compute real momentum score adjusted by selected Growth Period
        double rankComponent = rank > 0 ? Math.max(0.0, (55 - Math.min(55, rank)) * 0.65) : 6.0;
        double multiChartComponent = (item.chartSourcesCount - 1) * 14.0;

        double recencyWeight;
        if (periodDays <= 1) {
            recencyWeight = updatedDays <= 3 ? 22.0 : (updatedDays <= 7 ? 14.0 : (updatedDays <= 30 ? 4.0 : -8.0));
        } else if (periodDays <= 7) {
            recencyWeight = updatedDays <= 7 ? 20.0 : (updatedDays <= 21 ? 11.0 : (updatedDays <= 60 ? 2.0 : -10.0));
        } else if (periodDays <= 30) {
            recencyWeight = updatedDays <= 30 ? 15.0 : (updatedDays <= 90 ? 6.0 : -10.0);
        } else {
            recencyWeight = updatedDays <= 90 ? 12.0 : -8.0;
        }

        double velocityComponent = Math.min(28.0, Math.log10(1.0 + lifetimeDailyRate * periodDays) * 7.5);
        if (currentVerDailyRate > lifetimeDailyRate && curVerReviews >= 5) {
            velocityComponent += Math.min(16.0, (currentVerDailyRate / Math.max(0.5, lifetimeDailyRate)) * 4.0);
        }

        double launchBoost = 0.0;
        if (hasRelease && ageDays <= Math.max(14, periodDays)) {
            launchBoost = 16.0;
        } else if (hasRelease && ageDays <= 45) {
            launchBoost = 9.0;
        }

        double ratingModifier = 0.0;
        if (rating >= 4.5) ratingModifier = 12.0;
        else if (rating >= 4.1) ratingModifier = 6.0;
        else if (rating > 0 && rating < 3.6) ratingModifier = -26.0;
        else if (rating > 0 && rating < 3.9) ratingModifier = -10.0;

        double stalePenalty = (hasUpdated && updatedDays > 180) ? -22.0 : 0.0;

        double rawGrowth = rankComponent + multiChartComponent + recencyWeight
            + velocityComponent + launchBoost + ratingModifier + stalePenalty;
        if (app.hasAsospyGrowthPct()) {
            item.growthScore = Math.round(app.getAsospyGrowthPct() * 10.0) / 10.0;
        } else {
            item.growthScore = Math.round(rawGrowth * 10.0) / 10.0;
        }

        // Evaluate all 10 Growth Signals (merging ASOSpy's backend pattern tags when present)
        item.matchedSignals.clear();
        List<GrowthSignal> asospySignals = new ArrayList<>();
        String rawPat = app.getAsospyMatchedPattern();
        if (rawPat != null && !rawPat.isEmpty()) {
            for (String token : rawPat.split(",")) {
                GrowthSignal mapped = PublicAsoFetcher.mapAsospyPatternKey(token);
                if (mapped != null) {
                    item.matchedSignals.add(mapped);
                    if (!asospySignals.contains(mapped)) asospySignals.add(mapped);
                }
            }
        }

        if (hasRelease && ageDays <= 14.0) {
            item.matchedSignals.add(GrowthSignal.FRESH_LAUNCH);
        }
        if (hasRelease && ageDays <= 30.0) {
            item.matchedSignals.add(GrowthSignal.NEW_THIS_MONTH);
        }

        if (!app.hasAsospyGrowthPct()) {
            if (hasRelease && ageDays <= 45.0 && ((rank > 0 && rank <= 35) || item.growthScore >= 38.0 || (rating >= 4.3 && lifetimeDailyRate >= 5.0))) {
                item.matchedSignals.add(GrowthSignal.EARLY_WINNER);
            }
            if (hasRelease && ageDays <= 60.0 && (reviews >= 500 || (rank > 0 && rank <= 15 && app.getSourceTag().toLowerCase(Locale.US).contains("new")))) {
                item.matchedSignals.add(GrowthSignal.BIG_LAUNCH);
            }
            if (item.growthScore >= 42.0 || (rank > 0 && rank <= 20 && updatedDays <= 14.0) || (currentVerShare >= 0.25 && updatedDays <= 21.0)) {
                item.matchedSignals.add(GrowthSignal.FAST_MOVER);
            }
            if ((currentVerDailyRate > lifetimeDailyRate * 1.15 && curVerReviews >= 10 && updatedDays <= 30.0)
                || (hasUpdated && updatedDays <= Math.max(7.0, periodDays) && item.growthScore >= 34.0)) {
                item.matchedSignals.add(GrowthSignal.ACCELERATING);
            }
            if ((hasRelease && ageDays > 14.0 && ageDays <= 180.0 && item.growthScore >= 32.0)
                || (rank > 0 && rank <= 20 && reviews < 50_000 && rating >= 4.0)) {
                item.matchedSignals.add(GrowthSignal.BREAKOUT);
            }
            if ((!hasRelease || ageDays > 60.0) && rating >= 4.1 && (reviews >= 1_500 || (rank > 0 && rank <= 25)) && item.growthScore >= 16.0) {
                item.matchedSignals.add(GrowthSignal.SUSTAINED_GROWTH);
            }
            if (hasRelease && ageDays > 180.0 && hasUpdated && updatedDays <= 21.0 && rating >= 3.8 && item.growthScore >= 14.0) {
                item.matchedSignals.add(GrowthSignal.COMEBACK);
            }
            if (item.growthScore < 10.0 || (rating > 0.0 && rating < 3.6) || (hasUpdated && updatedDays > 180.0)) {
                item.matchedSignals.add(GrowthSignal.DECLINING);
            }
        } else if (item.growthScore < 0.0) {
            item.matchedSignals.add(GrowthSignal.DECLINING);
        }

        // Ensure primary signal is assigned cleanly
        GrowthSignal[] priorityOrder = {
            GrowthSignal.EARLY_WINNER,
            GrowthSignal.BIG_LAUNCH,
            GrowthSignal.FRESH_LAUNCH,
            GrowthSignal.BREAKOUT,
            GrowthSignal.ACCELERATING,
            GrowthSignal.FAST_MOVER,
            GrowthSignal.NEW_THIS_MONTH,
            GrowthSignal.COMEBACK,
            GrowthSignal.SUSTAINED_GROWTH,
            GrowthSignal.DECLINING
        };
        if (!asospySignals.isEmpty()) {
            item.primarySignal = asospySignals.get(0);
        } else {
            item.primarySignal = item.growthScore < 10.0 ? GrowthSignal.DECLINING : GrowthSignal.SUSTAINED_GROWTH;
            for (GrowthSignal sig : priorityOrder) {
                if (item.matchedSignals.contains(sig)) {
                    item.primarySignal = sig;
                    break;
                }
            }
        }
        if (item.matchedSignals.isEmpty()) {
            item.matchedSignals.add(item.primarySignal);
        }

        return item;
    }

    public static TrendingFilterResult applyFilters(
        List<TrendingAppItem> enrichedPool,
        TrendingFilterCriteria criteria,
        long nowMillis
    ) {
        TrendingFilterResult result = new TrendingFilterResult();
        for (GrowthSignal sig : GrowthSignal.values()) {
            result.signalCounts.put(sig, 0);
        }
        result.availableCategories.add("All Categories");

        if (enrichedPool == null || enrichedPool.isEmpty()) {
            return result;
        }
        TrendingFilterCriteria c = criteria != null ? criteria : new TrendingFilterCriteria();

        // 1. Store filter + dynamic category extraction
        List<TrendingAppItem> storeMatched = new ArrayList<>();
        Set<String> categorySet = new LinkedHashSet<>();
        for (TrendingAppItem item : enrichedPool) {
            StorePlatform appStore = item.app.getStore();
            boolean matchesStore = c.storeFilter == StorePlatform.ALL || appStore == c.storeFilter;
            if (matchesStore) {
                storeMatched.add(item);
                String cat = item.app.getCategory();
                if (cat != null && !cat.trim().isEmpty()) {
                    categorySet.add(cat.trim());
                }
            }
        }
        List<String> sortedCategories = new ArrayList<>(categorySet);
        Collections.sort(sortedCategories, String.CASE_INSENSITIVE_ORDER);
        result.availableCategories.addAll(sortedCategories);
        result.totalStoreMatchedCount = storeMatched.size();

        // 2. Category, Launch Date & Advanced Filters
        List<TrendingAppItem> preSignalFiltered = new ArrayList<>();
        String q = c.searchQuery != null ? c.searchQuery.trim().toLowerCase(Locale.US) : "";
        int maxLaunchDays = c.launchDateRange != null ? c.launchDateRange.getMaxAgeDays() : -1;

        for (TrendingAppItem item : storeMatched) {
            AppItem app = item.app;

            if (c.categoryFilter != null && !"All Categories".equalsIgnoreCase(c.categoryFilter)) {
                if (!c.categoryFilter.equalsIgnoreCase(app.getCategory())) {
                    continue;
                }
            }

            if (maxLaunchDays > 0) {
                if (item.releaseTimestampMillis <= 0 || item.releaseTimestampMillis > nowMillis) {
                    continue;
                }
                double ageDays = (nowMillis - item.releaseTimestampMillis) / (double) MILLIS_PER_DAY;
                if (ageDays > maxLaunchDays) {
                    continue;
                }
            }

            if (c.appTypeFilter != TrendingFilterCriteria.AppTypeFilter.ALL) {
                boolean isGame = isGameApp(app);
                if (c.appTypeFilter == TrendingFilterCriteria.AppTypeFilter.GAMES_ONLY && !isGame) {
                    continue;
                }
                if (c.appTypeFilter == TrendingFilterCriteria.AppTypeFilter.APPS_ONLY && isGame) {
                    continue;
                }
            }
            if (c.priceFilter == TrendingFilterCriteria.PriceFilter.FREE && !app.isFree()) {
                continue;
            }
            if (c.priceFilter == TrendingFilterCriteria.PriceFilter.PAID && app.isFree()) {
                continue;
            }
            if (c.minRating > 0.0 && app.getRating() < c.minRating) {
                continue;
            }
            if (c.minReviews > 0L && app.getReviewCount() < c.minReviews) {
                continue;
            }
            if (c.minInstalls > 0L && app.getMinInstalls() < c.minInstalls) {
                continue;
            }
            if (c.minDailyInstalls > 0L && app.getDailyInstalls() < c.minDailyInstalls) {
                continue;
            }
            if (!q.isEmpty()) {
                String title = app.getTitle() != null ? app.getTitle().toLowerCase(Locale.US) : "";
                String dev = app.getDeveloper() != null ? app.getDeveloper().toLowerCase(Locale.US) : "";
                String id = app.getId() != null ? app.getId().toLowerCase(Locale.US) : "";
                String cat = app.getCategory() != null ? app.getCategory().toLowerCase(Locale.US) : "";
                if (!title.contains(q) && !dev.contains(q) && !id.contains(q) && !cat.contains(q)) {
                    continue;
                }
            }

            preSignalFiltered.add(item);
            for (GrowthSignal sig : item.matchedSignals) {
                result.signalCounts.put(sig, result.signalCounts.getOrDefault(sig, 0) + 1);
            }
        }

        // 3. Growth Signal filter (empty selection = All)
        for (TrendingAppItem item : preSignalFiltered) {
            if (c.selectedSignals.isEmpty()) {
                result.items.add(item);
            } else {
                boolean matchesAny = false;
                for (GrowthSignal sig : c.selectedSignals) {
                    if (item.matchedSignals.contains(sig)) {
                        matchesAny = true;
                        break;
                    }
                }
                if (matchesAny) {
                    result.items.add(item);
                }
            }
        }

        // 4. Sorting (Sort by Growth / Daily Installs / Installs / Rank / Rating / Reviews / Launch / Updated + Asc/Desc)
        Comparator<TrendingAppItem> comparator;
        switch (c.sortBy) {
            case DAILY_INSTALLS:
                comparator = (a, b) -> Long.compare(a.app.getDailyInstalls(), b.app.getDailyInstalls());
                break;
            case INSTALLS:
                comparator = (a, b) -> Long.compare(a.app.getMinInstalls(), b.app.getMinInstalls());
                break;
            case RANK:
                comparator = (a, b) -> {
                    int ra = a.app.getRankPosition() > 0 ? a.app.getRankPosition() : Integer.MAX_VALUE;
                    int rb = b.app.getRankPosition() > 0 ? b.app.getRankPosition() : Integer.MAX_VALUE;
                    return Integer.compare(rb, ra);
                };
                break;
            case RATING:
                comparator = (a, b) -> Double.compare(a.app.getRating(), b.app.getRating());
                break;
            case REVIEWS:
                comparator = (a, b) -> Long.compare(a.app.getReviewCount(), b.app.getReviewCount());
                break;
            case LAUNCH_DATE:
                comparator = (a, b) -> Long.compare(a.releaseTimestampMillis, b.releaseTimestampMillis);
                break;
            case UPDATED_DATE:
                comparator = (a, b) -> Long.compare(a.updatedTimestampMillis, b.updatedTimestampMillis);
                break;
            case GROWTH:
            default:
                comparator = (a, b) -> Double.compare(a.growthScore, b.growthScore);
                break;
        }

        final Comparator<TrendingAppItem> baseComp = comparator;
        result.items.sort((a, b) -> {
            int cmp = baseComp.compare(a, b);
            if (!c.ascending) {
                cmp = -cmp;
            }
            if (cmp != 0) return cmp;
            return Double.compare(b.growthScore, a.growthScore);
        });

        for (int i = 0; i < result.items.size(); i++) {
            result.items.get(i).dynamicRank = i + 1;
        }

        return result;
    }

    public static long parseDateMillis(String raw) {
        if (raw == null) return -1L;
        String s = raw.trim();
        if (s.isEmpty() || "—".equals(s)) return -1L;

        String[] patterns = {
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
            "MMM d, yyyy",
            "d MMM yyyy",
            "MMMM d, yyyy"
        };

        for (String p : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(p, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = sdf.parse(s);
                if (d != null) return d.getTime();
            } catch (Exception ignored) {
            }
        }
        return -1L;
    }

    private static boolean isGameApp(AppItem app) {
        String cat = app.getCategory() != null ? app.getCategory().toLowerCase(Locale.US) : "";
        String src = app.getSourceTag() != null ? app.getSourceTag().toLowerCase(Locale.US) : "";
        return cat.contains("game") || src.contains("game")
            || "arcade".equals(cat) || "action".equals(cat) || "puzzle".equals(cat)
            || "casual".equals(cat) || "simulation".equals(cat) || "strategy".equals(cat)
            || "adventure".equals(cat) || "racing".equals(cat) || "role playing".equals(cat)
            || "card".equals(cat) || "board".equals(cat) || "casino".equals(cat)
            || "trivia".equals(cat) || "word".equals(cat);
    }
}
