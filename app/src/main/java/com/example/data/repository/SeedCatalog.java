package com.example.data.repository;

import com.example.model.AppItem;
import com.example.model.PopularListCategory;
import com.example.model.PublicSourceInfo;
import com.example.model.StorePlatform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class SeedCatalog {
    private SeedCatalog() {}

    public static List<PublicSourceInfo> getPublicSources() {
        List<PublicSourceInfo> list = new ArrayList<>();
        list.add(new PublicSourceInfo(
            "Apple New Launches & Top Charts RSS",
            "itunes.apple.com/{cc}/rss/newapplications/limit=25/json",
            "Live official Apple RSS feeds for New Launches, New Free, New Paid, Top Free, Top Paid, and Top Grossing apps.",
            "FREE LIVE FEEDS"
        ));
        list.add(new PublicSourceInfo(
            "Apple iTunes Search & Lookup API",
            "itunes.apple.com/search & /lookup",
            "Official free JSON endpoint for live App Store ratings, reviews, versions, release notes, sizes, languages, and icons.",
            "FREE LIVE JSON"
        ));
        list.add(new PublicSourceInfo(
            "Google Play Public Store Parser",
            "play.google.com/store/apps/details & /search",
            "Extracts live Play Store titles, developers, ratings, review counts, icons, and verifies Live vs Removed (HTTP 404) status.",
            "FREE WEB PARSE"
        ));
        list.add(new PublicSourceInfo(
            "Real Watchlist Diff & App Alerts",
            "Local Room Snapshots + Live Store Comparison",
            "Re-fetches tracked Watchlist apps live to detect real Title Changed, Version Updated, Price Changed, and Removed events.",
            "REAL DIFF ENGINE"
        ));
        list.add(new PublicSourceInfo(
            "Live App-Ads.txt Inspector",
            "https://{developerDomain}/app-ads.txt",
            "Fetches and parses public app-ads.txt files to inspect authorized ad networks (DIRECT vs RESELLER) without paid keys.",
            "FREE LIVE PARSE"
        ));
        list.add(new PublicSourceInfo(
            "ASOSpy Public Search Index & Keyword Suggest",
            "asospy.com/.well-known/search + suggestqueries.google.com",
            "Queries ASOSpy's open search API plus Google Suggest autocomplete, difficulty scoring, and on-device 30/80/4000 ASO audit.",
            "FREE PUBLIC API"
        ));
        return list;
    }

    public static List<AppItem> getFeaturedApps() {
        List<AppItem> list = new ArrayList<>();

        AppItem hd = new AppItem();
        hd.setId("com.hdscreen.casttv");
        hd.setTitle("HDScreen - Cast To TV");
        hd.setDeveloper("HDScreen Studio");
        hd.setStore(StorePlatform.GOOGLE_PLAY);
        hd.setCategory("Tools");
        hd.setIconUrl("https://play-lh.googleusercontent.com/HZ2VawUDiVtX_Ovg2-dnbg5hDZ-7f9q4ggtqrJLyYFCXlgACFYCPULJ4GVddKKJ1rUcO50O1vpc9toSPkqTG=h96.png");
        hd.setRating(4.6);
        hd.setReviewCount(48200);
        hd.setPriceLabel("Free");
        hd.setFree(true);
        hd.setVersion("3.8.2");
        hd.setSizeBytes(25_794_969L);
        hd.setUpdatedDate("2026-11-12");
        hd.setLanguagesCount(28);
        hd.setShortDescription("Fast wireless screen mirroring and HD media casting to Chromecast, Roku, Fire TV, and Smart TVs.");
        hd.setDescription("HDScreen - Cast To TV helps you mirror your Android screen and cast local videos, photos, and web media directly to Chromecast, Roku, Fire TV, and Smart TVs in crisp HD without cables.");
        hd.setTopKeywords(Arrays.asList("cast to tv", "screen mirroring", "smart tv cast", "hd screen"));
        hd.setStoreUrl("https://play.google.com/store/apps/details?id=com.hdscreen.casttv");
        hd.setSourceTag("ASOSpy Snapshot");
        hd.setAccentColor(0xFF00B8D9);
        list.add(hd);

        AppItem purgu = new AppItem();
        purgu.setId("com.archetype.lytic.purification");
        purgu.setTitle("PurGu Clean: Storage Manager");
        purgu.setDeveloper("Archetype Lytic");
        purgu.setStore(StorePlatform.GOOGLE_PLAY);
        purgu.setCategory("Tools");
        purgu.setRating(4.5);
        purgu.setReviewCount(31900);
        purgu.setPriceLabel("Free");
        purgu.setFree(true);
        purgu.setVersion("2.4.1");
        purgu.setSizeBytes(19_084_083L);
        purgu.setUpdatedDate("2026-11-16");
        purgu.setLanguagesCount(22);
        purgu.setShortDescription("Smart storage analyzer, duplicate file finder, and large media cleaner for Android devices.");
        purgu.setDescription("PurGu Clean: Storage Manager scans large videos, duplicate photos, and cached files so you can reclaim storage safely and keep your device organized.");
        purgu.setTopKeywords(Arrays.asList("storage manager", "phone cleaner", "duplicate photos", "free up space"));
        purgu.setStoreUrl("https://play.google.com/store/apps/details?id=com.archetype.lytic.purification");
        purgu.setSourceTag("ASOSpy Snapshot");
        purgu.setAccentColor(0xFF22C55E);
        list.add(purgu);

        AppItem sandy = new AppItem();
        sandy.setId("color.queue.shooter");
        sandy.setTitle("Sandy Bus: Masterpiece");
        sandy.setDeveloper("Color Queue Games");
        sandy.setStore(StorePlatform.GOOGLE_PLAY);
        sandy.setCategory("Puzzle");
        sandy.setRating(4.7);
        sandy.setReviewCount(67400);
        sandy.setPriceLabel("Free");
        sandy.setFree(true);
        sandy.setVersion("1.14.0");
        sandy.setSizeBytes(80_111_206L);
        sandy.setUpdatedDate("2026-11-18");
        sandy.setLanguagesCount(19);
        sandy.setShortDescription("Color-queue puzzle adventure where every sorted passenger reveals a vibrant sand masterpiece.");
        sandy.setDescription("Sort passengers by color, clear the queue, and unlock vibrant sand art levels in Sandy Bus: Masterpiece.");
        sandy.setTopKeywords(Arrays.asList("bus puzzle", "color sort", "sandy bus", "traffic puzzle"));
        sandy.setStoreUrl("https://play.google.com/store/apps/details?id=color.queue.shooter");
        sandy.setSourceTag("ASOSpy Snapshot");
        sandy.setAccentColor(0xFFFFAB00);
        list.add(sandy);

        AppItem spotify = new AppItem();
        spotify.setId("com.spotify.music");
        spotify.setTrackId("324684580");
        spotify.setTitle("Spotify: Music and Podcasts");
        spotify.setDeveloper("Spotify AB");
        spotify.setStore(StorePlatform.APP_STORE);
        spotify.setCategory("Music");
        spotify.setIconUrl("https://cdn.asospy.dev/assets/icons/apps/mobile/spotify.webp");
        spotify.setRating(4.8);
        spotify.setReviewCount(31200000);
        spotify.setPriceLabel("Free");
        spotify.setFree(true);
        spotify.setVersion("9.0.14");
        spotify.setSizeBytes(165_000_000L);
        spotify.setUpdatedDate("2026-11-17");
        spotify.setLanguagesCount(62);
        spotify.setDeveloperWebsite("https://www.spotify.com");
        spotify.setShortDescription("Stream millions of songs, curated playlists, and original podcasts.");
        spotify.setDescription("Play millions of songs and podcasts for free. Listen to music and podcasts you love and discover new albums, playlists, and audiobooks.");
        spotify.setTopKeywords(Arrays.asList("music", "podcasts", "offline music", "spotify"));
        spotify.setStoreUrl("https://apps.apple.com/app/id324684580");
        spotify.setSourceTag("Featured");
        spotify.setAccentColor(0xFF1DB954);
        list.add(spotify);

        AppItem subway = new AppItem();
        subway.setId("com.kiloo.subwaysurf");
        subway.setTrackId("512939461");
        subway.setTitle("Subway Surfers");
        subway.setDeveloper("SYBO Games");
        subway.setStore(StorePlatform.GOOGLE_PLAY);
        subway.setCategory("Arcade");
        subway.setIconUrl("https://cdn.asospy.dev/assets/icons/apps/mobile/subWay.webp");
        subway.setRating(4.6);
        subway.setReviewCount(42100000);
        subway.setPriceLabel("Free");
        subway.setFree(true);
        subway.setVersion("3.40.1");
        subway.setSizeBytes(155_000_000L);
        subway.setUpdatedDate("2026-11-14");
        subway.setLanguagesCount(34);
        subway.setDeveloperWebsite("https://sybogames.com");
        subway.setShortDescription("Dash as fast as you can and dodge the oncoming trains.");
        subway.setDescription("Help Jake, Tricky & Fresh escape from the grumpy Inspector and his dog in this endless runner arcade classic.");
        subway.setTopKeywords(Arrays.asList("endless runner", "subway surfers", "arcade game", "dash"));
        subway.setStoreUrl("https://play.google.com/store/apps/details?id=com.kiloo.subwaysurf");
        subway.setSourceTag("Featured");
        subway.setAccentColor(0xFFFF5630);
        list.add(subway);

        AppItem uber = new AppItem();
        uber.setId("com.ubercab");
        uber.setTrackId("368677368");
        uber.setTitle("Uber - Request a ride");
        uber.setDeveloper("Uber Technologies, Inc.");
        uber.setStore(StorePlatform.APP_STORE);
        uber.setCategory("Travel");
        uber.setIconUrl("https://cdn.asospy.dev/assets/icons/apps/mobile/uber.webp");
        uber.setRating(4.8);
        uber.setReviewCount(12800000);
        uber.setPriceLabel("Free");
        uber.setFree(true);
        uber.setVersion("4.560.10002");
        uber.setSizeBytes(198_000_000L);
        uber.setUpdatedDate("2026-11-15");
        uber.setLanguagesCount(48);
        uber.setDeveloperWebsite("https://www.uber.com");
        uber.setShortDescription("Request reliable rides in minutes and track drivers in real time.");
        uber.setDescription("We are committed to your safety at Uber. Request a ride on-demand or schedule ahead for airport pickups and city trips.");
        uber.setTopKeywords(Arrays.asList("rideshare", "taxi", "uber", "airport ride"));
        uber.setStoreUrl("https://apps.apple.com/app/id368677368");
        uber.setSourceTag("Featured");
        uber.setAccentColor(0xFF7635DC);
        list.add(uber);

        return list;
    }

    public static List<String> getWhatsNewList() {
        return Arrays.asList(
            "Live ASOSpy Lists (72 Collections): Popular Apps Removed, Removed Apps/Games, Upcoming Pre-Orders & Title Changes",
            "Live Installs & Velocity: Displays ASOSpy Min Installs, Daily Installs, L.Month Installs & Removed timestamps",
            "Global Removal Stats: Live totals from api.asospy.dev/api/stats/app-removal (369K+ removed apps tracked)",
            "Apple & Play Store Direct Lookup + Watchlist Diff Alerts + Live App-Ads.txt Inspector",
            "Guest Limits Shown Honestly: Collections paginate 3/req (batched to 15/tap + Load More); Trending shows top 3/tab"
        );
    }

    public static List<PopularListCategory> getPopularListCategories() {
        List<PopularListCategory> list = new ArrayList<>();

        // 1. Live Removed & Popular Removed Collections (Play Store & App Store)
        list.add(new PopularListCategory(
            "Popular Apps Removed (App Store)",
            "Live asospy.com/list/popular-apps-removed-ios • 103 apps (Installs, Daily Installs, Removed date)",
            "us", "POPULAR_APPS_REMOVED_IOS", "popular-apps-removed-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Popular Apps Removed (Play Store)",
            "Live asospy.com/list/popular-apps-removed • 103 Google Play apps",
            "us", "POPULAR_APPS_REMOVED", "popular-apps-removed", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Popular Games Removed (Play Store)",
            "Live asospy.com/list/popular-games-removed • 103 removed games",
            "us", "POPULAR_GAMES_REMOVED", "popular-games-removed", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Popular Games Removed (App Store)",
            "Live asospy.com/list/popular-games-removed-ios • 94 removed iOS games",
            "us", "POPULAR_GAMES_REMOVED_IOS", "popular-games-removed-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Removed Apps (Play Store)",
            "Live asospy.com/list/removed-apps • 103 recently removed apps",
            "us", "REMOVED_APPS", "removed-apps", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Removed Apps (App Store)",
            "Live asospy.com/list/removed-apps-ios • 103 recently removed iOS apps",
            "us", "REMOVED_APPS_IOS", "removed-apps-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Removed Games (Play Store)",
            "Live asospy.com/list/removed-games • 103 recently removed Play games",
            "us", "REMOVED_GAMES", "removed-games", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Removed Games (App Store)",
            "Live asospy.com/list/removed-games-ios • 103 recently removed iOS games",
            "us", "REMOVED_GAMES_IOS", "removed-games-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));

        // 2. Live Newly Released Apps & Games (Play Store & App Store)
        list.add(new PopularListCategory(
            "Newly Released Apps (Play Store)",
            "Live asospy.com/list/newly-released-apps • 10,000 newest Play apps",
            "us", "NEW_APPS", "newly-released-apps", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Newly Released Apps (App Store)",
            "Live asospy.com/list/newly-released-apps-ios • 10,000 newest iOS apps",
            "us", "NEW_APPS_IOS", "newly-released-apps-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Newly Released Games (Play Store)",
            "Live asospy.com/list/newly-released-games • 10,000 newest Play games",
            "us", "NEW_GAMES", "newly-released-games", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Newly Released Games (App Store)",
            "Live asospy.com/list/newly-released-games-ios • 10,000 newest iOS games",
            "us", "NEW_GAMES_IOS", "newly-released-games-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));

        // 3. Live Upcoming Apps & Games (Pre-Registration & Pre-Order)
        list.add(new PopularListCategory(
            "Upcoming Apps (Play Pre-Registration)",
            "Live asospy.com/list/pre-registration • 122 upcoming Play apps",
            "us", "UPCOMING_APPS", "pre-registration", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Upcoming Apps (App Store Pre-Order)",
            "Live asospy.com/list/pre-order • 41 upcoming iOS apps",
            "us", "UPCOMING_APPS_IOS", "pre-order", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Upcoming Games (Play Pre-Registration)",
            "Live asospy.com/list/pre-registration-games • 183 upcoming Play games",
            "us", "UPCOMING_GAMES", "pre-registration-games", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Upcoming Games (App Store Pre-Order)",
            "Live asospy.com/list/pre-order-games • 99 upcoming iOS games",
            "us", "UPCOMING_GAMES_IOS", "pre-order-games", PopularListCategory.Mode.ASOSPY_COLLECTION, true));

        // 4. Live Metadata Change Collections on ASOSpy
        list.add(new PopularListCategory(
            "Title Changes (Play Store)",
            "Live asospy.com/list/title-changes • Recent app title changes",
            "us", "TITLE_CHANGED", "title-changes", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Title Changes (App Store)",
            "Live asospy.com/list/title-changes-ios • Recent iOS title changes",
            "us", "TITLE_CHANGED_IOS", "title-changes-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "App Transfers (Play Store)",
            "Live asospy.com/list/app-transfers • Recent publisher transfers",
            "us", "APP_TRANSFER", "app-transfers", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "App Transfers (App Store)",
            "Live asospy.com/list/app-transfers-ios • Recent iOS publisher transfers",
            "us", "APP_TRANSFER_IOS", "app-transfers-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Republished (Play Store)",
            "Live asospy.com/list/republished • Recently restored Play apps",
            "us", "REPUBLISHED", "republished", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Republished (App Store)",
            "Live asospy.com/list/republished-ios • Recently restored iOS apps",
            "us", "REPUBLISHED_IOS", "republished-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Icon Changes (Play Store)",
            "Live asospy.com/list/icon-changes • Recent Play icon updates",
            "us", "ICON_CHANGED", "icon-changes", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Icon Changes (App Store)",
            "Live asospy.com/list/icon-changes-ios • Recent iOS icon updates",
            "us", "ICON_CHANGED_IOS", "icon-changes-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Category Changes (Play Store)",
            "Live asospy.com/list/category-changes • Recent Play category shifts",
            "us", "CATEGORY_CHANGED", "category-changes", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Category Changes (App Store)",
            "Live asospy.com/list/category-changes-ios • Recent iOS category shifts",
            "us", "CATEGORY_CHANGED_IOS", "category-changes-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Content Rating Changes (Play Store)",
            "Live asospy.com/list/content-rating-changes • Recent age rating changes",
            "us", "CONTENT_RATING_CHANGED", "content-rating-changes", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        list.add(new PopularListCategory(
            "Content Rating Changes (App Store)",
            "Live asospy.com/list/content-rating-changes-ios • Recent iOS rating changes",
            "us", "CONTENT_RATING_CHANGED_IOS", "content-rating-changes-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));

        // 5. All 11 Country-Only Collections (Play Store & App Store)
        String[][] countries = {
            {"US", "us"},
            {"China", "cn"},
            {"Japan", "jp"},
            {"South Korea", "kr"},
            {"UK", "gb"},
            {"Germany", "de"},
            {"France", "fr"},
            {"India", "in"},
            {"Brazil", "br"},
            {"Indonesia", "id"},
            {"Canada", "ca"}
        };
        for (String[] c : countries) {
            String name = c[0];
            String cc = c[1];
            list.add(new PopularListCategory(
                name + "-Only Released Apps (Play)",
                "Live asospy.com/list/" + cc + "-only-apps",
                cc, "COUNTRY_APPS", cc + "-only-apps", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
            list.add(new PopularListCategory(
                name + "-Only Released Apps (iOS)",
                "Live asospy.com/list/" + cc + "-only-apps-ios",
                cc, "COUNTRY_APPS_IOS", cc + "-only-apps-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
            list.add(new PopularListCategory(
                name + "-Only Released Games (Play)",
                "Live asospy.com/list/" + cc + "-only-games",
                cc, "COUNTRY_GAMES", cc + "-only-games", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
            list.add(new PopularListCategory(
                name + "-Only Released Games (iOS)",
                "Live asospy.com/list/" + cc + "-only-games-ios",
                cc, "COUNTRY_GAMES_IOS", cc + "-only-games-ios", PopularListCategory.Mode.ASOSPY_COLLECTION, true));
        }

        // 6. Local Watchlist Scanner Shortcut
        list.add(new PopularListCategory(
            "Local Watchlist Diff Alerts",
            "Scan your saved Watchlist apps for real Title, Version, Price & 404 Removal diffs",
            "", "WATCHLIST_SCAN", PopularListCategory.Mode.WATCHLIST_DIFF_ALERT, true));

        return list;
    }
}
