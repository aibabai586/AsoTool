package com.example.ui.tools;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.data.network.PublicAsoFetcher;
import com.example.data.repository.SeedCatalog;
import com.example.databinding.FragmentToolsBinding;
import com.example.model.AppAdsTxtReport;
import com.example.model.AppItem;
import com.example.model.AsoAuditReport;
import com.example.model.KeywordAnalysisResult;
import com.example.ui.AsoViewModel;
import com.example.ui.adapters.AlertHistoryAdapter;
import com.example.ui.adapters.AppAdapter;
import com.example.ui.adapters.LocalizationAdapter;
import com.example.ui.detail.AppDetailActivity;
import com.example.util.FormatUtils;
import com.google.android.material.tabs.TabLayout;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ToolsFragment extends Fragment {
    private FragmentToolsBinding binding;
    private AsoViewModel viewModel;
    private AppAdapter keywordCompAdapter;
    private LocalizationAdapter localizationAdapter;
    private AlertHistoryAdapter alertHistoryAdapter;
    private KeywordAnalysisResult latestKeywordResult;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentToolsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AsoViewModel.class);

        binding.tabTools.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showToolPanel(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        setupKeywordTool();
        setupAuditTool();
        setupCompareTool();
        setupLocalizeTool();
        setupAppAdsTool();
        setupAlertsTool();

        viewModel.getPendingToolsTab().observe(getViewLifecycleOwner(), tabIdx -> {
            if (tabIdx != null) {
                TabLayout.Tab t = binding.tabTools.getTabAt(tabIdx);
                if (t != null) t.select();
                showToolPanel(tabIdx);
                viewModel.clearPendingToolsTab();
            }
        });

        viewModel.getPendingLocalizeId().observe(getViewLifecycleOwner(), appId -> {
            if (appId != null && !appId.isEmpty()) {
                binding.etLocalizeId.setText(appId);
                viewModel.clearPendingLocalizeId();
                runLocalizationCheck();
            }
        });

        viewModel.getPendingAdsTxtQuery().observe(getViewLifecycleOwner(), q -> {
            if (q != null && !q.isEmpty()) {
                binding.etAppAdsInput.setText(q);
                viewModel.clearPendingAdsTxtQuery();
                runAppAdsTxtFetch();
            }
        });
    }

    private void showToolPanel(int pos) {
        binding.panelKeywords.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
        binding.panelAudit.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
        binding.panelCompare.setVisibility(pos == 2 ? View.VISIBLE : View.GONE);
        binding.panelLocalize.setVisibility(pos == 3 ? View.VISIBLE : View.GONE);
        binding.panelAppAds.setVisibility(pos == 4 ? View.VISIBLE : View.GONE);
        binding.panelAlerts.setVisibility(pos == 5 ? View.VISIBLE : View.GONE);
    }

    private void setupKeywordTool() {
        keywordCompAdapter = new AppAdapter(true, new AppAdapter.OnAppClickListener() {
            @Override
            public void onAppClick(AppItem app) {
                Intent intent = new Intent(requireContext(), AppDetailActivity.class);
                intent.putExtra(AppDetailActivity.EXTRA_APP_ITEM, app);
                startActivity(intent);
            }

            @Override
            public void onSaveClick(AppItem app) {
                viewModel.getRepository().addAppToDefaultWatchlist(app, listName -> {
                    if (isAdded()) Toast.makeText(requireContext(), "Saved to " + listName, Toast.LENGTH_SHORT).show();
                });
            }
        });
        binding.rvKwCompetitors.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvKwCompetitors.setAdapter(keywordCompAdapter);

        binding.btnAnalyzeKeyword.setOnClickListener(v -> runKeywordAnalysis());
        binding.etKeywordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runKeywordAnalysis();
                return true;
            }
            return false;
        });

        binding.btnSaveKeyword.setOnClickListener(v -> {
            if (latestKeywordResult != null) {
                viewModel.getRepository().saveMonitoredKeyword(latestKeywordResult);
                Toast.makeText(requireContext(), "Saved \"" + latestKeywordResult.keyword + "\" to Keyword Monitor", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void runKeywordAnalysis() {
        CharSequence raw = binding.etKeywordInput.getText();
        String kw = raw != null ? raw.toString().trim() : "";
        if (kw.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a keyword first", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressKeyword.setVisibility(View.VISIBLE);
        viewModel.getRepository().analyzeKeyword(kw, "us", res -> {
            if (!isAdded() || binding == null) return;
            binding.progressKeyword.setVisibility(View.GONE);
            latestKeywordResult = res;
            binding.tvKeywordStatus.setText(res.statusMessage);
            binding.cardKeywordScores.setVisibility(View.VISIBLE);
            binding.tvKwDifficulty.setText(res.difficultyScore + "/100");
            binding.tvKwOpportunity.setText(res.opportunityScore + "/100");
            binding.tvKwExact.setText(String.valueOf(res.exactTitleMatches));

            if (!res.suggestions.isEmpty()) {
                binding.tvKwSuggestions.setText("Long-tail ideas: " + String.join(", ", res.suggestions));
            } else {
                binding.tvKwSuggestions.setText("No autocomplete ideas returned.");
            }

            if (!res.topCompetitors.isEmpty()) {
                binding.tvKwCompHeader.setVisibility(View.VISIBLE);
                keywordCompAdapter.submitList(res.topCompetitors);
            } else {
                binding.tvKwCompHeader.setVisibility(View.GONE);
            }
        });
    }

    private void setupAuditTool() {
        viewModel.getAuditTargetApp().observe(getViewLifecycleOwner(), app -> {
            if (app != null && binding != null) {
                binding.etAuditTitle.setText(app.getTitle());
                binding.etAuditShort.setText(app.getShortDescription());
                binding.etAuditFull.setText(app.getDescription());
            }
        });

        binding.btnRunAudit.setOnClickListener(v -> {
            String title = binding.etAuditTitle.getText() != null ? binding.etAuditTitle.getText().toString() : "";
            String shortDesc = binding.etAuditShort.getText() != null ? binding.etAuditShort.getText().toString() : "";
            String fullDesc = binding.etAuditFull.getText() != null ? binding.etAuditFull.getText().toString() : "";

            AsoAuditReport report = PublicAsoFetcher.auditAppMetadata(title, shortDesc, fullDesc);
            binding.cardAuditResult.setVisibility(View.VISIBLE);
            binding.tvAuditScore.setText("ASO Metadata Score: " + report.overallScore + " / 100");
            binding.tvAuditLimits.setText(String.format(Locale.US,
                "Title: %d/%d chars • Short Desc: %d/%d chars • Full Desc: %d/%d chars",
                report.titleLength, report.titleMax,
                report.shortDescLength, report.shortDescMax,
                report.fullDescLength, report.fullDescMax));

            StringBuilder densitySb = new StringBuilder("Top Keyword Density:\n");
            for (AsoAuditReport.KeywordDensityEntry entry : report.topKeywords) {
                densitySb.append(String.format(Locale.US, "• %s (%dx, %.1f%%)\n", entry.word, entry.count, entry.densityPercent));
            }
            binding.tvAuditDensity.setText(densitySb.toString().trim());

            StringBuilder tipsSb = new StringBuilder("Recommendations:\n");
            for (String tip : report.recommendations) {
                tipsSb.append("• ").append(tip).append("\n");
            }
            binding.tvAuditTips.setText(tipsSb.toString().trim());
        });
    }

    private void setupCompareTool() {
        viewModel.getCompareAppA().observe(getViewLifecycleOwner(), a -> updateCompareUi());
        viewModel.getCompareAppB().observe(getViewLifecycleOwner(), b -> updateCompareUi());

        binding.btnPickAppA.setOnClickListener(v -> showPickAppDialog(true));
        binding.btnPickAppB.setOnClickListener(v -> showPickAppDialog(false));
    }

    private void showPickAppDialog(boolean isAppA) {
        List<AppItem> choices = SeedCatalog.getFeaturedApps();
        String[] titles = new String[choices.size()];
        for (int i = 0; i < choices.size(); i++) {
            titles[i] = choices.get(i).getTitle() + " (" + choices.get(i).getStore().getShortLabel() + ")";
        }
        new AlertDialog.Builder(requireContext())
            .setTitle(isAppA ? "Select App A" : "Select App B")
            .setItems(titles, (dialog, which) -> {
                if (isAppA) viewModel.setCompareAppA(choices.get(which));
                else viewModel.setCompareAppB(choices.get(which));
            })
            .show();
    }

    private void updateCompareUi() {
        if (binding == null) return;
        AppItem a = viewModel.getCompareAppA().getValue();
        AppItem b = viewModel.getCompareAppB().getValue();
        if (a == null || b == null) return;

        binding.btnPickAppA.setText("A: " + a.getTitle());
        binding.btnPickAppB.setText("B: " + b.getTitle());
        binding.compareChartView.setApps(a, b);

        String summary = String.format(Locale.US,
            "%s vs %s\n\n" +
            "• Store: %s vs %s\n" +
            "• Rating: ★ %.1f vs ★ %.1f\n" +
            "• Reviews: %s vs %s\n" +
            "• Price: %s vs %s\n" +
            "• Size: %s vs %s\n" +
            "• Languages: %d vs %d",
            a.getTitle(), b.getTitle(),
            a.getStore().getLabel(), b.getStore().getLabel(),
            a.getRating(), b.getRating(),
            FormatUtils.formatCompactNumber(a.getReviewCount()), FormatUtils.formatCompactNumber(b.getReviewCount()),
            a.getPriceLabel(), b.getPriceLabel(),
            FormatUtils.formatFileSize(a.getSizeBytes()), FormatUtils.formatFileSize(b.getSizeBytes()),
            a.getLanguagesCount(), b.getLanguagesCount()
        );
        binding.tvCompareSummary.setText(summary);
    }

    private void setupLocalizeTool() {
        localizationAdapter = new LocalizationAdapter();
        binding.rvLocalizeResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLocalizeResults.setAdapter(localizationAdapter);
        binding.btnCheckLocalize.setOnClickListener(v -> runLocalizationCheck());
    }

    private void runLocalizationCheck() {
        CharSequence raw = binding.etLocalizeId.getText();
        String id = raw != null ? raw.toString().trim() : "";
        if (id.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a Google Play package ID or iTunes ID", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressLocalize.setVisibility(View.VISIBLE);
        viewModel.getRepository().checkLocalization(id, items -> {
            if (!isAdded() || binding == null) return;
            binding.progressLocalize.setVisibility(View.GONE);
            localizationAdapter.submitList(items);
        });
    }

    private void setupAppAdsTool() {
        binding.btnFetchAppAds.setOnClickListener(v -> runAppAdsTxtFetch());
    }

    private void runAppAdsTxtFetch() {
        CharSequence raw = binding.etAppAdsInput.getText();
        String input = raw != null ? raw.toString().trim() : "";
        if (input.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a developer domain or App ID", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressAppAds.setVisibility(View.VISIBLE);
        binding.cardAppAdsResult.setVisibility(View.GONE);

        viewModel.getRepository().fetchAppAdsTxt(input, (AppAdsTxtReport report) -> {
            if (!isAdded() || binding == null) return;
            binding.progressAppAds.setVisibility(View.GONE);
            binding.cardAppAdsResult.setVisibility(View.VISIBLE);

            if (!report.found) {
                binding.tvAppAdsResult.setText(report.statusMessage + (report.urlChecked != null ? "\nChecked: " + report.urlChecked : ""));
                return;
            }

            StringBuilder sb = new StringBuilder();
            sb.append(report.statusMessage).append("\n");
            sb.append("URL: ").append(report.urlChecked).append("\n");
            sb.append(String.format(Locale.US, "Direct: %d  •  Reseller: %d\n\n", report.directCount, report.resellerCount));
            sb.append("Authorized Ad Networks:\n");
            for (Map.Entry<String, Integer> e : report.networkCounts.entrySet()) {
                sb.append("• ").append(e.getKey()).append(" (").append(e.getValue()).append(" entries)\n");
            }
            if (!report.sampleLines.isEmpty()) {
                sb.append("\nSample Raw Lines:\n");
                for (int i = 0; i < Math.min(6, report.sampleLines.size()); i++) {
                    sb.append(report.sampleLines.get(i)).append("\n");
                }
            }
            binding.tvAppAdsResult.setText(sb.toString().trim());
        });
    }

    private void setupAlertsTool() {
        alertHistoryAdapter = new AlertHistoryAdapter();
        binding.rvAlertHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAlertHistory.setAdapter(alertHistoryAdapter);

        viewModel.observeAlertHistory().observe(getViewLifecycleOwner(), alerts -> {
            if (binding == null) return;
            alertHistoryAdapter.submitList(alerts);
            if (alerts == null || alerts.isEmpty()) {
                binding.tvAlertsStatus.setText("No detected changes yet. Tap \"Scan Tracked Apps\" to compare your Watchlist against live stores.");
            }
        });

        binding.btnScanChanges.setOnClickListener(v -> {
            binding.progressAlertsScan.setVisibility(View.VISIBLE);
            viewModel.getRepository().scanTrackedAppsForRealChanges(summary -> {
                if (!isAdded() || binding == null) return;
                binding.progressAlertsScan.setVisibility(View.GONE);
                binding.tvAlertsStatus.setText(summary);
            });
        });

        binding.btnClearAlerts.setOnClickListener(v -> {
            viewModel.getRepository().clearAlertHistory();
            Toast.makeText(requireContext(), "Alert history cleared", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
