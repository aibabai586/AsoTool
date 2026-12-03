package com.example.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class AppItem implements Serializable {
    private String id;
    private String trackId;
    private String title;
    private String developer;
    private StorePlatform store;
    private String category;
    private String iconUrl;
    private double rating;
    private long reviewCount;
    private String priceLabel;
    private boolean isFree;
    private String version;
    private long sizeBytes;
    private String releaseDate;
    private String updatedDate;
    private String description;
    private String shortDescription;
    private String storeUrl;
    private int rankPosition;
    private int languagesCount;
    private String languagesSummary;
    private List<String> topKeywords = new ArrayList<>();
    private List<String> screenshots = new ArrayList<>();
    private String sourceTag;
    private int accentColor;
    private String developerWebsite;
    private String releaseNotes;
    private String contentRating;
    private long currentVersionReviewCount;
    private long minInstalls;
    private long dailyInstalls;
    private long lastMonthInstalls;
    private long lastMonthRevenue = -1L;
    private boolean removedFromStore;
    private long removedAtMillis;
    private String extraStatsSummary;
    private double asospyGrowthPct;
    private boolean hasAsospyGrowthPct;
    private String asospyMatchedPattern;

    public AppItem() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTrackId() { return trackId; }
    public void setTrackId(String trackId) { this.trackId = trackId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDeveloper() { return developer; }
    public void setDeveloper(String developer) { this.developer = developer; }

    public StorePlatform getStore() { return store != null ? store : StorePlatform.GOOGLE_PLAY; }
    public void setStore(StorePlatform store) { this.store = store; }

    public String getCategory() { return category != null && !category.isEmpty() ? category : "Apps"; }
    public void setCategory(String category) { this.category = category; }

    public String getIconUrl() { return iconUrl != null ? iconUrl : ""; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public long getReviewCount() { return reviewCount; }
    public void setReviewCount(long reviewCount) { this.reviewCount = reviewCount; }

    public String getPriceLabel() { return priceLabel != null && !priceLabel.isEmpty() ? priceLabel : "Free"; }
    public void setPriceLabel(String priceLabel) { this.priceLabel = priceLabel; }

    public boolean isFree() { return isFree; }
    public void setFree(boolean free) { isFree = free; }

    public String getVersion() { return version != null && !version.isEmpty() ? version : "Live"; }
    public void setVersion(String version) { this.version = version; }

    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }

    public String getReleaseDate() { return releaseDate != null ? releaseDate : ""; }
    public void setReleaseDate(String releaseDate) { this.releaseDate = releaseDate; }

    public String getUpdatedDate() { return updatedDate != null ? updatedDate : ""; }
    public void setUpdatedDate(String updatedDate) { this.updatedDate = updatedDate; }

    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }

    public String getShortDescription() { return shortDescription != null ? shortDescription : ""; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }

    public String getStoreUrl() { return storeUrl != null ? storeUrl : ""; }
    public void setStoreUrl(String storeUrl) { this.storeUrl = storeUrl; }

    public int getRankPosition() { return rankPosition; }
    public void setRankPosition(int rankPosition) { this.rankPosition = rankPosition; }

    public int getLanguagesCount() { return languagesCount; }
    public void setLanguagesCount(int languagesCount) { this.languagesCount = languagesCount; }

    public String getLanguagesSummary() { return languagesSummary != null ? languagesSummary : ""; }
    public void setLanguagesSummary(String languagesSummary) { this.languagesSummary = languagesSummary; }

    public List<String> getTopKeywords() { return topKeywords; }
    public void setTopKeywords(List<String> topKeywords) {
        this.topKeywords = topKeywords != null ? topKeywords : new ArrayList<>();
    }

    public List<String> getScreenshots() { return screenshots; }
    public void setScreenshots(List<String> screenshots) {
        this.screenshots = screenshots != null ? screenshots : new ArrayList<>();
    }

    public String getSourceTag() { return sourceTag != null && !sourceTag.isEmpty() ? sourceTag : "Public API"; }
    public void setSourceTag(String sourceTag) { this.sourceTag = sourceTag; }

    public int getAccentColor() { return accentColor != 0 ? accentColor : 0xFF7635DC; }
    public void setAccentColor(int accentColor) { this.accentColor = accentColor; }

    public String getDeveloperWebsite() { return developerWebsite != null ? developerWebsite : ""; }
    public void setDeveloperWebsite(String developerWebsite) { this.developerWebsite = developerWebsite; }

    public String getReleaseNotes() { return releaseNotes != null ? releaseNotes : ""; }
    public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }

    public String getContentRating() { return contentRating != null ? contentRating : ""; }
    public void setContentRating(String contentRating) { this.contentRating = contentRating; }

    public long getCurrentVersionReviewCount() { return currentVersionReviewCount; }
    public void setCurrentVersionReviewCount(long currentVersionReviewCount) {
        this.currentVersionReviewCount = currentVersionReviewCount;
    }

    public long getMinInstalls() { return minInstalls; }
    public void setMinInstalls(long minInstalls) { this.minInstalls = minInstalls; }

    public long getDailyInstalls() { return dailyInstalls; }
    public void setDailyInstalls(long dailyInstalls) { this.dailyInstalls = dailyInstalls; }

    public long getLastMonthInstalls() { return lastMonthInstalls; }
    public void setLastMonthInstalls(long lastMonthInstalls) { this.lastMonthInstalls = lastMonthInstalls; }

    public long getLastMonthRevenue() { return lastMonthRevenue; }
    public void setLastMonthRevenue(long lastMonthRevenue) { this.lastMonthRevenue = lastMonthRevenue; }

    public boolean isRemovedFromStore() { return removedFromStore; }
    public void setRemovedFromStore(boolean removedFromStore) { this.removedFromStore = removedFromStore; }

    public long getRemovedAtMillis() { return removedAtMillis; }
    public void setRemovedAtMillis(long removedAtMillis) { this.removedAtMillis = removedAtMillis; }

    public String getExtraStatsSummary() { return extraStatsSummary != null ? extraStatsSummary : ""; }
    public void setExtraStatsSummary(String extraStatsSummary) { this.extraStatsSummary = extraStatsSummary; }

    public double getAsospyGrowthPct() { return asospyGrowthPct; }
    public void setAsospyGrowthPct(double asospyGrowthPct) {
        this.asospyGrowthPct = asospyGrowthPct;
        this.hasAsospyGrowthPct = true;
    }

    public boolean hasAsospyGrowthPct() { return hasAsospyGrowthPct; }
    public void setHasAsospyGrowthPct(boolean hasAsospyGrowthPct) { this.hasAsospyGrowthPct = hasAsospyGrowthPct; }

    public String getAsospyMatchedPattern() { return asospyMatchedPattern != null ? asospyMatchedPattern : ""; }
    public void setAsospyMatchedPattern(String asospyMatchedPattern) { this.asospyMatchedPattern = asospyMatchedPattern; }
}
