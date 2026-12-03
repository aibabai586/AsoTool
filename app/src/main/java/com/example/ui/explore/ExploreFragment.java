package com.example.ui.explore;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.R;
import com.example.data.repository.SeedCatalog;
import com.example.databinding.FragmentExploreBinding;
import com.example.model.AppItem;
import com.example.model.StorePlatform;
import com.example.ui.AsoViewModel;
import com.example.ui.adapters.AppAdapter;
import com.example.ui.adapters.TrendingAdapter;
import com.example.ui.detail.AppDetailActivity;
import com.example.util.FormatUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.tabs.TabLayout;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ExploreFragment extends Fragment {
    private static final List<String> DEFAULT_TRENDING_SEARCHES = Arrays.asList(
        "AI Chat", "TV Cast", "VPN", "Cleaner", "PDF Scanner", "Photo Editor"
    );

    private FragmentExploreBinding binding;
    private AsoViewModel viewModel;
    private AppAdapter searchAdapter;
    private AppAdapter chartAdapter;
    private AppAdapter newLaunchAdapter;
    private TrendingController trendingController;

    private final Handler suggestionHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSuggestionRunnable;

    private StorePlatform selectedPlatform = StorePlatform.ALL;
    private boolean searchLiveOnly = false;
    private boolean searchFreeOnly = false;
    private String searchSortKey = "relevance";
    private String chartCountry = "us";
    private String chartType = "top-free";
    private String newFeedType = "newapplications";
    private String newGenreId = null;
    private boolean chartsLoadedOnce = false;
    private boolean newLaunchesLoadedOnce = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AsoViewModel.class);

        AppAdapter.OnAppClickListener appListener = new AppAdapter.OnAppClickListener() {
            @Override
            public void onAppClick(AppItem app) {
                Intent intent = new Intent(requireContext(), AppDetailActivity.class);
                intent.putExtra(AppDetailActivity.EXTRA_APP_ITEM, app);
                startActivity(intent);
            }

            @Override
            public void onSaveClick(AppItem app) {
                viewModel.getRepository().addAppToDefaultWatchlist(app, listName -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Saved to " + listName, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        };

        searchAdapter = new AppAdapter(false, appListener);
        searchAdapter.submitList(SeedCatalog.getFeaturedApps());
        binding.rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSearchResults.setAdapter(searchAdapter);
        binding.tvSearchStatus.setText("Enter an app name, Google Play package ID, or iTunes ID to fetch live public data.");

        chartAdapter = new AppAdapter(true, appListener);
        binding.rvTopCharts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTopCharts.setAdapter(chartAdapter);

        newLaunchAdapter = new AppAdapter(true, appListener);
        binding.rvNewLaunches.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNewLaunches.setAdapter(newLaunchAdapter);

        trendingController = new TrendingController(
            this,
            binding.includeTrending,
            viewModel.getRepository(),
            new TrendingAdapter.Listener() {
                @Override
                public void onAppClick(AppItem app) {
                    appListener.onAppClick(app);
                }

                @Override
                public void onSaveClick(AppItem app) {
                    appListener.onSaveClick(app);
                }
            }
        );

        binding.tabExplore.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showSubTab(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.chipGroupStore.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_store_ios)) {
                selectedPlatform = StorePlatform.APP_STORE;
            } else if (checkedIds.contains(R.id.chip_store_play)) {
                selectedPlatform = StorePlatform.GOOGLE_PLAY;
            } else if (checkedIds.contains(R.id.chip_store_asospy)) {
                selectedPlatform = StorePlatform.ASOSPY_INDEX;
            } else {
                selectedPlatform = StorePlatform.ALL;
            }
            CharSequence q = binding.etExploreSearch.getText();
            if (q != null && !q.toString().trim().isEmpty()) {
                runSearch();
            }
        });

        renderQuickSuggestionChips(DEFAULT_TRENDING_SEARCHES, false);

        binding.chipSearchLiveOnly.setOnCheckedChangeListener((btn, checked) -> {
            searchLiveOnly = checked;
            CharSequence q = binding.etExploreSearch.getText();
            if (q != null && !q.toString().trim().isEmpty()) runSearch();
        });
        binding.chipSearchFreeOnly.setOnCheckedChangeListener((btn, checked) -> {
            searchFreeOnly = checked;
            CharSequence q = binding.etExploreSearch.getText();
            if (q != null && !q.toString().trim().isEmpty()) runSearch();
        });
        binding.btnSearchSort.setOnClickListener(v -> showSearchSortDialog());

        binding.etExploreSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (pendingSuggestionRunnable != null) {
                    suggestionHandler.removeCallbacks(pendingSuggestionRunnable);
                }
                String typed = s != null ? s.toString().trim() : "";
                if (typed.length() < 2) {
                    renderQuickSuggestionChips(DEFAULT_TRENDING_SEARCHES, false);
                    return;
                }
                pendingSuggestionRunnable = () -> {
                    viewModel.getRepository().fetchQuickSearchSuggestions(typed, selectedPlatform, "us", list -> {
                        if (!isAdded() || binding == null) return;
                        if (list != null && !list.isEmpty()) {
                            renderQuickSuggestionChips(list, true);
                        }
                    });
                };
                suggestionHandler.postDelayed(pendingSuggestionRunnable, 350L);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnExploreSearch.setOnClickListener(v -> runSearch());
        binding.etExploreSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch();
                return true;
            }
            return false;
        });

        binding.chipGroupChartCountry.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_cc_in)) chartCountry = "in";
            else if (checkedIds.contains(R.id.chip_cc_gb)) chartCountry = "gb";
            else if (checkedIds.contains(R.id.chip_cc_de)) chartCountry = "de";
            else if (checkedIds.contains(R.id.chip_cc_jp)) chartCountry = "jp";
            else chartCountry = "us";
            fetchTopCharts();
        });

        binding.chipGroupChartType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_type_paid)) chartType = "top-paid";
            else if (checkedIds.contains(R.id.chip_type_grossing)) chartType = "top-grossing";
            else chartType = "top-free";
            fetchTopCharts();
        });

        binding.chipGroupNewFeed.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_new_games)) {
                newFeedType = "newapplications";
                newGenreId = "6014";
            } else if (checkedIds.contains(R.id.chip_new_free)) {
                newFeedType = "newfreeapplications";
                newGenreId = null;
            } else if (checkedIds.contains(R.id.chip_new_paid)) {
                newFeedType = "newpaidapplications";
                newGenreId = null;
            } else {
                newFeedType = "newapplications";
                newGenreId = null;
            }
            fetchNewLaunches();
        });

        binding.btnCheckStatus.setOnClickListener(v -> runStatusCheck());

        viewModel.getPendingExploreTab().observe(getViewLifecycleOwner(), tabIdx -> {
            if (tabIdx != null) {
                TabLayout.Tab t = binding.tabExplore.getTabAt(tabIdx);
                if (t != null) t.select();
                showSubTab(tabIdx);
                viewModel.clearPendingExploreTab();
            }
        });

        viewModel.getPendingSearchQuery().observe(getViewLifecycleOwner(), query -> {
            if (query != null && !query.trim().isEmpty()) {
                binding.etExploreSearch.setText(query);
                viewModel.clearPendingSearchQuery();
                runSearch();
            }
        });
    }

    private void showSubTab(int position) {
        binding.panelLiveSearch.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
        binding.panelTopCharts.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
        binding.panelNewLaunches.setVisibility(position == 2 ? View.VISIBLE : View.GONE);
        binding.includeTrending.panelTrending.setVisibility(position == 3 ? View.VISIBLE : View.GONE);

        if (position == 1 && !chartsLoadedOnce) {
            fetchTopCharts();
        } else if (position == 2 && !newLaunchesLoadedOnce) {
            fetchNewLaunches();
        } else if (position == 3 && trendingController != null) {
            trendingController.loadIfNeeded();
        }
    }

    private void runSearch() {
        if (pendingSuggestionRunnable != null) {
            suggestionHandler.removeCallbacks(pendingSuggestionRunnable);
        }
        CharSequence raw = binding.etExploreSearch.getText();
        String query = raw != null ? raw.toString().trim() : "";
        binding.progressSearch.setVisibility(View.VISIBLE);
        binding.cardAsospySnippet.setVisibility(View.GONE);
        binding.cardMarketSummary.setVisibility(View.GONE);

        viewModel.getRepository().searchPublicStores(
            query, selectedPlatform, "us", searchLiveOnly, searchFreeOnly, searchSortKey, res -> {
                if (!isAdded() || binding == null) return;
                binding.progressSearch.setVisibility(View.GONE);
                binding.tvSearchStatus.setText(res.statusMessage);
                searchAdapter.submitList(res.apps);

                if (res.marketTotal > 0) {
                    binding.cardMarketSummary.setVisibility(View.VISIBLE);
                    binding.tvMarketSummaryTitle.setText(String.format(Locale.US,
                        "ASOSpy Market Index: %s matching apps",
                        FormatUtils.formatCompactNumber(res.marketTotal)));
                    StringBuilder detail = new StringBuilder();
                    detail.append(FormatUtils.formatCompactNumber(res.marketLive)).append(" live");
                    detail.append(" • ").append(FormatUtils.formatCompactNumber(res.marketRemoved)).append(" removed");
                    if (res.marketDevelopers > 0) {
                        detail.append(" • ").append(FormatUtils.formatCompactNumber(res.marketDevelopers)).append(" devs");
                    }
                    if (res.marketDailyInstalls > 0) {
                        detail.append(" • +").append(FormatUtils.formatCompactNumber(res.marketDailyInstalls)).append("/day");
                    }
                    binding.tvMarketSummaryDetail.setText(detail.toString());
                } else {
                    binding.cardMarketSummary.setVisibility(View.GONE);
                }

                if (res.quickSuggestions != null && !res.quickSuggestions.isEmpty()) {
                    renderQuickSuggestionChips(res.quickSuggestions, true);
                }

                if (res.asospyMarkdown != null && !res.asospyMarkdown.isEmpty()) {
                    binding.cardAsospySnippet.setVisibility(View.VISIBLE);
                    binding.tvAsospySnippet.setText(res.asospyMarkdown);
                } else {
                    binding.cardAsospySnippet.setVisibility(View.GONE);
                }
            });
    }

    private void renderQuickSuggestionChips(List<String> suggestions, boolean liveMode) {
        if (!isAdded() || binding == null) return;
        binding.tvQuickSuggestionsLabel.setText(liveMode ? "Live Autocomplete & Related Searches" : "Trending Searches");
        binding.chipGroupQuickSuggestions.removeAllViews();
        for (String term : suggestions) {
            if (term == null || term.trim().isEmpty()) continue;
            Chip chip = new Chip(requireContext());
            chip.setText(term.trim());
            chip.setEnsureMinTouchTargetSize(true);
            chip.setOnClickListener(v -> {
                binding.etExploreSearch.setText(term.trim());
                if (binding.etExploreSearch.getText() != null) {
                    binding.etExploreSearch.setSelection(binding.etExploreSearch.getText().length());
                }
                runSearch();
            });
            binding.chipGroupQuickSuggestions.addView(chip);
        }
    }

    private void showSearchSortDialog() {
        final String[] labels = {"Relevance", "Daily Installs", "Total Installs", "Review Count", "Newest Release", "Recently Updated"};
        final String[] keys = {"relevance", "daily_installs", "installs", "review", "released", "updated"};
        int checked = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(searchSortKey)) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(requireContext())
            .setTitle("Sort Market Search Results")
            .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                searchSortKey = keys[which];
                binding.btnSearchSort.setText("Sort: " + labels[which]);
                dialog.dismiss();
                CharSequence q = binding.etExploreSearch.getText();
                if (q != null && !q.toString().trim().isEmpty()) {
                    runSearch();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void fetchTopCharts() {
        chartsLoadedOnce = true;
        binding.progressCharts.setVisibility(View.VISIBLE);
        viewModel.getRepository().fetchTopCharts(chartCountry, chartType, res -> {
            if (!isAdded() || binding == null) return;
            binding.progressCharts.setVisibility(View.GONE);
            binding.tvChartStatus.setText(res.statusMessage);
            chartAdapter.submitList(res.apps);
            binding.chartTopRanks.setApps(res.apps);
        });
    }

    private void fetchNewLaunches() {
        newLaunchesLoadedOnce = true;
        binding.progressNewLaunches.setVisibility(View.VISIBLE);
        viewModel.getRepository().fetchNewLaunches(chartCountry, newFeedType, newGenreId, res -> {
            if (!isAdded() || binding == null) return;
            binding.progressNewLaunches.setVisibility(View.GONE);
            binding.tvNewLaunchesStatus.setText(res.statusMessage);
            newLaunchAdapter.submitList(res.apps);
        });
    }

    private void runStatusCheck() {
        CharSequence raw = binding.etStatusCheckId.getText();
        String id = raw != null ? raw.toString().trim() : "";
        if (id.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a Package ID or iTunes ID", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressStatusCheck.setVisibility(View.VISIBLE);
        binding.tvStatusCheckResult.setVisibility(View.GONE);

        viewModel.getRepository().checkAppStatus(id, res -> {
            if (!isAdded() || binding == null) return;
            binding.progressStatusCheck.setVisibility(View.GONE);
            binding.tvStatusCheckResult.setVisibility(View.VISIBLE);

            if (res.isAvailable && res.appItem != null) {
                binding.tvStatusCheckResult.setTextColor(ContextCompat.getColor(requireContext(), R.color.aso_secondary));
                binding.tvStatusCheckResult.setText(
                    res.statusSummary + "\n" +
                    "Title: " + res.title + "\n" +
                    "Developer: " + res.developer + "\n" +
                    "Version: " + FormatUtils.safeText(res.version, "Live") +
                    " • Updated: " + FormatUtils.formatDateShort(res.updatedDate) +
                    "\nRelease Date: " + FormatUtils.formatDateShort(res.releaseDate) +
                    " • Price: " + res.priceLabel +
                    "\n\n(Tap here to open full details)"
                );
                binding.tvStatusCheckResult.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), AppDetailActivity.class);
                    intent.putExtra(AppDetailActivity.EXTRA_APP_ITEM, res.appItem);
                    startActivity(intent);
                });
            } else {
                binding.tvStatusCheckResult.setTextColor(ContextCompat.getColor(requireContext(), R.color.aso_error));
                binding.tvStatusCheckResult.setText(res.statusSummary + "\nQuery ID: " + res.queryId);
                binding.tvStatusCheckResult.setOnClickListener(null);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (pendingSuggestionRunnable != null) {
            suggestionHandler.removeCallbacks(pendingSuggestionRunnable);
        }
        trendingController = null;
        binding = null;
    }
}
