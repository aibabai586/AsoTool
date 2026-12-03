package com.example.ui.detail;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.AsoSpyApplication;
import com.example.data.network.PublicAsoFetcher;
import com.example.data.repository.AsoRepository;
import com.example.databinding.ActivityAppDetailBinding;
import com.example.model.AppItem;
import com.example.model.AsoAuditReport;
import com.example.util.FormatUtils;
import com.example.util.ImageLoader;

import java.util.Locale;

public class AppDetailActivity extends AppCompatActivity {
    public static final String EXTRA_APP_ITEM = "extra_app_item";

    private ActivityAppDetailBinding binding;
    private AsoRepository repository;
    private AppItem currentApp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityAppDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        repository = ((AsoSpyApplication) getApplication()).getRepository();
        currentApp = (AppItem) getIntent().getSerializableExtra(EXTRA_APP_ITEM);
        if (currentApp == null) {
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnOpenStore.setOnClickListener(v -> openStoreUrl());
        binding.btnDetailStore.setOnClickListener(v -> openStoreUrl());
        binding.btnDetailSave.setOnClickListener(v ->
            repository.addAppToDefaultWatchlist(currentApp, listName ->
                Toast.makeText(this, "Saved to " + listName, Toast.LENGTH_SHORT).show()));

        renderApp(currentApp);

        // Fetch fresh live details from public App Store / Google Play API
        binding.progressDetail.setVisibility(View.VISIBLE);
        repository.fetchLiveAppDetails(currentApp, fresh -> {
            binding.progressDetail.setVisibility(View.GONE);
            currentApp = fresh;
            renderApp(fresh);
        });
    }

    private void renderApp(AppItem app) {
        binding.tvToolbarTitle.setText(FormatUtils.safeText(app.getTitle(), app.getId()));
        binding.tvDetailTitle.setText(FormatUtils.safeText(app.getTitle(), app.getId()));
        binding.tvDetailDeveloper.setText(FormatUtils.safeText(app.getDeveloper(), "Publisher") + " • " + app.getId());
        binding.tvDetailSource.setText(app.getStore().getLabel() + " • " + app.getSourceTag());
        ImageLoader.load(binding.ivDetailIcon, app.getIconUrl());

        StringBuilder extraMetrics = new StringBuilder();
        if (app.getMinInstalls() > 0 || app.getDailyInstalls() > 0 || app.getLastMonthInstalls() > 0) {
            extraMetrics.append(String.format(Locale.US,
                "\nInstalls: %s   •   Daily: %s   •   L.Month: %s",
                app.getMinInstalls() > 0 ? FormatUtils.formatCompactNumber(app.getMinInstalls()) : "—",
                app.getDailyInstalls() > 0 ? "+" + FormatUtils.formatCompactNumber(app.getDailyInstalls()) : "—",
                app.getLastMonthInstalls() > 0 ? FormatUtils.formatCompactNumber(app.getLastMonthInstalls()) : "—"
            ));
        }
        if (app.isRemovedFromStore()) {
            String removedStr = app.getRemovedAtMillis() > 0
                ? new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date(app.getRemovedAtMillis()))
                : "Detected Removed";
            extraMetrics.append("\nStore Status: REMOVED (").append(removedStr).append(")");
        }

        String metrics = String.format(Locale.US,
            "Category: %s\n" +
            "Rating: %s (%s reviews)\n" +
            "Price: %s   •   Version: %s\n" +
            "Size: %s   •   Updated: %s\n" +
            "Released: %s\n" +
            "Languages: %s%s%s",
            app.getCategory(),
            app.getRating() > 0 ? String.format(Locale.US, "★ %.1f", app.getRating()) : "N/A",
            FormatUtils.formatCompactNumber(app.getReviewCount()),
            app.getPriceLabel(),
            FormatUtils.safeText(app.getVersion(), "Live"),
            FormatUtils.formatFileSize(app.getSizeBytes()),
            FormatUtils.formatDateShort(app.getUpdatedDate()),
            FormatUtils.formatDateShort(app.getReleaseDate()),
            app.getLanguagesCount() > 0
                ? app.getLanguagesCount() + " (" + FormatUtils.safeText(app.getLanguagesSummary(), "Multiple") + ")"
                : "Public Storefront",
            app.getDeveloperWebsite().isEmpty() ? "" : "\nDeveloper Site: " + app.getDeveloperWebsite(),
            extraMetrics.toString()
        );
        binding.tvDetailMetrics.setText(metrics);

        AsoAuditReport report = PublicAsoFetcher.auditAppMetadata(
            app.getTitle(), app.getShortDescription(), app.getDescription());
        StringBuilder auditSb = new StringBuilder();
        auditSb.append("ASO Score: ").append(report.overallScore).append(" / 100\n");
        auditSb.append(String.format(Locale.US, "Title: %d/30 chars • Desc: %d/4000 chars\n",
            report.titleLength, report.fullDescLength));
        if (!report.topKeywords.isEmpty()) {
            auditSb.append("Top Keywords: ");
            for (int i = 0; i < Math.min(5, report.topKeywords.size()); i++) {
                if (i > 0) auditSb.append(", ");
                auditSb.append(report.topKeywords.get(i).word);
            }
            auditSb.append("\n");
        }
        for (String tip : report.recommendations) {
            auditSb.append("• ").append(tip).append("\n");
        }
        binding.tvDetailAsoAudit.setText(auditSb.toString().trim());

        String descText = FormatUtils.safeText(app.getDescription(), "No public description available.");
        if (!app.getReleaseNotes().isEmpty()) {
            descText = "What's New (v" + FormatUtils.safeText(app.getVersion(), "Live") + "):\n"
                + app.getReleaseNotes() + "\n\n---\n\n" + descText;
        }
        binding.tvDetailDescription.setText(descText);
    }

    private void openStoreUrl() {
        if (currentApp == null || currentApp.getStoreUrl().isEmpty()) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(currentApp.getStoreUrl())));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open store link", Toast.LENGTH_SHORT).show();
        }
    }
}
