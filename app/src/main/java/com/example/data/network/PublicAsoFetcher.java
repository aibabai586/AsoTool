package com.example.data.network;

import android.text.Html;

import com.example.data.repository.SeedCatalog;
import com.example.model.AppAdsTxtReport;
import com.example.model.AppItem;
import com.example.model.AsoAuditReport;
import com.example.model.GrowthSignal;
import com.example.model.KeywordAnalysisResult;
import com.example.model.LocalizationCheckItem;
import com.example.model.StatusCheckResult;
import com.example.model.StorePlatform;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PublicAsoFetcher {

    public static class SearchResponse {
        public final List<AppItem> apps = new ArrayList<>();
        public final List<String> quickSuggestions = new ArrayList<>();
        public String asospyMarkdown = "";
        public String statusMessage = "";
        public boolean isLive = false;
        public long marketTotal = 0L;
        public long marketLive = 0L;
        public long marketRemoved = 0L;
        public long marketDevelopers = 0L;
        public long marketTotalInstalls = 0L;
        public long marketDailyInstalls = 0L;
    }

    public static class ChartResponse {
        public final List<AppItem> apps = new ArrayList<>();
        public String statusMessage = "";
        public boolean isLive = false;
    }

    public static class TrendingPoolResponse {
        public final List<AppItem> apps = new ArrayList<>();
        public final Map<String, Integer> appearanceCounts = new HashMap<>();
        public final Map<GrowthSignal, Long> globalRadarCounts = new EnumMap<>(GrowthSignal.class);
        public long globalRadarTotal = 0L;
        public int radarPeriodDays = 30;
        public String statusMessage = "";
        public boolean isLive = false;
    }

    public static class CollectionPageResponse {
        public final List<AppItem> apps = new ArrayList<>();
        public int totalResults = 0;
        public int perPage = 3;
        public int nextOffset = 0;
        public boolean hasMore = false;
        public boolean isLive = false;
        public String title = "";
        public String platform = "";
        public String statusMessage = "";
    }

    public static class RemovalStatsSummary {
        public long totalRemoved = 0;
        public long appsRemoved = 0;
        public long gamesRemoved = 0;
        public long freeRemoved = 0;
        public long paidRemoved = 0;
        public long totalActive = 0;
        public String updatedAt = "";
        public boolean isLive = false;
    }

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "the", "and", "for", "with", "your", "you", "this", "that", "from", "are",
        "was", "were", "have", "has", "can", "will", "all", "our", "any", "more",
        "app", "apps", "use", "get", "new", "one", "out", "into", "over", "also",
        "not", "but", "they", "their", "them", "what", "when", "how", "why", "who"
    ));

    private PublicAsoFetcher() {}

    public static SearchResponse searchPublicStores(String rawQuery, StorePlatform platform, String country) {
        return searchPublicStores(rawQuery, platform, country, false, false, "relevance");
    }

    public static SearchResponse searchPublicStores(
        String rawQuery,
        StorePlatform platform,
        String country,
        boolean liveOnly,
        boolean freeOnly,
        String sortBy
    ) {
        SearchResponse response = new SearchResponse();
        String query = extractIdentifier(rawQuery != null ? rawQuery.trim() : "");
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);

        if (query.isEmpty()) {
            response.apps.addAll(SeedCatalog.getFeaturedApps());
            response.statusMessage = "Showing featured ASOSpy apps. Enter a query or tap a trending chip to fetch live store data.";
            return response;
        }

        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(5);
        try {
            java.util.concurrent.Future<AppItem> playExactFut = null;
            if (query.contains(".") && !query.contains(" ") && (platform == StorePlatform.ALL || platform == StorePlatform.GOOGLE_PLAY)) {
                playExactFut = pool.submit(() -> fetchGooglePlayAppDetails(query, cc));
            }

            java.util.concurrent.Future<AppItem> iosExactFut = null;
            if (query.matches("\\d{6,12}") && (platform == StorePlatform.ALL || platform == StorePlatform.APP_STORE)) {
                iosExactFut = pool.submit(() -> fetchItunesLookupById(query, cc));
            }

            java.util.concurrent.Future<SearchResponse> asoMarketFut = pool.submit(() ->
                searchAsospyMarket(query, platform, liveOnly, freeOnly, sortBy));

            java.util.concurrent.Future<List<AppItem>> itunesFut = null;
            if (platform == StorePlatform.ALL || platform == StorePlatform.APP_STORE) {
                itunesFut = pool.submit(() -> searchItunes(query, cc, 15));
            }

            java.util.concurrent.Future<List<AppItem>> playSearchFut = null;
            if (platform == StorePlatform.ALL || platform == StorePlatform.GOOGLE_PLAY) {
                playSearchFut = pool.submit(() -> searchGooglePlayPublic(query, cc, 8));
            }

            java.util.concurrent.Future<List<String>> quickSugFut = pool.submit(() ->
                fetchQuickSearchSuggestions(query, platform, cc));

            if (playExactFut != null) {
                AppItem playExact = safeGet(playExactFut);
                if (playExact != null) {
                    response.apps.add(playExact);
                    response.isLive = true;
                }
            }

            if (iosExactFut != null) {
                AppItem iosExact = safeGet(iosExactFut);
                if (iosExact != null && !containsId(response.apps, iosExact.getId())) {
                    response.apps.add(iosExact);
                    response.isLive = true;
                }
            }

            SearchResponse marketRes = safeGet(asoMarketFut);
            if (marketRes != null) {
                response.marketTotal = marketRes.marketTotal;
                response.marketLive = marketRes.marketLive;
                response.marketRemoved = marketRes.marketRemoved;
                response.marketDevelopers = marketRes.marketDevelopers;
                response.marketTotalInstalls = marketRes.marketTotalInstalls;
                response.marketDailyInstalls = marketRes.marketDailyInstalls;
                for (AppItem item : marketRes.apps) {
                    if (!containsId(response.apps, item.getId())) {
                        response.apps.add(item);
                    }
                }
                if (marketRes.isLive) {
                    response.isLive = true;
                }
            }

            if (itunesFut != null) {
                List<AppItem> iosResults = safeGet(itunesFut);
                if (iosResults != null && !iosResults.isEmpty()) {
                    for (AppItem item : iosResults) {
                        if (!containsId(response.apps, item.getId())) {
                            response.apps.add(item);
                        }
                    }
                    response.isLive = true;
                }
            }

            if (playSearchFut != null) {
                List<AppItem> playResults = safeGet(playSearchFut);
                if (playResults != null && !playResults.isEmpty()) {
                    for (AppItem item : playResults) {
                        if (!containsId(response.apps, item.getId())) {
                            response.apps.add(item);
                        }
                    }
                    response.isLive = true;
                }
            }

            List<String> suggestions = safeGet(quickSugFut);
            if (suggestions != null) {
                response.quickSuggestions.addAll(suggestions);
            }
        } finally {
            pool.shutdownNow();
        }

        // Apply optional live-only / free-only client filtering uniformly across store results
        if (liveOnly || freeOnly) {
            List<AppItem> filtered = new ArrayList<>();
            for (AppItem item : response.apps) {
                if (liveOnly && item.isRemovedFromStore()) continue;
                if (freeOnly && !item.isFree()) continue;
                filtered.add(item);
            }
            response.apps.clear();
            response.apps.addAll(filtered);
        }

        if (platform == StorePlatform.ASOSPY_INDEX && response.apps.isEmpty()) {
            String md = fetchAsospyPublicSearch(query);
            if (md != null && !md.trim().isEmpty()) {
                response.asospyMarkdown = md.trim();
                response.isLive = true;
            }
        }

        // Offline seed fallback only when no live results found
        if (!response.isLive) {
            String lower = query.toLowerCase(Locale.US);
            for (AppItem seed : SeedCatalog.getFeaturedApps()) {
                boolean matches = seed.getTitle().toLowerCase(Locale.US).contains(lower)
                    || seed.getId().toLowerCase(Locale.US).contains(lower)
                    || seed.getDeveloper().toLowerCase(Locale.US).contains(lower);
                if (matches && !containsId(response.apps, seed.getId())) {
                    response.apps.add(seed);
                }
            }
        }

        if (response.isLive) {
            response.statusMessage = "Fetched " + response.apps.size() + " live result(s) for \"" + query + "\" (" + cc.toUpperCase(Locale.US) + ")";
        } else if (!response.apps.isEmpty()) {
            response.statusMessage = "Offline fallback: matched " + response.apps.size() + " cached app(s)";
        } else {
            response.statusMessage = "No public results found for \"" + query + "\". Try another keyword or package ID.";
        }
        return response;
    }

    public static SearchResponse searchAsospyMarket(
        String query,
        StorePlatform platform,
        boolean liveOnly,
        boolean freeOnly,
        String sortBy
    ) {
        SearchResponse response = new SearchResponse();
        try {
            String endpoint;
            String defaultPlat;
            if (platform == StorePlatform.APP_STORE) {
                endpoint = "https://api.asospy.dev/api/ios/search/apps";
                defaultPlat = "ios";
            } else if (platform == StorePlatform.GOOGLE_PLAY) {
                endpoint = "https://api.asospy.dev/api/android/search/apps";
                defaultPlat = "android";
            } else {
                endpoint = "https://api.asospy.dev/api/search/apps";
                defaultPlat = "both";
            }

            JSONObject payload = new JSONObject();
            payload.put("keyword", query);
            payload.put("page", 1);
            if (liveOnly) {
                payload.put("available", 1);
            }
            if (freeOnly) {
                payload.put("free", true);
            }
            if (sortBy != null && !sortBy.isEmpty() && !"relevance".equalsIgnoreCase(sortBy)) {
                payload.put("sort_by", sortBy);
                payload.put("sort_order", "desc");
            }

            String body = HttpClient.postJson(endpoint, payload.toString(), "https://asospy.com", "https://asospy.com/");
            if (body == null || body.isEmpty()) return response;

            JSONObject root = new JSONObject(body);
            JSONObject data = root.optJSONObject("data");
            if (data == null) return response;

            response.marketTotal = data.optLong("total", 0L);
            response.marketDevelopers = data.optLong("total_developers", 0L);
            response.marketLive = data.optLong("total_apps_live", 0L);
            response.marketRemoved = data.optLong("total_apps_removed", 0L);
            response.marketTotalInstalls = data.optLong("total_installs", 0L);
            response.marketDailyInstalls = data.optLong("total_daily_installs", 0L);

            List<AppItem> parsed = parseAsospyAppsArray(data.optJSONArray("apps"), defaultPlat, 0, "ASOSpy Market");
            response.apps.addAll(parsed);
            response.isLive = !parsed.isEmpty() || response.marketTotal > 0;
        } catch (Exception ignored) {
        }
        return response;
    }

    public static List<String> fetchQuickSearchSuggestions(String query, StorePlatform platform, String country) {
        Set<String> out = new LinkedHashSet<>();
        String q = query != null ? query.trim() : "";
        if (q.length() < 2) return new ArrayList<>(out);
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        String platParam = platform == StorePlatform.APP_STORE ? "ios" : "android";

        try {
            String autoUrl = "https://api.asospy.dev/api/keywords/autocomplete?q="
                + URLEncoder.encode(q, StandardCharsets.UTF_8.name())
                + "&country=" + cc + "&platform=" + platParam;
            String autoJson = HttpClient.getWithOrigin(autoUrl, "https://asospy.com", "https://asospy.com/");
            if (autoJson != null && !autoJson.isEmpty()) {
                JSONObject root = new JSONObject(autoJson);
                JSONArray results = root.optJSONArray("results");
                if (results != null) {
                    for (int i = 0; i < Math.min(results.length(), 8); i++) {
                        String s = results.optString(i, "").trim();
                        if (!s.isEmpty()) out.add(s);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        try {
            JSONObject quickPayload = new JSONObject();
            quickPayload.put("searchTerm", q);
            String quickJson = HttpClient.postJson(
                "https://api.asospy.dev/api/search/quick/apps",
                quickPayload.toString(),
                "https://asospy.com",
                "https://asospy.com/"
            );
            if (quickJson != null && !quickJson.isEmpty()) {
                JSONObject root = new JSONObject(quickJson);
                JSONArray data = root.optJSONArray("data");
                if (data != null) {
                    for (int i = 0; i < Math.min(data.length(), 5); i++) {
                        JSONObject item = data.optJSONObject(i);
                        if (item != null) {
                            String t = item.optString("title", "").trim();
                            if (!t.isEmpty()) {
                                int colon = t.indexOf(':');
                                String shortTitle = (colon > 2 && colon < 28) ? t.substring(0, colon).trim() : t;
                                if (shortTitle.length() <= 32) {
                                    out.add(shortTitle);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (out.size() < 4) {
            for (String s : fetchKeywordSuggestions(q)) {
                if (out.size() >= 10) break;
                out.add(s);
            }
        }
        return new ArrayList<>(out);
    }

    public static List<AppItem> searchItunes(String query, String country, int limit) {
        List<AppItem> results = new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
            String url = "https://itunes.apple.com/search?term=" + encoded
                + "&entity=software&country=" + country + "&limit=" + limit;
            String jsonStr = HttpClient.get(url, "application/json");
            if (jsonStr == null) return results;

            JSONObject root = new JSONObject(jsonStr);
            JSONArray arr = root.optJSONArray("results");
            if (arr == null) return results;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    AppItem item = parseItunesJsonObject(obj, i + 1);
                    if (item != null) results.add(item);
                }
            }
        } catch (Exception ignored) {
        }
        return results;
    }

    public static AppItem fetchItunesLookupById(String idOrBundle, String country) {
        try {
            String param = idOrBundle.matches("\\d+") ? "id=" + idOrBundle : "bundleId=" + URLEncoder.encode(idOrBundle, "UTF-8");
            String url = "https://itunes.apple.com/lookup?" + param + "&country=" + country;
            String jsonStr = HttpClient.get(url, "application/json");
            if (jsonStr == null) return null;
            JSONObject root = new JSONObject(jsonStr);
            JSONArray arr = root.optJSONArray("results");
            if (arr != null && arr.length() > 0) {
                return parseItunesJsonObject(arr.getJSONObject(0), 0);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static AppItem parseItunesJsonObject(JSONObject obj, int rank) {
        String trackName = obj.optString("trackName", "");
        if (trackName.isEmpty()) return null;

        AppItem item = new AppItem();
        String bundleId = obj.optString("bundleId", "");
        String trackId = String.valueOf(obj.optLong("trackId", 0));
        item.setId(!bundleId.isEmpty() ? bundleId : trackId);
        item.setTrackId(trackId);
        item.setTitle(trackName);
        item.setDeveloper(obj.optString("artistName", "Unknown Developer"));
        item.setStore(StorePlatform.APP_STORE);
        item.setCategory(obj.optString("primaryGenreName", "Apps"));

        String art = obj.optString("artworkUrl512", obj.optString("artworkUrl100", ""));
        item.setIconUrl(art);
        item.setRating(obj.optDouble("averageUserRating", 0.0));
        item.setReviewCount(obj.optLong("userRatingCount", 0L));
        item.setCurrentVersionReviewCount(obj.optLong("userRatingCountForCurrentVersion", 0L));

        double price = obj.optDouble("price", 0.0);
        String formattedPrice = obj.optString("formattedPrice", price <= 0 ? "Free" : "$" + price);
        item.setPriceLabel(formattedPrice);
        item.setFree(price <= 0.001);

        item.setVersion(obj.optString("version", ""));
        try {
            item.setSizeBytes(Long.parseLong(obj.optString("fileSizeBytes", "0")));
        } catch (Exception ignored) {
        }
        item.setReleaseDate(obj.optString("releaseDate", ""));
        item.setUpdatedDate(obj.optString("currentVersionReleaseDate", ""));
        String desc = obj.optString("description", "");
        item.setDescription(desc);
        item.setShortDescription(desc.length() > 140 ? desc.substring(0, 137) + "..." : desc);
        item.setStoreUrl(obj.optString("trackViewUrl", "https://apps.apple.com/app/id" + trackId));
        item.setDeveloperWebsite(obj.optString("sellerUrl", ""));
        item.setReleaseNotes(obj.optString("releaseNotes", ""));
        item.setContentRating(obj.optString("trackContentRating", ""));
        item.setRankPosition(rank);
        item.setSourceTag("iTunes Live API");
        item.setAccentColor(0xFF7635DC);

        JSONArray langs = obj.optJSONArray("languageCodesISO2A");
        if (langs != null) {
            item.setLanguagesCount(langs.length());
            StringBuilder lb = new StringBuilder();
            for (int i = 0; i < Math.min(langs.length(), 10); i++) {
                if (i > 0) lb.append(", ");
                lb.append(langs.optString(i));
            }
            if (langs.length() > 10) lb.append(" +").append(langs.length() - 10);
            item.setLanguagesSummary(lb.toString());
        }

        JSONArray shots = obj.optJSONArray("screenshotUrls");
        if (shots != null) {
            List<String> shotList = new ArrayList<>();
            for (int i = 0; i < Math.min(shots.length(), 5); i++) {
                shotList.add(shots.optString(i));
            }
            item.setScreenshots(shotList);
        }

        item.setTopKeywords(extractTopWordsFromText(trackName + " " + desc, 5));
        return item;
    }

    public static ChartResponse fetchAppleTopCharts(String country, String chartType) {
        ChartResponse response = new ChartResponse();
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);

        // First try modern Apple Marketing Tools RSS v2 (top-free / top-paid)
        if ("top-free".equals(chartType) || "top-paid".equals(chartType)) {
            String url = "https://rss.applemarketingtools.com/api/v2/" + cc + "/apps/" + chartType + "/25/apps.json";
            String jsonStr = HttpClient.get(url, "application/json");
            if (jsonStr != null) {
                try {
                    JSONObject root = new JSONObject(jsonStr);
                    JSONObject feed = root.optJSONObject("feed");
                    JSONArray results = feed != null ? feed.optJSONArray("results") : null;
                    if (results != null && results.length() > 0) {
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject obj = results.optJSONObject(i);
                            if (obj == null) continue;
                            AppItem item = new AppItem();
                            String trackId = obj.optString("id", "");
                            item.setId(trackId);
                            item.setTrackId(trackId);
                            item.setTitle(obj.optString("name", "App"));
                            item.setDeveloper(obj.optString("artistName", ""));
                            item.setStore(StorePlatform.APP_STORE);
                            item.setIconUrl(obj.optString("artworkUrl100", ""));
                            item.setStoreUrl(obj.optString("url", ""));
                            item.setRankPosition(i + 1);
                            item.setFree("top-free".equals(chartType));
                            item.setPriceLabel("top-free".equals(chartType) ? "Free" : "Paid");
                            item.setSourceTag("Apple RSS Live");
                            item.setAccentColor(0xFF00A76F);
                            JSONArray genres = obj.optJSONArray("genres");
                            if (genres != null && genres.length() > 0) {
                                item.setCategory(genres.getJSONObject(0).optString("name", "Apps"));
                            }
                            response.apps.add(item);
                        }
                        response.isLive = true;
                        response.statusMessage = "Live Apple Top Charts (" + cc.toUpperCase(Locale.US) + " • " + chartType + ")";
                        return response;
                    }
                } catch (Exception ignored) {
                }
            }
        }

        // Fallback & top-grossing via classic iTunes RSS public JSON feed
        String rssFeedName;
        if ("top-paid".equals(chartType)) {
            rssFeedName = "toppaidapplications";
        } else if ("top-grossing".equals(chartType)) {
            rssFeedName = "topgrossingapplications";
        } else {
            rssFeedName = "topfreeapplications";
        }

        String legacyUrl = "https://itunes.apple.com/" + cc + "/rss/" + rssFeedName + "/limit=25/json";
        String jsonStr = HttpClient.get(legacyUrl, "application/json");
        if (jsonStr != null) {
            try {
                JSONObject root = new JSONObject(jsonStr);
                JSONObject feed = root.optJSONObject("feed");
                JSONArray entries = feed != null ? feed.optJSONArray("entry") : null;
                if (entries != null && entries.length() > 0) {
                    for (int i = 0; i < entries.length(); i++) {
                        JSONObject e = entries.optJSONObject(i);
                        if (e == null) continue;
                        AppItem item = new AppItem();
                        JSONObject idObj = e.optJSONObject("id");
                        JSONObject attrs = idObj != null ? idObj.optJSONObject("attributes") : null;
                        String trackId = attrs != null ? attrs.optString("im:id", "") : "";
                        String bundleId = attrs != null ? attrs.optString("im:bundleId", "") : "";
                        item.setId(!bundleId.isEmpty() ? bundleId : trackId);
                        item.setTrackId(trackId);
                        item.setTitle(optLabel(e, "im:name", "App"));
                        item.setDeveloper(optLabel(e, "im:artist", ""));
                        item.setStore(StorePlatform.APP_STORE);
                        item.setRankPosition(i + 1);
                        item.setDescription(optLabel(e, "summary", ""));
                        item.setShortDescription(item.getDescription());
                        item.setStoreUrl(idObj != null ? idObj.optString("label", "") : "");
                        item.setSourceTag("iTunes RSS Live");
                        item.setAccentColor(0xFF00B8D9);

                        JSONArray images = e.optJSONArray("im:image");
                        if (images != null && images.length() > 0) {
                            item.setIconUrl(images.getJSONObject(images.length() - 1).optString("label", ""));
                        }
                        JSONObject cat = e.optJSONObject("category");
                        JSONObject catAttrs = cat != null ? cat.optJSONObject("attributes") : null;
                        if (catAttrs != null) {
                            item.setCategory(catAttrs.optString("label", "Apps"));
                        }
                        JSONObject priceObj = e.optJSONObject("im:price");
                        JSONObject priceAttrs = priceObj != null ? priceObj.optJSONObject("attributes") : null;
                        double amount = priceAttrs != null ? priceAttrs.optDouble("amount", 0.0) : 0.0;
                        item.setFree(amount <= 0.001);
                        item.setPriceLabel(priceObj != null ? priceObj.optString("label", "Free") : "Free");

                        response.apps.add(item);
                    }
                    response.isLive = true;
                    response.statusMessage = "Live iTunes RSS Top Charts (" + cc.toUpperCase(Locale.US) + ")";
                    return response;
                }
            } catch (Exception ignored) {
            }
        }

        // Offline fallback
        List<AppItem> fallback = SeedCatalog.getFeaturedApps();
        for (int i = 0; i < fallback.size(); i++) {
            fallback.get(i).setRankPosition(i + 1);
        }
        response.apps.addAll(fallback);
        response.isLive = false;
        response.statusMessage = "Offline mode: showing cached featured chart items";
        return response;
    }

    public static AppItem fetchGooglePlayAppDetails(String packageId, String country) {
        try {
            String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
            String encodedId = URLEncoder.encode(packageId, "UTF-8");
            String url = "https://play.google.com/store/apps/details?id=" + encodedId + "&hl=en&gl=" + cc;
            String html = HttpClient.get(url, "text/html");
            if (html == null || html.isEmpty()) return null;

            AppItem item = new AppItem();
            item.setId(packageId);
            item.setStore(StorePlatform.GOOGLE_PLAY);
            item.setStoreUrl(url);
            item.setSourceTag("Google Play Live");
            item.setAccentColor(0xFF00A76F);

            // Try parsing JSON-LD SoftwareApplication schema first
            Matcher ldMatcher = Pattern.compile("<script type=\"application/ld\\+json\"[^>]*>(.*?)</script>", Pattern.DOTALL).matcher(html);
            while (ldMatcher.find()) {
                String jsonText = ldMatcher.group(1);
                if (jsonText != null && jsonText.contains("SoftwareApplication")) {
                    try {
                        JSONObject ld = new JSONObject(jsonText.trim());
                        item.setTitle(unescapeHtml(ld.optString("name", "")));
                        item.setCategory(formatPlayCategory(unescapeHtml(ld.optString("applicationCategory", "Apps"))));
                        item.setIconUrl(ld.optString("image", ""));
                        item.setDescription(unescapeHtml(ld.optString("description", "")));
                        String cr = unescapeHtml(ld.optString("contentRating", ""));
                        if (!cr.isEmpty()) item.setContentRating(cr);

                        JSONObject author = ld.optJSONObject("author");
                        if (author != null) {
                            item.setDeveloper(unescapeHtml(author.optString("name", "Developer")));
                        }
                        JSONObject ratingObj = ld.optJSONObject("aggregateRating");
                        if (ratingObj != null) {
                            item.setRating(ratingObj.optDouble("ratingValue", 0.0));
                            try {
                                item.setReviewCount(Long.parseLong(ratingObj.optString("ratingCount", "0").replaceAll("[^0-9]", "")));
                            } catch (Exception ignored) {
                            }
                        }
                        JSONArray offers = ld.optJSONArray("offers");
                        if (offers != null && offers.length() > 0) {
                            double price = offers.getJSONObject(0).optDouble("price", 0.0);
                            item.setFree(price <= 0.001);
                            item.setPriceLabel(price <= 0.001 ? "Free" : "$" + price);
                        }
                    } catch (Exception ignored) {
                    }
                    break;
                }
            }

            // Extract real "Updated on" and "Released on" dates from Play Store HTML when present
            String playUpdated = extractPlayMetaDate(html, "Updated on");
            if (!playUpdated.isEmpty()) item.setUpdatedDate(playUpdated);
            String playReleased = extractPlayMetaDate(html, "Released on");
            if (!playReleased.isEmpty()) item.setReleaseDate(playReleased);

            // Fallback to OpenGraph meta tags if needed
            if (item.getTitle() == null || item.getTitle().isEmpty()) {
                String ogTitle = extractMetaContent(html, "og:title");
                if (ogTitle.isEmpty()) return null;
                ogTitle = ogTitle.replace(" - Apps on Google Play", "").trim();
                item.setTitle(unescapeHtml(ogTitle));
            }
            if (item.getIconUrl().isEmpty()) {
                item.setIconUrl(extractMetaContent(html, "og:image"));
            }
            if (item.getDescription().isEmpty()) {
                item.setDescription(unescapeHtml(extractMetaContent(html, "og:description")));
            }
            String desc = item.getDescription();
            item.setShortDescription(desc.length() > 140 ? desc.substring(0, 137) + "..." : desc);
            if (item.getDeveloper() == null || item.getDeveloper().isEmpty()) {
                item.setDeveloper("Google Play Developer");
            }
            // Extract developer website or support email domain for app-ads.txt
            String website = extractPlayDeveloperWebsite(html);
            if (!website.isEmpty()) {
                item.setDeveloperWebsite(website);
            }
            item.setTopKeywords(extractTopWordsFromText(item.getTitle() + " " + desc, 5));
            return item;
        } catch (Exception ignored) {
            return null;
        }
    }

    public static List<AppItem> searchGooglePlayPublic(String query, String country, int limit) {
        List<AppItem> items = new ArrayList<>();
        try {
            String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://play.google.com/store/search?q=" + encoded + "&c=apps&hl=en&gl=" + cc;
            String html = HttpClient.get(url, "text/html");
            if (html == null || html.isEmpty()) return items;

            Set<String> packageIds = new LinkedHashSet<>();
            Matcher m = Pattern.compile("/store/apps/details\\?id=([a-zA-Z0-9._]+)").matcher(html);
            while (m.find() && packageIds.size() < Math.min(limit, 6)) {
                String pkg = m.group(1);
                if (pkg != null && pkg.contains(".")) {
                    packageIds.add(pkg);
                }
            }

            int rank = 1;
            for (String pkg : packageIds) {
                AppItem detail = fetchGooglePlayAppDetails(pkg, cc);
                if (detail != null) {
                    detail.setRankPosition(rank++);
                    items.add(detail);
                }
            }
        } catch (Exception ignored) {
        }
        return items;
    }

    public static String fetchAsospyPublicSearch(String query) {
        try {
            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://asospy.com/.well-known/search?q=" + encoded;
            return HttpClient.get(url, "text/markdown, text/plain, application/json");
        } catch (Exception ignored) {
            return null;
        }
    }

    public static List<String> fetchKeywordSuggestions(String keyword) {
        List<String> suggestions = new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(keyword, "UTF-8");
            String url = "https://suggestqueries.google.com/complete/search?client=firefox&q=" + encoded;
            String jsonStr = HttpClient.get(url, "application/json");
            if (jsonStr != null) {
                JSONArray root = new JSONArray(jsonStr);
                if (root.length() >= 2) {
                    JSONArray arr = root.getJSONArray(1);
                    for (int i = 0; i < arr.length(); i++) {
                        String s = arr.optString(i, "").trim();
                        if (!s.isEmpty() && !suggestions.contains(s)) {
                            suggestions.add(s);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return suggestions;
    }

    public static KeywordAnalysisResult analyzeKeyword(String keyword, String country) {
        KeywordAnalysisResult result = new KeywordAnalysisResult();
        String cleanKw = keyword != null ? keyword.trim() : "";
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        result.keyword = cleanKw;
        result.country = cc.toUpperCase(Locale.US);

        if (cleanKw.isEmpty()) {
            result.statusMessage = "Enter a keyword to analyze live difficulty & competitor apps.";
            return result;
        }

        List<String> suggestions = fetchKeywordSuggestions(cleanKw);
        result.suggestions.addAll(suggestions);

        List<AppItem> competitors = searchItunes(cleanKw, cc, 20);
        if (!competitors.isEmpty()) {
            result.isLive = true;
            result.topCompetitors.addAll(competitors);

            double sumRating = 0;
            long sumReviews = 0;
            int exactTitle = 0;
            String kwLower = cleanKw.toLowerCase(Locale.US);

            for (AppItem app : competitors) {
                sumRating += app.getRating();
                sumReviews += app.getReviewCount();
                if (app.getTitle().toLowerCase(Locale.US).contains(kwLower)) {
                    exactTitle++;
                }
            }
            int count = competitors.size();
            result.avgCompetitorRating = sumRating / count;
            result.avgCompetitorReviews = sumReviews / count;
            result.exactTitleMatches = exactTitle;

            // Compute objective Difficulty Score (0-100) from real competitor strength
            double logReviewsScore = Math.min(55.0, Math.log10(Math.max(10.0, result.avgCompetitorReviews)) * 10.5);
            double titleMatchScore = (exactTitle / (double) count) * 30.0;
            double ratingScore = Math.max(0.0, (result.avgCompetitorRating - 3.0) * 7.5);
            int difficulty = (int) Math.min(99, Math.max(8, Math.round(logReviewsScore + titleMatchScore + ratingScore)));

            result.difficultyScore = difficulty;
            result.opportunityScore = Math.max(5, 100 - difficulty + Math.min(12, suggestions.size()));
            result.opportunityScore = Math.min(98, result.opportunityScore);
            result.statusMessage = "Live analysis complete: " + count + " App Store competitors + " + suggestions.size() + " Google Suggest ideas";
        } else {
            result.isLive = false;
            result.difficultyScore = 45;
            result.opportunityScore = 55;
            result.statusMessage = "Offline / unreachable: showing estimated baseline metrics";
        }

        return result;
    }

    public static AsoAuditReport auditAppMetadata(String title, String shortDesc, String fullDesc) {
        AsoAuditReport report = new AsoAuditReport();
        String safeTitle = title != null ? title.trim() : "";
        String safeShort = shortDesc != null ? shortDesc.trim() : "";
        String safeFull = fullDesc != null ? fullDesc.trim() : "";

        report.titleLength = safeTitle.length();
        report.shortDescLength = safeShort.length();
        report.fullDescLength = safeFull.length();

        int score = 0;
        if (report.titleLength >= 15 && report.titleLength <= 30) {
            score += 30;
        } else if (report.titleLength > 0 && report.titleLength <= 50) {
            score += 20;
            report.recommendations.add("Keep Title under 30 chars for Google Play & App Store display without truncation.");
        } else {
            report.recommendations.add("Add a concise 20–30 char keyword-rich App Title.");
        }

        if (report.shortDescLength >= 40 && report.shortDescLength <= 80) {
            score += 25;
        } else if (report.shortDescLength > 0) {
            score += 14;
            report.recommendations.add("Use 60–80 chars in Short Description (Google Play limit: 80, iOS Subtitle: 30).");
        } else {
            report.recommendations.add("Short description / subtitle is empty — add core value + 1–2 high-intent keywords.");
        }

        if (report.fullDescLength >= 1200 && report.fullDescLength <= 4000) {
            score += 30;
        } else if (report.fullDescLength >= 400) {
            score += 18;
            report.recommendations.add("Expand Full Description to 1,500–3,000 chars for stronger Google Play indexing.");
        } else {
            score += 6;
            report.recommendations.add("Full description is very short (<400 chars). Add structured feature bullets and keywords.");
        }

        // Compute word frequency & keyword density
        String combined = (safeTitle + " " + safeShort + " " + safeFull).toLowerCase(Locale.US);
        String[] tokens = combined.split("[^a-z0-9]+");
        Map<String, Integer> freq = new HashMap<>();
        int totalValidWords = 0;
        for (String t : tokens) {
            if (t.length() >= 3 && !STOP_WORDS.contains(t) && !t.matches("\\d+")) {
                totalValidWords++;
                freq.put(t, freq.getOrDefault(t, 0) + 1);
            }
        }

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(freq.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        int maxShown = Math.min(8, sorted.size());
        boolean stuffed = false;
        for (int i = 0; i < maxShown; i++) {
            Map.Entry<String, Integer> e = sorted.get(i);
            double density = totalValidWords > 0 ? (e.getValue() * 100.0) / totalValidWords : 0.0;
            if (density > 4.5 && e.getValue() >= 4) stuffed = true;
            report.topKeywords.add(new AsoAuditReport.KeywordDensityEntry(e.getKey(), e.getValue(), density));
        }

        if (stuffed) {
            score += 5;
            report.recommendations.add("Watch out for keyword stuffing (>4.5% density on a single term). Keep density between 1.5% and 3.5%.");
        } else if (!report.topKeywords.isEmpty()) {
            score += 15;
            report.recommendations.add("Healthy keyword density (<4.5%). Top focus keyword: \"" + report.topKeywords.get(0).word + "\".");
        }

        report.overallScore = Math.min(100, score);
        return report;
    }

    public static List<LocalizationCheckItem> checkCrossCountryAvailability(String appIdentifier) {
        List<LocalizationCheckItem> list = new ArrayList<>();
        String cleanId = extractIdentifier(appIdentifier != null ? appIdentifier.trim() : "");
        if (cleanId.isEmpty()) return list;

        Map<String, String> countries = new LinkedHashMap<>();
        countries.put("us", "United States");
        countries.put("in", "India");
        countries.put("gb", "United Kingdom");
        countries.put("de", "Germany");
        countries.put("fr", "France");
        countries.put("jp", "Japan");
        countries.put("br", "Brazil");
        countries.put("es", "Spain");

        boolean isGooglePlayPackage = cleanId.contains(".") && !cleanId.matches("\\d+");
        // Also see if it matches a bundleId on iTunes
        for (Map.Entry<String, String> entry : countries.entrySet()) {
            String cc = entry.getKey();
            LocalizationCheckItem item = new LocalizationCheckItem();
            item.countryCode = cc.toUpperCase(Locale.US);
            item.countryName = entry.getValue();

            AppItem fetched = isGooglePlayPackage
                ? fetchGooglePlayAppDetails(cleanId, cc)
                : fetchItunesLookupById(cleanId, cc);

            // If Play lookup failed or user passed an iOS bundleId, try iTunes bundleId lookup
            if (fetched == null && isGooglePlayPackage) {
                fetched = fetchItunesLookupById(cleanId, cc);
            }

            if (fetched != null) {
                item.available = true;
                item.localizedTitle = fetched.getTitle();
                item.priceLabel = fetched.getPriceLabel();
                item.rating = fetched.getRating();
                item.reviewCount = fetched.getReviewCount();
                item.version = fetched.getVersion();
                item.storeUrl = fetched.getStoreUrl();
            } else {
                item.available = false;
                item.localizedTitle = "Not found in storefront";
                item.priceLabel = "—";
            }
            list.add(item);
        }
        return list;
    }

    public static ChartResponse fetchNewLaunches(String country, String feedType) {
        return fetchNewLaunches(country, feedType, null);
    }

    /**
     * Fetches REAL newly launched apps or games (genreId = "6014" for Games) from Apple's public RSS feeds:
     * newapplications, newfreeapplications, newpaidapplications
     */
    public static ChartResponse fetchNewLaunches(String country, String feedType, String genreId) {
        ChartResponse response = new ChartResponse();
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        String feedName = (feedType == null || feedType.isEmpty()) ? "newapplications" : feedType;
        String genreSegment = (genreId != null && !genreId.isEmpty()) ? "/genre=" + genreId : "";
        String url = "https://itunes.apple.com/" + cc + "/rss/" + feedName + "/limit=25" + genreSegment + "/json";
        String jsonStr = HttpClient.get(url, "application/json");
        if (jsonStr != null) {
            try {
                JSONObject root = new JSONObject(jsonStr);
                JSONObject feed = root.optJSONObject("feed");
                JSONArray entries = feed != null ? feed.optJSONArray("entry") : null;
                if (entries != null && entries.length() > 0) {
                    for (int i = 0; i < entries.length(); i++) {
                        JSONObject e = entries.optJSONObject(i);
                        if (e == null) continue;
                        AppItem item = new AppItem();
                        JSONObject idObj = e.optJSONObject("id");
                        JSONObject attrs = idObj != null ? idObj.optJSONObject("attributes") : null;
                        String trackId = attrs != null ? attrs.optString("im:id", "") : "";
                        String bundleId = attrs != null ? attrs.optString("im:bundleId", "") : "";
                        item.setId(!bundleId.isEmpty() ? bundleId : trackId);
                        item.setTrackId(trackId);
                        item.setTitle(optLabel(e, "im:name", "New App"));
                        item.setDeveloper(optLabel(e, "im:artist", ""));
                        item.setStore(StorePlatform.APP_STORE);
                        item.setRankPosition(i + 1);
                        item.setDescription(optLabel(e, "summary", ""));
                        item.setShortDescription(item.getDescription());
                        item.setStoreUrl(idObj != null ? idObj.optString("label", "") : "");
                        item.setReleaseDate(optLabel(e, "im:releaseDate", ""));
                        item.setSourceTag("6014".equals(genreId) ? "New Game RSS" : "New App RSS");
                        item.setAccentColor(0xFF7635DC);

                        JSONArray images = e.optJSONArray("im:image");
                        if (images != null && images.length() > 0) {
                            item.setIconUrl(images.getJSONObject(images.length() - 1).optString("label", ""));
                        }
                        JSONObject cat = e.optJSONObject("category");
                        JSONObject catAttrs = cat != null ? cat.optJSONObject("attributes") : null;
                        if (catAttrs != null) {
                            item.setCategory(catAttrs.optString("label", "Apps"));
                        }
                        JSONObject priceObj = e.optJSONObject("im:price");
                        JSONObject priceAttrs = priceObj != null ? priceObj.optJSONObject("attributes") : null;
                        double amount = priceAttrs != null ? priceAttrs.optDouble("amount", 0.0) : 0.0;
                        item.setFree(amount <= 0.001);
                        item.setPriceLabel(priceObj != null ? priceObj.optString("label", "Free") : "Free");
                        response.apps.add(item);
                    }
                    response.isLive = true;
                    String kind = "6014".equals(genreId) ? "Games" : "Apps";
                    response.statusMessage = "Live " + cc.toUpperCase(Locale.US) + " Newly Released " + kind + " (" + response.apps.size() + ")";
                    return response;
                }
            } catch (Exception ignored) {
            }
        }
        response.isLive = false;
        response.statusMessage = "No entries returned from Apple RSS for " + cc.toUpperCase(Locale.US) + ".";
        return response;
    }

    /**
     * Fetches live Newly Released Apps/Games for a target country, then runs a real batch
     * lookup against US (or GB if target is US) to identify apps not released in the reference store.
     */
    public static ChartResponse fetchCountryExclusiveReleases(String country, boolean gamesOnly) {
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        String genreId = gamesOnly ? "6014" : null;
        ChartResponse base = fetchNewLaunches(cc, "newapplications", genreId);
        if (!base.isLive || base.apps.isEmpty()) {
            base = fetchNewLaunches(cc, "topfreeapplications", genreId);
        }
        if (!base.isLive || base.apps.isEmpty()) {
            return base;
        }

        String refCc = "us".equals(cc) ? "gb" : "us";
        StringBuilder idJoin = new StringBuilder();
        for (AppItem item : base.apps) {
            if (item.getTrackId() != null && !item.getTrackId().isEmpty()) {
                if (idJoin.length() > 0) idJoin.append(',');
                idJoin.append(item.getTrackId());
            }
        }

        Set<String> presentInRef = new HashSet<>();
        if (idJoin.length() > 0) {
            String lookupUrl = "https://itunes.apple.com/lookup?id=" + idJoin + "&country=" + refCc;
            String jsonStr = HttpClient.get(lookupUrl, "application/json");
            if (jsonStr != null) {
                try {
                    JSONObject root = new JSONObject(jsonStr);
                    JSONArray arr = root.optJSONArray("results");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.optJSONObject(i);
                            if (obj != null) {
                                presentInRef.add(String.valueOf(obj.optLong("trackId", 0)));
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }

        List<AppItem> exclusive = new ArrayList<>();
        List<AppItem> global = new ArrayList<>();
        for (AppItem item : base.apps) {
            if (!presentInRef.contains(item.getTrackId())) {
                item.setSourceTag(cc.toUpperCase(Locale.US) + "-Only (Not in " + refCc.toUpperCase(Locale.US) + ")");
                exclusive.add(item);
            } else {
                item.setSourceTag("Live in " + cc.toUpperCase(Locale.US));
                global.add(item);
            }
        }

        ChartResponse finalRes = new ChartResponse();
        finalRes.isLive = true;
        finalRes.apps.addAll(exclusive);
        finalRes.apps.addAll(global);
        for (int i = 0; i < finalRes.apps.size(); i++) {
            finalRes.apps.get(i).setRankPosition(i + 1);
        }
        String kind = gamesOnly ? "Games" : "Apps";
        finalRes.statusMessage = cc.toUpperCase(Locale.US) + " " + kind + ": "
            + exclusive.size() + " not in " + refCc.toUpperCase(Locale.US)
            + " (listed first) • " + finalRes.apps.size() + " total live";
        return finalRes;
    }

    /**
     * Checks live store availability (Live vs Removed/Delisted 404) and real update metadata
     * for any Google Play package ID, iTunes Track ID, or Bundle ID.
     */
    public static StatusCheckResult checkAppLiveStatus(String rawInput) {
        StatusCheckResult result = new StatusCheckResult();
        String id = extractIdentifier(rawInput != null ? rawInput.trim() : "");
        result.queryId = id;
        if (id.isEmpty()) {
            result.statusSummary = "Enter a Package ID (e.g. com.whatsapp) or iTunes ID.";
            return result;
        }

        AppItem playItem = null;
        AppItem iosItem = null;
        if (id.matches("\\d{6,12}")) {
            iosItem = fetchItunesLookupById(id, "us");
        } else {
            playItem = fetchGooglePlayAppDetails(id, "us");
            iosItem = fetchItunesLookupById(id, "us");
        }

        result.foundOnPlay = (playItem != null);
        result.foundOnAppStore = (iosItem != null);
        result.isAvailable = result.foundOnPlay || result.foundOnAppStore;
        AppItem primary = iosItem != null ? iosItem : playItem;
        result.appItem = primary;

        if (primary != null) {
            result.title = primary.getTitle();
            result.developer = primary.getDeveloper();
            result.version = primary.getVersion();
            result.updatedDate = primary.getUpdatedDate();
            result.releaseDate = primary.getReleaseDate();
            result.priceLabel = primary.getPriceLabel();
            StringBuilder sb = new StringBuilder("LIVE ON STORE");
            if (result.foundOnPlay && result.foundOnAppStore) sb.append(" (Google Play & App Store)");
            else if (result.foundOnPlay) sb.append(" (Google Play)");
            else sb.append(" (App Store)");
            result.statusSummary = sb.toString();
        } else {
            result.statusSummary = "REMOVED / NOT FOUND (404 on Google Play & App Store lookup)";
        }
        return result;
    }

    /**
     * Fetches and parses a real /app-ads.txt file from a developer domain,
     * or resolves the developer's website from a Google Play / App Store app ID first.
     */
    public static AppAdsTxtReport fetchAppAdsTxt(String rawInput) {
        AppAdsTxtReport report = new AppAdsTxtReport();
        String input = rawInput != null ? rawInput.trim() : "";
        if (input.isEmpty()) {
            report.statusMessage = "Enter a developer domain (e.g. spotify.com) or app ID.";
            return report;
        }

        String domain = "";
        if (input.startsWith("http://") || input.startsWith("https://")) {
            domain = extractHost(input);
        } else if (input.matches("\\d{6,12}")) {
            AppItem ios = fetchItunesLookupById(input, "us");
            if (ios != null && !ios.getDeveloperWebsite().isEmpty()) {
                domain = extractHost(ios.getDeveloperWebsite());
            }
        } else if (input.contains(".") && input.split("\\.").length >= 3 && !input.endsWith(".com") && !input.endsWith(".io") && !input.endsWith(".net")) {
            // Likely a package ID like com.kiloo.subwaysurf -> check Play + iTunes for website
            AppItem play = fetchGooglePlayAppDetails(input, "us");
            if (play != null && !play.getDeveloperWebsite().isEmpty()) {
                domain = extractHost(play.getDeveloperWebsite());
            }
            if (domain.isEmpty()) {
                AppItem ios = fetchItunesLookupById(input, "us");
                if (ios != null && !ios.getDeveloperWebsite().isEmpty()) {
                    domain = extractHost(ios.getDeveloperWebsite());
                }
            }
        } else {
            domain = input.replaceFirst("^www\\.", "").split("/")[0].toLowerCase(Locale.US);
        }

        if (domain.isEmpty()) {
            report.statusMessage = "Could not discover a developer website domain for \"" + input + "\". Try entering the developer domain directly (e.g. sybogames.com).";
            return report;
        }

        report.domain = domain;
        String[] candidates = new String[]{
            "https://" + domain + "/app-ads.txt",
            "https://www." + domain + "/app-ads.txt",
            "http://" + domain + "/app-ads.txt"
        };

        String body = null;
        for (String url : candidates) {
            String fetched = HttpClient.get(url, "text/plain");
            if (fetched != null && (fetched.contains(",") || fetched.toLowerCase(Locale.US).contains("direct") || fetched.toLowerCase(Locale.US).contains("reseller"))) {
                body = fetched;
                report.urlChecked = url;
                break;
            }
        }

        if (body == null) {
            report.found = false;
            report.urlChecked = candidates[0];
            report.statusMessage = "No public app-ads.txt file found on " + domain;
            return report;
        }

        report.found = true;
        String[] lines = body.split("\\r?\\n");
        for (String rawLine : lines) {
            String line = rawLine.split("#")[0].trim();
            if (line.isEmpty() || !line.contains(",")) continue;
            String[] parts = line.split(",");
            if (parts.length < 3) continue;
            report.totalLines++;
            String network = parts[0].trim().toLowerCase(Locale.US);
            String relationship = parts[2].trim().toUpperCase(Locale.US);
            if ("DIRECT".equals(relationship)) report.directCount++;
            else if ("RESELLER".equals(relationship)) report.resellerCount++;

            report.networkCounts.put(network, report.networkCounts.getOrDefault(network, 0) + 1);
            if (report.sampleLines.size() < 20) {
                report.sampleLines.add(line);
            }
        }
        report.statusMessage = "Found " + report.totalLines + " authorized ad seller lines on " + domain;
        return report;
    }

    private static String extractHost(String urlString) {
        try {
            String host = new URL(urlString).getHost();
            if (host == null) return "";
            return host.replaceFirst("^www\\.", "").toLowerCase(Locale.US);
        } catch (Exception e) {
            return "";
        }
    }

    private static String extractPlayDeveloperWebsite(String html) {
        if (html == null) return "";
        // Look for mailto support email domain or external developer link excluding google/apple/play links
        Matcher mail = Pattern.compile("mailto:[a-zA-Z0-9._%+-]+@([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})").matcher(html);
        if (mail.find()) {
            String d = mail.group(1);
            if (d != null && !d.contains("gmail.com") && !d.contains("google.com")) {
                return "https://" + d;
            }
        }
        return "";
    }

    public static String extractIdentifier(String input) {
        if (input == null) return "";
        Matcher playMatcher = Pattern.compile("[?&]id=([a-zA-Z0-9._]+)").matcher(input);
        if (playMatcher.find()) return playMatcher.group(1);
        Matcher iosMatcher = Pattern.compile("/id(\\d+)").matcher(input);
        if (iosMatcher.find()) return iosMatcher.group(1);
        return input.trim();
    }

    private static List<String> extractTopWordsFromText(String text, int limit) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String[] tokens = text.toLowerCase(Locale.US).split("[^a-z0-9]+");
        Map<String, Integer> freq = new HashMap<>();
        for (String t : tokens) {
            if (t.length() >= 4 && !STOP_WORDS.contains(t) && !t.matches("\\d+")) {
                freq.put(t, freq.getOrDefault(t, 0) + 1);
            }
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(freq.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(limit, sorted.size()); i++) {
            out.add(sorted.get(i).getKey());
        }
        return out;
    }

    private static String extractMetaContent(String html, String propertyName) {
        Matcher m = Pattern.compile("<meta[^>]+(?:property|name)=[\"']" + Pattern.quote(propertyName) + "[\"'][^>]+content=[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE).matcher(html);
        if (m.find()) return m.group(1) != null ? m.group(1) : "";
        Matcher m2 = Pattern.compile("<meta[^>]+content=[\"']([^\"']*)[\"'][^>]+(?:property|name)=[\"']" + Pattern.quote(propertyName) + "[\"']", Pattern.CASE_INSENSITIVE).matcher(html);
        if (m2.find()) return m2.group(1) != null ? m2.group(1) : "";
        return "";
    }

    private static String unescapeHtml(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        return Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }

    private static String optLabel(JSONObject parent, String key, String fallback) {
        JSONObject child = parent.optJSONObject(key);
        return child != null ? child.optString("label", fallback) : fallback;
    }

    private static boolean containsId(List<AppItem> list, String id) {
        if (id == null) return false;
        for (AppItem item : list) {
            if (id.equalsIgnoreCase(item.getId())) return true;
        }
        return false;
    }

    private static String extractPlayMetaDate(String html, String label) {
        if (html == null) return "";
        Matcher m = Pattern.compile(Pattern.quote(label) + "<[^>]+>(?:<[^>]+>)*([A-Z][a-z]{2,8} \\d{1,2}, \\d{4})", Pattern.DOTALL).matcher(html);
        if (m.find()) {
            return m.group(1) != null ? m.group(1).trim() : "";
        }
        return "";
    }

    private static String formatPlayCategory(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Apps";
        String clean = raw.trim();
        if (clean.contains("_") || clean.equals(clean.toUpperCase(Locale.US))) {
            clean = clean.replace("GAME_", "Game ").replace("_", " ").toLowerCase(Locale.US);
            String[] words = clean.split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (String w : words) {
                if (w.isEmpty()) continue;
                if (sb.length() > 0) sb.append(' ');
                if ("and".equals(w)) sb.append("&");
                else sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
            return sb.length() > 0 ? sb.toString() : "Apps";
        }
        return clean;
    }

    /**
     * Fetches a rich live pool of Trending apps across BOTH App Store and Google Play
     * using parallel public RSS feeds + batch iTunes Lookup + concurrent Play Store hydration.
     */
    public static TrendingPoolResponse fetchTrendingAppsPool(String country) {
        return fetchTrendingAppsPool(country, 30);
    }

    /**
     * Fetches a full-featured live pool of Trending apps across BOTH App Store and Google Play
     * combining ASOSpy's live Radar & all 10 Growth Signal endpoints (with real growth_pct & daily installs)
     * plus Apple RSS feeds and concurrent Google Play discovery.
     */
    public static TrendingPoolResponse fetchTrendingAppsPool(String country, int growthPeriodDays) {
        TrendingPoolResponse response = new TrendingPoolResponse();
        String cc = (country == null || country.isEmpty()) ? "us" : country.toLowerCase(Locale.US);
        int apiPeriod = normalizeAsospyPeriod(growthPeriodDays);
        response.radarPeriodDays = apiPeriod;

        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            // 1. Fetch Apple RSS feeds in parallel (Top Free, New Apps, Top Grossing, Top Free Games)
            java.util.concurrent.Future<ChartResponse> topFreeFut = pool.submit(() -> fetchAppleTopCharts(cc, "top-free"));
            java.util.concurrent.Future<ChartResponse> newAppsFut = pool.submit(() -> fetchNewLaunches(cc, "newapplications", null));
            java.util.concurrent.Future<ChartResponse> grossingFut = pool.submit(() -> fetchAppleTopCharts(cc, "top-grossing"));
            java.util.concurrent.Future<ChartResponse> newGamesFut = pool.submit(() -> fetchNewLaunches(cc, "newapplications", "6014"));

            // 1.5 Fetch ASOSpy Radar global counts + all 10 live signal feeds (Both stores + iOS spotlight)
            java.util.concurrent.Future<AsospyRadarResult> radarFut = pool.submit(() -> fetchAsospyRadar(apiPeriod));

            String[] patternKeys = {
                "early-winner", "fast-mover", "fresh-launch", "new-this-month",
                "big-launch", "sustained-growth", "accelerating", "breakout", "comeback"
            };
            List<java.util.concurrent.Future<List<AppItem>>> asoSignalFutures = new ArrayList<>();
            for (String key : patternKeys) {
                asoSignalFutures.add(pool.submit(() ->
                    fetchAsospySignalFeed("https://api.asospy.dev/api/android/trending", "pattern", key, "both", apiPeriod)));
            }
            // Declining uses "view": "declining" on ASOSpy backend
            asoSignalFutures.add(pool.submit(() ->
                fetchAsospySignalFeed("https://api.asospy.dev/api/android/trending", "view", "declining", "both", apiPeriod)));

            // Dedicated App Store calls for key signals so iOS has dedicated ASOSpy-scored apps too
            String[] iosKeys = {"early-winner", "fast-mover", "fresh-launch", "big-launch", "breakout"};
            for (String key : iosKeys) {
                asoSignalFutures.add(pool.submit(() ->
                    fetchAsospySignalFeed("https://api.asospy.dev/api/ios/trending", "pattern", key, "ios", apiPeriod)));
            }
            asoSignalFutures.add(pool.submit(() ->
                fetchAsospySignalFeed("https://api.asospy.dev/api/ios/trending", "view", "declining", "ios", apiPeriod)));

            // 2. Discover Google Play package IDs in parallel from public Play pages
            java.util.concurrent.Future<Set<String>> playIdsFut = pool.submit(() -> discoverGooglePlayPackageIds(cc, 18));

            Map<String, Integer> bestRankByTrackId = new LinkedHashMap<>();
            Map<String, Integer> countByTrackId = new HashMap<>();
            Map<String, String> sourceTagByTrackId = new HashMap<>();

            ChartResponse[] rssFeeds = {
                safeGet(topFreeFut), safeGet(newAppsFut), safeGet(grossingFut), safeGet(newGamesFut)
            };
            for (int f = 0; f < rssFeeds.length; f++) {
                ChartResponse cr = rssFeeds[f];
                if (cr == null || !cr.isLive) continue;
                for (AppItem a : cr.apps) {
                    String tid = a.getTrackId();
                    if (tid == null || !tid.matches("\\d+")) continue;
                    countByTrackId.put(tid, countByTrackId.getOrDefault(tid, 0) + 1);
                    int r = a.getRankPosition() > 0 ? a.getRankPosition() : 50;
                    Integer prevR = bestRankByTrackId.get(tid);
                    if (prevR == null || r < prevR) {
                        bestRankByTrackId.put(tid, r);
                    }
                    if (!sourceTagByTrackId.containsKey(tid) || f == 1 || f == 3) {
                        sourceTagByTrackId.put(tid, a.getSourceTag());
                    }
                }
            }

            // Collect ASOSpy Radar global counts
            AsospyRadarResult radar = safeGet(radarFut);
            if (radar != null) {
                response.globalRadarTotal = radar.significantTotal;
                response.globalRadarCounts.putAll(radar.signalCounts);
            }

            // Merge ASOSpy live multi-signal trending items first
            Map<String, AppItem> asoById = new LinkedHashMap<>();
            for (java.util.concurrent.Future<List<AppItem>> fut : asoSignalFutures) {
                List<AppItem> list = safeGet(fut);
                if (list == null) continue;
                for (AppItem item : list) {
                    if (item == null || item.getId() == null || item.getId().isEmpty()) continue;
                    String keyId = item.getId().toLowerCase(Locale.US);
                    AppItem existing = asoById.get(keyId);
                    if (existing == null) {
                        asoById.put(keyId, item);
                    } else {
                        // Append additional matched signal pattern if seen across multiple signals
                        String newPat = item.getAsospyMatchedPattern();
                        String prevPat = existing.getAsospyMatchedPattern();
                        if (!newPat.isEmpty() && !prevPat.contains(newPat)) {
                            existing.setAsospyMatchedPattern(prevPat.isEmpty() ? newPat : (prevPat + "," + newPat));
                        }
                        if (!existing.hasAsospyGrowthPct() && item.hasAsospyGrowthPct()) {
                            existing.setAsospyGrowthPct(item.getAsospyGrowthPct());
                        }
                        if (existing.getDailyInstalls() <= 0 && item.getDailyInstalls() > 0) {
                            existing.setDailyInstalls(item.getDailyInstalls());
                        }
                        if (existing.getMinInstalls() <= 0 && item.getMinInstalls() > 0) {
                            existing.setMinInstalls(item.getMinInstalls());
                        }
                    }
                }
            }
            int asoAdded = 0;
            for (AppItem item : asoById.values()) {
                response.apps.add(item);
                response.appearanceCounts.put(item.getId(), 2);
                asoAdded++;
            }

            // 3. Batch hydrate all App Store IDs via iTunes Lookup (up to 75 per call)
            List<String> trackIds = new ArrayList<>(bestRankByTrackId.keySet());
            Map<String, AppItem> iosHydrated = new LinkedHashMap<>();
            for (int start = 0; start < trackIds.size(); start += 75) {
                int end = Math.min(trackIds.size(), start + 75);
                String joined = String.join(",", trackIds.subList(start, end));
                String lookupUrl = "https://itunes.apple.com/lookup?id=" + joined + "&country=" + cc;
                String jsonStr = HttpClient.get(lookupUrl, "application/json");
                if (jsonStr != null) {
                    try {
                        JSONObject root = new JSONObject(jsonStr);
                        JSONArray arr = root.optJSONArray("results");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject obj = arr.optJSONObject(i);
                                if (obj == null) continue;
                                String tid = String.valueOf(obj.optLong("trackId", 0));
                                int rank = bestRankByTrackId.getOrDefault(tid, 25);
                                AppItem hydrated = parseItunesJsonObject(obj, rank);
                                if (hydrated != null) {
                                    String tag = sourceTagByTrackId.get(tid);
                                    if (tag != null && !tag.isEmpty()) hydrated.setSourceTag(tag);
                                    if (!containsId(response.apps, hydrated.getId()) && !containsId(response.apps, tid)) {
                                        iosHydrated.put(hydrated.getId(), hydrated);
                                        response.appearanceCounts.put(hydrated.getId(), countByTrackId.getOrDefault(tid, 1));
                                    }
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            response.apps.addAll(iosHydrated.values());

            // 4. Hydrate discovered Google Play packages concurrently
            Set<String> playPkgs = safeGet(playIdsFut);
            if (playPkgs != null && !playPkgs.isEmpty()) {
                List<java.util.concurrent.Future<AppItem>> playFutures = new ArrayList<>();
                int rankIdx = 1;
                for (String pkg : playPkgs) {
                    final int assignedRank = rankIdx++;
                    playFutures.add(pool.submit(() -> {
                        AppItem playItem = fetchGooglePlayAppDetails(pkg, cc);
                        if (playItem != null) {
                            playItem.setRankPosition(assignedRank);
                        }
                        return playItem;
                    }));
                }
                for (java.util.concurrent.Future<AppItem> f : playFutures) {
                    AppItem playItem = safeGet(f);
                    if (playItem != null && !containsId(response.apps, playItem.getId())) {
                        response.apps.add(playItem);
                        response.appearanceCounts.put(playItem.getId(), 1);
                    }
                }
            }

            if (!response.apps.isEmpty()) {
                response.isLive = true;
                int iosCount = 0;
                int playCount = 0;
                for (AppItem a : response.apps) {
                    if (a.getStore() == StorePlatform.APP_STORE) iosCount++;
                    else playCount++;
                }
                response.statusMessage = "Live pool (" + cc.toUpperCase(Locale.US) + ", " + apiPeriod + "d): "
                    + iosCount + " App Store + " + playCount + " Play Store"
                    + (asoAdded > 0 ? " (" + asoAdded + " ASOSpy Radar)" : "");
            }
        } finally {
            pool.shutdownNow();
        }

        if (response.apps.isEmpty()) {
            List<AppItem> fallback = SeedCatalog.getFeaturedApps();
            for (int i = 0; i < fallback.size(); i++) {
                AppItem item = fallback.get(i);
                item.setRankPosition(i + 1);
                response.apps.add(item);
                response.appearanceCounts.put(item.getId(), 1);
            }
            response.isLive = false;
            response.statusMessage = "Offline fallback: showing cached apps";
        }
        return response;
    }

    private static int normalizeAsospyPeriod(int days) {
        if (days <= 7) return 7;
        if (days <= 14) return 14;
        if (days <= 30) return 30;
        if (days <= 60) return 60;
        return 90;
    }

    private static class AsospyRadarResult {
        long significantTotal = 0L;
        final Map<GrowthSignal, Long> signalCounts = new EnumMap<>(GrowthSignal.class);
    }

    private static AsospyRadarResult fetchAsospyRadar(int growthPeriodDays) {
        AsospyRadarResult res = new AsospyRadarResult();
        try {
            JSONObject payload = new JSONObject();
            payload.put("radar", true);
            payload.put("store", "both");
            payload.put("growth_period", growthPeriodDays);

            String body = HttpClient.postJson(
                "https://api.asospy.dev/api/android/trending",
                payload.toString(),
                "https://asospy.com",
                "https://asospy.com/"
            );
            if (body == null || body.isEmpty()) return res;
            JSONObject root = new JSONObject(body);
            res.significantTotal = root.optLong("significant_total", 0L);
            JSONArray patterns = root.optJSONArray("patterns");
            if (patterns != null) {
                for (int i = 0; i < patterns.length(); i++) {
                    JSONObject p = patterns.optJSONObject(i);
                    if (p == null) continue;
                    GrowthSignal sig = mapAsospyPatternKey(p.optString("key", ""));
                    long count = p.optLong("count", 0L);
                    if (sig != null && count > 0) {
                        res.signalCounts.put(sig, count);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return res;
    }

    public static GrowthSignal mapAsospyPatternKey(String key) {
        if (key == null) return null;
        switch (key.trim().toLowerCase(Locale.US)) {
            case "early-winner": return GrowthSignal.EARLY_WINNER;
            case "fast-mover": return GrowthSignal.FAST_MOVER;
            case "fresh-launch": return GrowthSignal.FRESH_LAUNCH;
            case "new-this-month": return GrowthSignal.NEW_THIS_MONTH;
            case "big-launch": return GrowthSignal.BIG_LAUNCH;
            case "sustained-growth": return GrowthSignal.SUSTAINED_GROWTH;
            case "accelerating": return GrowthSignal.ACCELERATING;
            case "breakout": return GrowthSignal.BREAKOUT;
            case "comeback": return GrowthSignal.COMEBACK;
            case "declining": return GrowthSignal.DECLINING;
            default: return null;
        }
    }

    private static Set<String> discoverGooglePlayPackageIds(String cc, int maxCount) {
        Set<String> pkgs = new LinkedHashSet<>();
        String[] urls = {
            "https://play.google.com/store/apps/top?hl=en&gl=" + cc,
            "https://play.google.com/store/apps?hl=en&gl=" + cc,
            "https://play.google.com/store/search?q=new+popular+apps&c=apps&hl=en&gl=" + cc
        };
        Pattern p = Pattern.compile("/store/apps/details\\?id=([a-zA-Z0-9._]+)");
        for (String url : urls) {
            if (pkgs.size() >= maxCount) break;
            String html = HttpClient.get(url, "text/html");
            if (html == null || html.isEmpty()) continue;
            Matcher m = p.matcher(html);
            while (m.find() && pkgs.size() < maxCount) {
                String id = m.group(1);
                if (id != null && id.contains(".")) {
                    pkgs.add(id);
                }
            }
        }
        return pkgs;
    }

    /**
     * Fetches live public collection items directly from ASOSpy's website backend
     * (POST https://api.asospy.dev/api/collections).
     * Note: Without a paid subscription, ASOSpy returns 3 rows per request (per_page = 3),
     * so we batch multiple offsets concurrently and allow Load More pagination.
     */
    public static CollectionPageResponse fetchAsospyCollection(String slugParam, int startOffset, int pagesToFetch) {
        CollectionPageResponse response = new CollectionPageResponse();
        if (slugParam == null || slugParam.trim().isEmpty()) {
            response.statusMessage = "Invalid collection slug.";
            return response;
        }
        int safePages = Math.max(1, Math.min(pagesToFetch, 6));
        int safeStart = Math.max(0, startOffset);

        try {
            // Fetch first page to discover total_results & per_page (guest per_page is typically 3)
            String firstBody = HttpClient.postJson(
                "https://api.asospy.dev/api/collections",
                "{\"param\":\"" + slugParam.trim() + "\",\"limit\":100,\"offset\":" + safeStart + "}",
                "https://asospy.com",
                "https://asospy.com/"
            );
            if (firstBody == null || firstBody.isEmpty()) {
                response.statusMessage = "Could not reach api.asospy.dev right now.";
                return response;
            }

            JSONObject firstRoot = new JSONObject(firstBody);
            JSONObject firstRes = firstRoot.optJSONObject("results");
            if (firstRes == null) {
                response.statusMessage = firstRoot.optString("message", "No results from ASOSpy.");
                return response;
            }

            String platform = firstRes.optString("platform", slugParam.endsWith("-ios") ? "ios" : "android");
            response.platform = platform;
            response.title = firstRes.optString("title", slugParam);
            JSONObject pag = firstRes.optJSONObject("pagination");
            int perPage = pag != null ? Math.max(1, pag.optInt("per_page", 3)) : 3;
            int totalResults = pag != null ? pag.optInt("total_results", 0) : 0;
            response.perPage = perPage;
            response.totalResults = totalResults;

            List<AppItem> firstApps = parseAsospyAppsArray(firstRes.optJSONArray("apps"), platform, safeStart, "ASOSpy Live");
            response.apps.addAll(firstApps);
            int fetchedCount = firstApps.size();

            // Fetch subsequent guest pages in parallel if more exist
            int extraPages = safePages - 1;
            if (extraPages > 0 && (safeStart + perPage) < totalResults && !firstApps.isEmpty()) {
                java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(3);
                try {
                    List<java.util.concurrent.Future<List<AppItem>>> futures = new ArrayList<>();
                    for (int p = 1; p <= extraPages; p++) {
                        final int pageOffset = safeStart + (p * perPage);
                        if (pageOffset >= totalResults) break;
                        futures.add(pool.submit(() -> {
                            String body = HttpClient.postJson(
                                "https://api.asospy.dev/api/collections",
                                "{\"param\":\"" + slugParam.trim() + "\",\"limit\":100,\"offset\":" + pageOffset + "}",
                                "https://asospy.com",
                                "https://asospy.com/"
                            );
                            if (body == null) return null;
                            JSONObject root = new JSONObject(body);
                            JSONObject resObj = root.optJSONObject("results");
                            if (resObj == null) return null;
                            return parseAsospyAppsArray(resObj.optJSONArray("apps"), platform, pageOffset, "ASOSpy Live");
                        }));
                    }
                    for (java.util.concurrent.Future<List<AppItem>> f : futures) {
                        List<AppItem> pageApps = safeGet(f);
                        if (pageApps != null && !pageApps.isEmpty()) {
                            for (AppItem a : pageApps) {
                                if (!containsId(response.apps, a.getId())) {
                                    response.apps.add(a);
                                }
                            }
                            fetchedCount += pageApps.size();
                        }
                    }
                } finally {
                    pool.shutdownNow();
                }
            }

            response.nextOffset = safeStart + fetchedCount;
            response.hasMore = response.nextOffset < totalResults && fetchedCount > 0;
            response.isLive = true;
            String platLabel = "ios".equalsIgnoreCase(platform) ? "App Store" : "Play Store";
            response.statusMessage = "Live from asospy.com (" + platLabel + "): loaded "
                + response.nextOffset + " of " + totalResults + " apps (guest batch: 3/req)";
        } catch (Exception e) {
            response.statusMessage = "Error parsing ASOSpy collection response.";
        }
        return response;
    }

    public static RemovalStatsSummary fetchAsospyRemovalStats() {
        RemovalStatsSummary summary = new RemovalStatsSummary();
        try {
            String jsonStr = HttpClient.getWithOrigin(
                "https://api.asospy.dev/api/stats/app-removal",
                "https://asospy.com",
                "https://asospy.com/"
            );
            if (jsonStr == null || jsonStr.isEmpty()) return summary;
            JSONObject root = new JSONObject(jsonStr);
            JSONObject matrics = root.optJSONObject("matrics");
            if (matrics == null) return summary;
            JSONObject s = matrics.optJSONObject("summary");
            if (s != null) {
                summary.totalRemoved = s.optLong("total_removed", 0);
                summary.appsRemoved = s.optLong("apps_removed", 0);
                summary.gamesRemoved = s.optLong("games_removed", 0);
                summary.freeRemoved = s.optLong("free_removed", 0);
                summary.paidRemoved = s.optLong("paid_removed", 0);
                summary.totalActive = s.optLong("total_active", 0);
                summary.updatedAt = matrics.optString("updated_at", "");
                summary.isLive = summary.totalRemoved > 0;
            }
        } catch (Exception ignored) {
        }
        return summary;
    }

    private static List<AppItem> fetchAsospySignalFeed(
        String url,
        String filterKey,
        String filterValue,
        String storeParam,
        int growthPeriodDays
    ) {
        List<AppItem> list = new ArrayList<>();
        try {
            JSONObject payload = new JSONObject();
            payload.put(filterKey, filterValue);
            payload.put("store", storeParam);
            payload.put("growth_period", growthPeriodDays);
            if ("declining".equalsIgnoreCase(filterValue)) {
                payload.put("sort_by", "growth");
                payload.put("sort_order", "asc");
            }
            String body = HttpClient.postJson(
                url,
                payload.toString(),
                "https://asospy.com",
                "https://asospy.com/"
            );
            if (body == null || body.isEmpty()) return list;
            JSONObject root = new JSONObject(body);
            list.addAll(parseAsospyAppsArray(root.optJSONArray("apps"), storeParam, 0, "ASOSpy Radar"));
            for (AppItem item : list) {
                item.setAsospyMatchedPattern(filterValue);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static List<AppItem> parseAsospyAppsArray(JSONArray arr, String defaultPlatform, int offsetBase, String sourceTag) {
        List<AppItem> items = new ArrayList<>();
        if (arr == null) return items;

        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            String title = obj.optString("title", "").trim();
            String appId = obj.optString("app_id", "").trim();
            if (title.isEmpty() && appId.isEmpty()) continue;

            boolean isIos;
            String explicitPlat = obj.optString("platform", "");
            if ("ios".equalsIgnoreCase(explicitPlat)) {
                isIos = true;
            } else if ("android".equalsIgnoreCase(explicitPlat)) {
                isIos = false;
            } else if ("both".equalsIgnoreCase(defaultPlatform)) {
                isIos = appId.matches("\\d{6,12}");
            } else {
                isIos = "ios".equalsIgnoreCase(defaultPlatform);
            }

            AppItem item = new AppItem();
            item.setId(appId);
            if (isIos && appId.matches("\\d+")) {
                item.setTrackId(appId);
                item.setStoreUrl("https://apps.apple.com/app/id" + appId);
            } else if (!appId.isEmpty()) {
                item.setStoreUrl("https://play.google.com/store/apps/details?id=" + appId);
            }
            item.setTitle(title.isEmpty() ? appId : title);
            item.setDeveloper(obj.optString("developer", "Publisher"));
            item.setStore(isIos ? StorePlatform.APP_STORE : StorePlatform.GOOGLE_PLAY);
            item.setIconUrl(obj.optString("icon", ""));
            item.setRankPosition(offsetBase + i + 1);
            item.setSourceTag(sourceTag);
            item.setAccentColor(isIos ? 0xFF7635DC : 0xFF00A76F);

            String category = obj.optString("category", "");
            if (category.isEmpty()) {
                JSONArray cats = obj.optJSONArray("categories");
                if (cats != null && cats.length() > 0) {
                    category = cats.optString(0, "Apps");
                }
            }
            item.setCategory(mapAsospyCategory(category));

            boolean free = obj.optBoolean("free", true);
            double price = obj.optDouble("price", 0.0);
            item.setFree(free || price <= 0.001);
            item.setPriceLabel(item.isFree() ? "Free" : "$" + String.format(Locale.US, "%.2f", price));

            double rawRating = obj.optDouble("rating", 0.0);
            if (rawRating > 5.0) {
                item.setRating(0.0);
            } else {
                item.setRating(rawRating);
            }
            item.setReviewCount(obj.optLong("review", 0L));

            long minInstalls = obj.optLong("minInstalls", 0L);
            if (minInstalls <= 0L) {
                minInstalls = obj.optLong("installs", 0L);
            }
            long dailyInstalls = obj.optLong("daily_installs", 0L);
            long lastMonthInstalls = obj.optLong("last_month_installs", 0L);
            long lastMonthRevenue = obj.isNull("last_month_revenue") ? -1L : obj.optLong("last_month_revenue", -1L);
            item.setMinInstalls(minInstalls);
            item.setDailyInstalls(dailyInstalls);
            item.setLastMonthInstalls(lastMonthInstalls);
            item.setLastMonthRevenue(lastMonthRevenue);

            if (!obj.isNull("growth_pct")) {
                double gPct = obj.optDouble("growth_pct", Double.NaN);
                if (!Double.isNaN(gPct)) {
                    item.setAsospyGrowthPct(gPct);
                }
            }

            int available = obj.optInt("available", 1);
            long removedSec = obj.optLong("removed_at", 0L);
            item.setRemovedFromStore(available == 0 || removedSec > 0);
            item.setRemovedAtMillis(removedSec > 0 ? removedSec * 1000L : 0L);

            item.setReleaseDate(parseFlexibleDate(obj, "released"));
            item.setUpdatedDate(parseFlexibleDate(obj, "updated"));

            StringBuilder stats = new StringBuilder();
            if (minInstalls > 0) {
                stats.append(com.example.util.FormatUtils.formatCompactNumber(minInstalls)).append(" inst");
            }
            if (dailyInstalls > 0) {
                if (stats.length() > 0) stats.append(" • ");
                stats.append("+").append(com.example.util.FormatUtils.formatCompactNumber(dailyInstalls)).append("/day");
            } else if (lastMonthInstalls > 0 && minInstalls <= 0) {
                stats.append(com.example.util.FormatUtils.formatCompactNumber(lastMonthInstalls)).append(" L.Mo");
            }
            if (item.isRemovedFromStore()) {
                if (stats.length() > 0) stats.append(" • ");
                stats.append("REMOVED");
            }
            item.setExtraStatsSummary(stats.toString());
            items.add(item);
        }
        return items;
    }

    private static String parseFlexibleDate(JSONObject obj, String key) {
        if (obj == null || obj.isNull(key)) return "";
        Object val = obj.opt(key);
        if (val instanceof Number) {
            long num = ((Number) val).longValue();
            if (num <= 0) return "";
            long ms = num < 10_000_000_000L ? num * 1000L : num;
            return new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date(ms));
        }
        String s = String.valueOf(val).trim();
        return "null".equalsIgnoreCase(s) ? "" : s;
    }

    private static String mapAsospyCategory(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Apps";
        String clean = raw.trim();
        switch (clean) {
            case "6000": return "Business";
            case "6001": return "Weather";
            case "6002": return "Utilities";
            case "6003": return "Travel";
            case "6004": return "Sports";
            case "6005": return "Social Networking";
            case "6006": return "Reference";
            case "6007": return "Productivity";
            case "6008": return "Photo & Video";
            case "6009": return "News";
            case "6010": return "Navigation";
            case "6011": return "Music";
            case "6012": return "Lifestyle";
            case "6013": return "Health & Fitness";
            case "6014": return "Games";
            case "6015": return "Finance";
            case "6016": return "Entertainment";
            case "6017": return "Education";
            case "6018": return "Books";
            case "6020": return "Medical";
            case "6023": return "Food & Drink";
            case "6024": return "Shopping";
            case "6026": return "Developer Tools";
            case "6027": return "Graphics & Design";
            default: return formatPlayCategory(clean);
        }
    }

    private static <T> T safeGet(java.util.concurrent.Future<T> future) {
        try {
            return future.get();
        } catch (Exception e) {
            return null;
        }
    }
}
