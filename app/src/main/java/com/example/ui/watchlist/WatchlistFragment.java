package com.example.ui.watchlist;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.MainActivity;
import com.example.R;
import com.example.data.local.AppSnapshotEntity;
import com.example.data.local.MonitoredKeywordEntity;
import com.example.data.local.WatchlistEntity;
import com.example.data.local.WatchlistEntryEntity;
import com.example.data.repository.SeedCatalog;
import com.example.databinding.FragmentWatchlistBinding;
import com.example.model.AppItem;
import com.example.model.PopularListCategory;
import com.example.ui.AsoViewModel;
import com.example.ui.adapters.AppAdapter;
import com.example.ui.adapters.MonitoredKeywordAdapter;
import com.example.ui.adapters.PopularListAdapter;
import com.example.ui.adapters.WatchlistAdapter;
import com.example.ui.detail.AppDetailActivity;
import com.example.util.FormatUtils;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WatchlistFragment extends Fragment {
    private FragmentWatchlistBinding binding;
    private AsoViewModel viewModel;
    private WatchlistAdapter watchlistAdapter;
    private MonitoredKeywordAdapter keywordAdapter;
    private PopularListAdapter popularListAdapter;
    private AppAdapter listResultAdapter;

    private List<WatchlistEntity> currentLists = Collections.emptyList();
    private List<WatchlistEntryEntity> currentEntries = Collections.emptyList();
    private List<AppSnapshotEntity> removedSnapshots = Collections.emptyList();

    private final java.util.List<AppItem> loadedCollectionApps = new java.util.ArrayList<>();
    private PopularListCategory activeAsospyCategory;
    private int activeAsospyNextOffset = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWatchlistBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AsoViewModel.class);

        watchlistAdapter = new WatchlistAdapter(new WatchlistAdapter.Listener() {
            @Override
            public void onDeleteList(WatchlistEntity list) {
                viewModel.getRepository().deleteWatchlist(list.id);
            }

            @Override
            public void onOpenEntry(AppItem app) {
                openAppDetail(app);
            }

            @Override
            public void onRemoveEntry(WatchlistEntryEntity entry) {
                viewModel.getRepository().removeAppFromWatchlist(entry.listId, entry.appId);
            }
        });

        binding.rvWatchlists.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvWatchlists.setAdapter(watchlistAdapter);

        listResultAdapter = new AppAdapter(true, new AppAdapter.OnAppClickListener() {
            @Override
            public void onAppClick(AppItem app) {
                openAppDetail(app);
            }

            @Override
            public void onSaveClick(AppItem app) {
                viewModel.getRepository().addAppToDefaultWatchlist(app, listName -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Saved to " + listName, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        binding.rvListResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvListResults.setAdapter(listResultAdapter);

        binding.btnCloseListResults.setOnClickListener(v -> {
            if (binding != null) {
                binding.cardListResults.setVisibility(View.GONE);
                binding.btnLoadMoreList.setVisibility(View.GONE);
            }
        });

        binding.btnLoadMoreList.setOnClickListener(v -> {
            if (activeAsospyCategory != null) {
                loadAsospyCollection(activeAsospyCategory, false);
            }
        });

        popularListAdapter = new PopularListAdapter(this::handlePopularCategoryClick);
        popularListAdapter.submitList(SeedCatalog.getPopularListCategories());
        binding.rvPopularLists.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPopularLists.setAdapter(popularListAdapter);

        binding.etListSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                popularListAdapter.filter(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        keywordAdapter = new MonitoredKeywordAdapter(new MonitoredKeywordAdapter.Listener() {
            @Override
            public void onKeywordClick(MonitoredKeywordEntity keyword) {
                viewModel.requestToolsTab(0);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).selectNavTab(R.id.nav_tools);
                }
            }

            @Override
            public void onDeleteKeyword(MonitoredKeywordEntity keyword) {
                viewModel.getRepository().deleteMonitoredKeyword(keyword.keyword);
            }
        });
        binding.rvMonitoredKeywords.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMonitoredKeywords.setAdapter(keywordAdapter);

        viewModel.observeWatchlists().observe(getViewLifecycleOwner(), lists -> {
            currentLists = lists != null ? lists : Collections.emptyList();
            renderWatchlists();
        });

        viewModel.observeAllEntries().observe(getViewLifecycleOwner(), entries -> {
            currentEntries = entries != null ? entries : Collections.emptyList();
            renderWatchlists();
        });

        viewModel.observeMonitoredKeywords().observe(getViewLifecycleOwner(), kws -> {
            keywordAdapter.submitList(kws);
        });

        viewModel.getRepository().observeRemovedSnapshots().observe(getViewLifecycleOwner(), removed -> {
            removedSnapshots = removed != null ? removed : Collections.emptyList();
        });

        viewModel.getRepository().fetchAsospyRemovalStats(stats -> {
            if (!isAdded() || binding == null) return;
            if (stats != null && stats.isLive) {
                binding.tvRemovalStatsBanner.setText(String.format(Locale.US,
                    "Live ASOSpy Index: %s removed (%s apps • %s games) / %s active apps",
                    FormatUtils.formatCompactNumber(stats.totalRemoved),
                    FormatUtils.formatCompactNumber(stats.appsRemoved),
                    FormatUtils.formatCompactNumber(stats.gamesRemoved),
                    FormatUtils.formatCompactNumber(stats.totalActive)
                ));
            } else {
                binding.tvRemovalStatsBanner.setText("ASOSpy Live Collections ready — tap any category below to fetch.");
            }
        });

        binding.btnNewWatchlist.setOnClickListener(v -> showCreateListDialog());
    }

    private void openAppDetail(AppItem app) {
        Intent intent = new Intent(requireContext(), AppDetailActivity.class);
        intent.putExtra(AppDetailActivity.EXTRA_APP_ITEM, app);
        startActivity(intent);
    }

    private void handlePopularCategoryClick(PopularListCategory category) {
        if (binding == null) return;

        switch (category.mode) {
            case ASOSPY_COLLECTION:
                loadAsospyCollection(category, true);
                break;
            case LIVE_NEW_APPS:
                loadLiveListCategory(category, null, false);
                break;
            case LIVE_NEW_GAMES:
                loadLiveListCategory(category, "6014", false);
                break;
            case LIVE_COUNTRY_APPS_VS_US:
                loadLiveListCategory(category, null, true);
                break;
            case LIVE_COUNTRY_GAMES_VS_US:
                loadLiveListCategory(category, "6014", true);
                break;
            case WATCHLIST_DIFF_ALERT:
                Toast.makeText(requireContext(),
                    "Opening App Alerts — tap \"Scan Tracked Apps\" to detect real " + category.title,
                    Toast.LENGTH_LONG).show();
                viewModel.requestToolsTab(5);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).selectNavTab(R.id.nav_tools);
                }
                break;
            case NEEDS_PAID_CRAWLER:
            default:
                showPaidCrawlerNoticeDialog(category);
                break;
        }
    }

    private void loadAsospyCollection(PopularListCategory category, boolean reset) {
        if (binding == null) return;
        binding.cardListResults.setVisibility(View.VISIBLE);
        binding.tvSelectedListTitle.setText(category.title);
        binding.progressListResults.setVisibility(View.VISIBLE);
        binding.btnLoadMoreList.setVisibility(View.GONE);

        if (reset) {
            activeAsospyCategory = category;
            activeAsospyNextOffset = 0;
            loadedCollectionApps.clear();
            listResultAdapter.submitList(Collections.emptyList());
            binding.tvSelectedListStatus.setText("Fetching live from asospy.com/list/" + category.collectionSlug + "…");
        } else {
            binding.tvSelectedListStatus.setText("Loading next batch from asospy.com…");
        }

        final int requestOffset = activeAsospyNextOffset;
        viewModel.getRepository().fetchAsospyCollection(category.collectionSlug, requestOffset, 5, res -> {
            if (!isAdded() || binding == null) return;
            binding.progressListResults.setVisibility(View.GONE);

            if (res != null && res.isLive) {
                for (AppItem item : res.apps) {
                    boolean exists = false;
                    for (AppItem prev : loadedCollectionApps) {
                        if (prev.getId() != null && prev.getId().equalsIgnoreCase(item.getId())) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        loadedCollectionApps.add(item);
                    }
                }
                activeAsospyNextOffset = res.nextOffset;
                listResultAdapter.submitList(new java.util.ArrayList<>(loadedCollectionApps));
                binding.tvSelectedListStatus.setText(res.statusMessage);
                binding.btnLoadMoreList.setVisibility(res.hasMore ? View.VISIBLE : View.GONE);
            } else {
                String msg = res != null && !res.statusMessage.isEmpty()
                    ? res.statusMessage
                    : "Failed to fetch live collection from asospy.com.";
                binding.tvSelectedListStatus.setText(msg);
                binding.btnLoadMoreList.setVisibility(View.GONE);
            }
        });
    }

    private void loadLiveListCategory(PopularListCategory category, String genreId, boolean crossCheckCountry) {
        binding.cardListResults.setVisibility(View.VISIBLE);
        binding.btnLoadMoreList.setVisibility(View.GONE);
        binding.tvSelectedListTitle.setText(category.title);
        binding.progressListResults.setVisibility(View.VISIBLE);
        binding.tvSelectedListStatus.setText("Fetching live store data...");
        listResultAdapter.submitList(Collections.emptyList());

        if (crossCheckCountry) {
            boolean gamesOnly = "6014".equals(genreId);
            viewModel.getRepository().fetchCountryExclusiveReleases(category.countryCode, gamesOnly, res -> {
                if (!isAdded() || binding == null) return;
                binding.progressListResults.setVisibility(View.GONE);
                binding.tvSelectedListStatus.setText(res.statusMessage);
                listResultAdapter.submitList(res.apps);
            });
        } else {
            viewModel.getRepository().fetchNewLaunches(category.countryCode, category.feedType, genreId, res -> {
                if (!isAdded() || binding == null) return;
                binding.progressListResults.setVisibility(View.GONE);
                binding.tvSelectedListStatus.setText(res.statusMessage);
                listResultAdapter.submitList(res.apps);
            });
        }
    }

    private void showPaidCrawlerNoticeDialog(PopularListCategory category) {
        StringBuilder msg = new StringBuilder();
        msg.append("Global \"").append(category.title).append("\" feeds — along with Installs, Daily Installs, L.Month Installs, and L.Month Revenue — require paid server crawlers tracking millions of apps daily before they return HTTP 404.\n\n");

        boolean isRemovedList = category.feedType != null && category.feedType.contains("REMOVED");
        if (isRemovedList && !removedSnapshots.isEmpty()) {
            SimpleDateFormat fmt = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            msg.append("Real Removed Apps Detected From Your Watchlist (").append(removedSnapshots.size()).append("):\n");
            for (int i = 0; i < Math.min(5, removedSnapshots.size()); i++) {
                AppSnapshotEntity s = removedSnapshots.get(i);
                String removedDate = s.removedAt > 0 ? fmt.format(new Date(s.removedAt)) : "Detected 404";
                msg.append(i + 1).append(". ").append(FormatUtils.safeText(s.title, s.appId))
                    .append(" (").append(FormatUtils.safeText(s.developer, "Publisher")).append(")\n   ")
                    .append(FormatUtils.safeText(s.category, "Apps")).append(" • ")
                    .append(s.priceLabel).append(" • ★ ").append(String.format(Locale.US, "%.1f", s.rating))
                    .append(" (").append(FormatUtils.formatCompactNumber(s.reviewCount)).append(")\n   ")
                    .append("Removed: ").append(removedDate)
                    .append(" • Released: ").append(FormatUtils.formatDateShort(s.releaseDate))
                    .append("\n");
            }
            msg.append("\n");
        } else {
            msg.append("What IS 100% real & free here:\n")
                .append("• Live HTTP 404 check for any single App ID (Package / iTunes ID)\n")
                .append("• Watchlist Snapshot Diffs preserving Category, Price, Rating, Reviews, Released & Updated dates when a tracked app gets removed.\n");
        }

        new AlertDialog.Builder(requireContext())
            .setTitle(category.title)
            .setMessage(msg.toString().trim())
            .setPositiveButton("Check App ID Live", (d, w) -> {
                viewModel.requestExploreTab(2);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).selectNavTab(R.id.nav_explore);
                }
            })
            .setNeutralButton("App Alerts", (d, w) -> {
                viewModel.requestToolsTab(5);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).selectNavTab(R.id.nav_tools);
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void renderWatchlists() {
        if (binding == null) return;
        watchlistAdapter.updateData(currentLists, currentEntries);
        binding.llEmptyWatchlists.setVisibility(currentLists.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showCreateListDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etName = new EditText(requireContext());
        etName.setHint("Watchlist name (e.g. Competitors)");
        EditText etDesc = new EditText(requireContext());
        etDesc.setHint("Short description");

        container.addView(etName);
        container.addView(etDesc);

        new AlertDialog.Builder(requireContext())
            .setTitle("Create Watchlist")
            .setView(container)
            .setPositiveButton("Create", (d, which) -> {
                String name = etName.getText().toString().trim();
                String desc = etDesc.getText().toString().trim();
                if (!name.isEmpty()) {
                    viewModel.getRepository().createWatchlist(name, desc, id -> {
                        if (isAdded()) {
                            Toast.makeText(requireContext(), "Created \"" + name + "\"", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
