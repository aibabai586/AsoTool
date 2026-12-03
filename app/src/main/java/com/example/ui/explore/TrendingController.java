package com.example.ui.explore;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.network.PublicAsoFetcher;
import com.example.data.repository.AsoRepository;
import com.example.data.repository.TrendingFilterEngine;
import com.example.databinding.PanelTrendingBinding;
import com.example.model.AppItem;
import com.example.model.GrowthPeriod;
import com.example.model.GrowthSignal;
import com.example.model.LaunchDateRange;
import com.example.model.StorePlatform;
import com.example.model.TrendingAppItem;
import com.example.model.TrendingFilterCriteria;
import com.example.ui.adapters.TrendingAdapter;
import com.example.util.FormatUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TrendingController {
    private final Fragment fragment;
    private final PanelTrendingBinding b;
    private final AsoRepository repository;
    private final TrendingAdapter adapter;
    private final TrendingFilterCriteria criteria = new TrendingFilterCriteria();

    private PublicAsoFetcher.TrendingPoolResponse rawPool;
    private List<TrendingAppItem> enrichedPool = Collections.emptyList();
    private List<String> availableCategories = new ArrayList<>();
    private final Map<GrowthSignal, Chip> signalChips = new EnumMap<>(GrowthSignal.class);

    private String selectedCountry = "us";
    private boolean loadedOnce = false;
    private boolean advancedExpanded = false;
    private boolean suppressChipCallbacks = false;

    public TrendingController(
        Fragment fragment,
        PanelTrendingBinding binding,
        AsoRepository repository,
        TrendingAdapter.Listener itemListener
    ) {
        this.fragment = fragment;
        this.b = binding;
        this.repository = repository;
        this.adapter = new TrendingAdapter(itemListener);

        b.rvTrendingResults.setLayoutManager(new LinearLayoutManager(fragment.requireContext()));
        b.rvTrendingResults.setAdapter(adapter);

        buildGrowthSignalChips();
        wireControls();
        updateControlLabels();
    }

    public void loadIfNeeded() {
        if (!loadedOnce) {
            fetchLivePool(false);
        }
    }

    public void fetchLivePool(boolean forceRefresh) {
        if (!fragment.isAdded()) return;
        loadedOnce = true;
        b.progressTrending.setVisibility(View.VISIBLE);
        b.tvTrendingPoolStatus.setText("Fetching live App Store, Play Store & ASOSpy Radar...");
        b.llTrendingEmpty.setVisibility(View.GONE);

        int periodDays = criteria.growthPeriod != null ? criteria.growthPeriod.getDays() : 30;
        repository.fetchTrendingAppsPool(selectedCountry, periodDays, forceRefresh, res -> {
            if (!fragment.isAdded()) return;
            b.progressTrending.setVisibility(View.GONE);
            rawPool = res;
            b.tvTrendingPoolStatus.setText(res.statusMessage);
            if (res.globalRadarTotal > 0) {
                b.tvTrendingRadarBanner.setVisibility(View.VISIBLE);
                b.tvTrendingRadarBanner.setText(String.format(Locale.US,
                    "ASOSpy Global Radar (%dd): %s surging apps across 10 growth signals",
                    res.radarPeriodDays,
                    FormatUtils.formatCompactNumber(res.globalRadarTotal)));
            } else {
                b.tvTrendingRadarBanner.setVisibility(View.GONE);
            }
            recomputePoolForPeriod();
        });
    }

    private void buildGrowthSignalChips() {
        Context ctx = fragment.requireContext();
        b.chipGroupGrowthSignals.removeAllViews();
        signalChips.clear();

        for (GrowthSignal sig : GrowthSignal.values()) {
            Chip chip = new Chip(ctx);
            ChipDrawable drawable = ChipDrawable.createFromAttributes(
                ctx, null, 0, com.google.android.material.R.style.Widget_Material3_Chip_Filter);
            chip.setChipDrawable(drawable);
            chip.setCheckable(true);
            chip.setChecked(false);
            chip.setText(sig.getLabel() + " (0)");
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (suppressChipCallbacks) return;
                if (isChecked) {
                    criteria.selectedSignals.add(sig);
                } else {
                    criteria.selectedSignals.remove(sig);
                }
                applyFiltersAndRender();
            });
            signalChips.put(sig, chip);
            b.chipGroupGrowthSignals.addView(chip);
        }
    }

    private void wireControls() {
        b.btnTrendingRefresh.setOnClickListener(v -> fetchLivePool(true));

        // 1. Store Filter
        b.chipGroupTrendingStore.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_trending_store_ios)) {
                criteria.storeFilter = StorePlatform.APP_STORE;
            } else if (checkedIds.contains(R.id.chip_trending_store_play)) {
                criteria.storeFilter = StorePlatform.GOOGLE_PLAY;
            } else {
                criteria.storeFilter = StorePlatform.ALL;
            }
            criteria.categoryFilter = "All Categories";
            applyFiltersAndRender();
        });

        // Clear Growth Signals
        b.tvClearSignals.setOnClickListener(v -> {
            criteria.selectedSignals.clear();
            syncSignalChipsCheckedState();
            applyFiltersAndRender();
        });

        // 3. Category Filter Picker
        b.btnTrendingCategory.setOnClickListener(v -> showCategoryDialog());

        // 4. Growth Period Picker
        b.btnTrendingPeriod.setOnClickListener(v -> showPeriodDialog());

        // 5. Launch Date Picker
        b.btnTrendingLaunchDate.setOnClickListener(v -> showLaunchDateDialog());

        // 6. Sorting & Ascending/Descending
        b.btnTrendingSortBy.setOnClickListener(v -> showSortByDialog());
        b.btnTrendingSortDir.setOnClickListener(v -> {
            criteria.ascending = !criteria.ascending;
            updateControlLabels();
            applyFiltersAndRender();
        });

        // 7. Expandable "Add Filter" Panel
        b.btnToggleAddFilter.setOnClickListener(v -> {
            advancedExpanded = !advancedExpanded;
            b.cardAdvancedFilters.setVisibility(advancedExpanded ? View.VISIBLE : View.GONE);
            updateControlLabels();
        });

        b.btnResetTrendingFilters.setOnClickListener(v -> resetAllFilters());
        b.btnTrendingEmptyReset.setOnClickListener(v -> resetAllFilters());

        b.etTrendingSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (suppressChipCallbacks) return;
                criteria.searchQuery = s != null ? s.toString() : "";
                updateControlLabels();
                applyFiltersAndRender();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        b.chipGroupAdvCountry.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            String nextCc = "us";
            if (checkedIds.contains(R.id.chip_adv_cc_in)) nextCc = "in";
            else if (checkedIds.contains(R.id.chip_adv_cc_gb)) nextCc = "gb";
            else if (checkedIds.contains(R.id.chip_adv_cc_de)) nextCc = "de";
            else if (checkedIds.contains(R.id.chip_adv_cc_jp)) nextCc = "jp";
            else if (checkedIds.contains(R.id.chip_adv_cc_ca)) nextCc = "ca";
            else if (checkedIds.contains(R.id.chip_adv_cc_br)) nextCc = "br";
            if (!nextCc.equals(selectedCountry)) {
                selectedCountry = nextCc;
                fetchLivePool(false);
            }
        });

        b.chipGroupAdvPrice.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_price_free)) {
                criteria.priceFilter = TrendingFilterCriteria.PriceFilter.FREE;
            } else if (checkedIds.contains(R.id.chip_adv_price_paid)) {
                criteria.priceFilter = TrendingFilterCriteria.PriceFilter.PAID;
            } else {
                criteria.priceFilter = TrendingFilterCriteria.PriceFilter.ALL;
            }
            updateControlLabels();
            applyFiltersAndRender();
        });

        b.chipGroupAdvRating.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_rating_45)) criteria.minRating = 4.5;
            else if (checkedIds.contains(R.id.chip_adv_rating_40)) criteria.minRating = 4.0;
            else if (checkedIds.contains(R.id.chip_adv_rating_35)) criteria.minRating = 3.5;
            else criteria.minRating = 0.0;
            updateControlLabels();
            applyFiltersAndRender();
        });

        b.chipGroupAdvReviews.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_rev_10k)) criteria.minReviews = 10_000L;
            else if (checkedIds.contains(R.id.chip_adv_rev_1k)) criteria.minReviews = 1_000L;
            else if (checkedIds.contains(R.id.chip_adv_rev_100)) criteria.minReviews = 100L;
            else criteria.minReviews = 0L;
            updateControlLabels();
            applyFiltersAndRender();
        });

        b.chipGroupAdvAppType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_type_apps)) {
                criteria.appTypeFilter = TrendingFilterCriteria.AppTypeFilter.APPS_ONLY;
            } else if (checkedIds.contains(R.id.chip_adv_type_games)) {
                criteria.appTypeFilter = TrendingFilterCriteria.AppTypeFilter.GAMES_ONLY;
            } else {
                criteria.appTypeFilter = TrendingFilterCriteria.AppTypeFilter.ALL;
            }
            updateControlLabels();
            applyFiltersAndRender();
        });

        b.chipGroupAdvInstalls.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_inst_1m)) criteria.minInstalls = 1_000_000L;
            else if (checkedIds.contains(R.id.chip_adv_inst_100k)) criteria.minInstalls = 100_000L;
            else if (checkedIds.contains(R.id.chip_adv_inst_10k)) criteria.minInstalls = 10_000L;
            else criteria.minInstalls = 0L;
            updateControlLabels();
            applyFiltersAndRender();
        });

        b.chipGroupAdvDailyInstalls.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressChipCallbacks) return;
            if (checkedIds.contains(R.id.chip_adv_daily_25k)) criteria.minDailyInstalls = 25_000L;
            else if (checkedIds.contains(R.id.chip_adv_daily_5k)) criteria.minDailyInstalls = 5_000L;
            else if (checkedIds.contains(R.id.chip_adv_daily_500)) criteria.minDailyInstalls = 500L;
            else criteria.minDailyInstalls = 0L;
            updateControlLabels();
            applyFiltersAndRender();
        });
    }

    private void recomputePoolForPeriod() {
        List<AppItem> apps = rawPool != null ? rawPool.apps : Collections.emptyList();
        Map<String, Integer> appearances = rawPool != null ? rawPool.appearanceCounts : Collections.emptyMap();
        enrichedPool = TrendingFilterEngine.enrichPool(apps, appearances, criteria.growthPeriod, System.currentTimeMillis());
        applyFiltersAndRender();
    }

    private void applyFiltersAndRender() {
        long now = System.currentTimeMillis();
        TrendingFilterEngine.TrendingFilterResult result =
            TrendingFilterEngine.applyFilters(enrichedPool, criteria, now);

        availableCategories = result.availableCategories;
        if (!availableCategories.contains(criteria.categoryFilter)) {
            criteria.categoryFilter = "All Categories";
        }

        // Dynamically update Growth Signal chip labels with real pool count + global ASOSpy Radar count
        Map<GrowthSignal, Long> globalCounts = rawPool != null ? rawPool.globalRadarCounts : Collections.emptyMap();
        suppressChipCallbacks = true;
        for (GrowthSignal sig : GrowthSignal.values()) {
            Chip chip = signalChips.get(sig);
            if (chip != null) {
                int localCount = result.signalCounts.getOrDefault(sig, 0);
                Long globalCount = globalCounts.get(sig);
                if (globalCount != null && globalCount > 0) {
                    chip.setText(sig.getLabel() + " (" + localCount + " • " + FormatUtils.formatCompactNumber(globalCount) + ")");
                } else {
                    chip.setText(sig.getLabel() + " (" + localCount + ")");
                }
                chip.setChecked(criteria.selectedSignals.contains(sig));
            }
        }
        suppressChipCallbacks = false;

        b.tvClearSignals.setVisibility(criteria.selectedSignals.isEmpty() ? View.GONE : View.VISIBLE);
        updateControlLabels();

        adapter.submitList(result.items);
        b.llTrendingEmpty.setVisibility(result.items.isEmpty() && !enrichedPool.isEmpty() ? View.VISIBLE : View.GONE);

        String dirArrow = criteria.ascending ? "↑" : "↓";
        b.tvTrendingSummary.setText(String.format(Locale.US,
            "Showing %d of %d apps • Period: %s • Sorted by %s %s",
            result.items.size(),
            result.totalStoreMatchedCount,
            criteria.growthPeriod.getShortLabel(),
            criteria.sortBy.getLabel(),
            dirArrow));
    }

    private void syncSignalChipsCheckedState() {
        suppressChipCallbacks = true;
        for (Map.Entry<GrowthSignal, Chip> entry : signalChips.entrySet()) {
            entry.getValue().setChecked(criteria.selectedSignals.contains(entry.getKey()));
        }
        suppressChipCallbacks = false;
    }

    private void resetAllFilters() {
        criteria.resetAll();
        suppressChipCallbacks = true;
        b.chipGroupTrendingStore.check(R.id.chip_trending_store_both);
        b.chipGroupAdvPrice.check(R.id.chip_adv_price_all);
        b.chipGroupAdvRating.check(R.id.chip_adv_rating_any);
        b.chipGroupAdvReviews.check(R.id.chip_adv_rev_any);
        b.chipGroupAdvAppType.check(R.id.chip_adv_type_all);
        b.chipGroupAdvInstalls.check(R.id.chip_adv_inst_any);
        b.chipGroupAdvDailyInstalls.check(R.id.chip_adv_daily_any);
        b.etTrendingSearch.setText("");
        syncSignalChipsCheckedState();
        suppressChipCallbacks = false;
        fetchLivePool(false);
    }

    private void updateControlLabels() {
        b.btnTrendingCategory.setText(criteria.categoryFilter);
        b.btnTrendingPeriod.setText("Period: " + criteria.growthPeriod.getShortLabel());
        String launchShort = criteria.launchDateRange == LaunchDateRange.ANY
            ? "Launch: Any" : criteria.launchDateRange.getLabel();
        b.btnTrendingLaunchDate.setText(launchShort);
        b.btnTrendingSortBy.setText("Sort: " + criteria.sortBy.getLabel());
        b.btnTrendingSortDir.setText(criteria.ascending ? "↑ Asc" : "↓ Desc");

        int advCount = criteria.getActiveAdvancedFilterCount();
        String baseToggle = advancedExpanded ? "Hide Filters" : "Add Filter";
        b.btnToggleAddFilter.setText(advCount > 0 ? baseToggle + " (" + advCount + ")" : baseToggle);
    }

    private void showCategoryDialog() {
        if (availableCategories.isEmpty()) return;
        String[] items = availableCategories.toArray(new String[0]);
        int checked = Math.max(0, availableCategories.indexOf(criteria.categoryFilter));
        new AlertDialog.Builder(fragment.requireContext())
            .setTitle("Select Category")
            .setSingleChoiceItems(items, checked, (dialog, which) -> {
                criteria.categoryFilter = items[which];
                dialog.dismiss();
                applyFiltersAndRender();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showPeriodDialog() {
        GrowthPeriod[] values = GrowthPeriod.values();
        String[] labels = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].getLabel() + " (" + values[i].getShortLabel() + ")";
            if (values[i] == criteria.growthPeriod) checked = i;
        }
        new AlertDialog.Builder(fragment.requireContext())
            .setTitle("Growth Period")
            .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                criteria.growthPeriod = values[which];
                dialog.dismiss();
                updateControlLabels();
                fetchLivePool(false);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showLaunchDateDialog() {
        LaunchDateRange[] values = LaunchDateRange.values();
        String[] labels = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].getLabel();
            if (values[i] == criteria.launchDateRange) checked = i;
        }
        new AlertDialog.Builder(fragment.requireContext())
            .setTitle("Launch Date Filter")
            .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                criteria.launchDateRange = values[which];
                dialog.dismiss();
                applyFiltersAndRender();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showSortByDialog() {
        TrendingFilterCriteria.SortBy[] values = TrendingFilterCriteria.SortBy.values();
        String[] labels = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i].getLabel();
            if (values[i] == criteria.sortBy) checked = i;
        }
        new AlertDialog.Builder(fragment.requireContext())
            .setTitle("Sort Trending Apps By")
            .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                criteria.sortBy = values[which];
                dialog.dismiss();
                applyFiltersAndRender();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
