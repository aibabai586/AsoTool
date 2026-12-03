package com.example.model;

import java.util.EnumSet;
import java.util.Set;

public class TrendingAppItem {
    public final AppItem app;
    public long releaseTimestampMillis = -1L;
    public long updatedTimestampMillis = -1L;
    public double growthScore = 0.0;
    public GrowthSignal primarySignal = GrowthSignal.SUSTAINED_GROWTH;
    public final Set<GrowthSignal> matchedSignals = EnumSet.noneOf(GrowthSignal.class);
    public int dynamicRank = 0;
    public int chartSourcesCount = 1;

    public TrendingAppItem(AppItem app) {
        this.app = app;
    }
}
