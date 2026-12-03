package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.databinding.ItemTrendingAppBinding;
import com.example.model.AppItem;
import com.example.model.GrowthSignal;
import com.example.model.TrendingAppItem;
import com.example.util.FormatUtils;
import com.example.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TrendingAdapter extends RecyclerView.Adapter<TrendingAdapter.ViewHolder> {

    public interface Listener {
        void onAppClick(AppItem app);
        void onSaveClick(AppItem app);
    }

    private final List<TrendingAppItem> items = new ArrayList<>();
    private final Listener listener;

    public TrendingAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<TrendingAppItem> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTrendingAppBinding binding = ItemTrendingAppBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTrendingAppBinding b;

        ViewHolder(ItemTrendingAppBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(TrendingAppItem item, Listener listener) {
            AppItem app = item.app;
            b.tvTrendingRank.setText("#" + item.dynamicRank);
            b.tvTrendingTitle.setText(FormatUtils.safeText(app.getTitle(), app.getId()));
            b.tvTrendingDeveloper.setText(FormatUtils.safeText(app.getDeveloper(), "Publisher") + " • " + app.getCategory());
            b.tvTrendingStore.setText(app.getStore().getShortLabel());
            b.tvTrendingSignal.setText(item.primarySignal.getLabel());

            int signalColorRes = R.color.aso_secondary;
            if (item.primarySignal == GrowthSignal.DECLINING) {
                signalColorRes = R.color.aso_error;
            } else if (item.primarySignal == GrowthSignal.EARLY_WINNER
                || item.primarySignal == GrowthSignal.BIG_LAUNCH
                || item.primarySignal == GrowthSignal.BREAKOUT) {
                signalColorRes = R.color.aso_primary;
            } else if (item.primarySignal == GrowthSignal.COMEBACK) {
                signalColorRes = R.color.aso_warning;
            }
            b.tvTrendingSignal.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), signalColorRes));

            String growthText;
            double absGrowth = Math.abs(item.growthScore);
            String sign = item.growthScore >= 0 ? "+" : "-";
            if (absGrowth >= 1000.0) {
                growthText = String.format(Locale.US, "%s%.1fK%%", sign, absGrowth / 1000.0);
            } else {
                growthText = String.format(Locale.US, "%s%.1f%%", sign, absGrowth);
            }
            b.tvTrendingGrowth.setText(growthText);
            b.tvTrendingGrowth.setTextColor(ContextCompat.getColor(
                b.getRoot().getContext(),
                item.growthScore >= 0 ? R.color.aso_secondary : R.color.aso_error));

            StringBuilder meta = new StringBuilder();
            if (app.getMinInstalls() > 0) {
                meta.append(FormatUtils.formatCompactNumber(app.getMinInstalls())).append(" inst");
            }
            if (app.getDailyInstalls() > 0) {
                if (meta.length() > 0) meta.append(" • ");
                meta.append("+").append(FormatUtils.formatCompactNumber(app.getDailyInstalls())).append("/day");
            }
            if (app.getRating() > 0) {
                if (meta.length() > 0) meta.append(" • ");
                meta.append(String.format(Locale.US, "★ %.1f", app.getRating()));
                if (app.getReviewCount() > 0) {
                    meta.append(" (").append(FormatUtils.formatCompactNumber(app.getReviewCount())).append(")");
                }
            } else if (meta.length() == 0) {
                meta.append(app.getPriceLabel());
            }
            String launched = FormatUtils.formatDateShort(app.getReleaseDate());
            if (!"—".equals(launched)) {
                if (meta.length() > 0) meta.append(" • ");
                meta.append(launched);
            }
            if (!app.isFree()) {
                meta.append(" • ").append(app.getPriceLabel());
            }
            b.tvTrendingMeta.setText(meta.toString());

            ImageLoader.load(b.ivTrendingIcon, app.getIconUrl());

            b.getRoot().setOnClickListener(v -> {
                if (listener != null) listener.onAppClick(app);
            });
            b.btnTrendingSave.setOnClickListener(v -> {
                if (listener != null) listener.onSaveClick(app);
            });
        }
    }
}
