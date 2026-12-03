package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.databinding.ItemAppCardBinding;
import com.example.model.AppItem;
import com.example.util.FormatUtils;
import com.example.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppAdapter extends RecyclerView.Adapter<AppAdapter.ViewHolder> {

    public interface OnAppClickListener {
        void onAppClick(AppItem app);
        void onSaveClick(AppItem app);
    }

    private final List<AppItem> items = new ArrayList<>();
    private final OnAppClickListener listener;
    private final boolean showRank;

    public AppAdapter(boolean showRank, OnAppClickListener listener) {
        this.showRank = showRank;
        this.listener = listener;
    }

    public void submitList(List<AppItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAppCardBinding binding = ItemAppCardBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppItem app = items.get(position);
        holder.bind(app, showRank, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAppCardBinding b;

        ViewHolder(ItemAppCardBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(AppItem app, boolean showRank, OnAppClickListener listener) {
            if (showRank && app.getRankPosition() > 0) {
                b.tvRank.setVisibility(View.VISIBLE);
                b.tvRank.setText("#" + app.getRankPosition());
            } else {
                b.tvRank.setVisibility(View.GONE);
            }

            b.tvTitle.setText(FormatUtils.safeText(app.getTitle(), app.getId()));
            b.tvDeveloper.setText(FormatUtils.safeText(app.getDeveloper(), "Publisher") + " • " + app.getCategory());
            String badge = app.getSourceTag().contains("-Only") ? app.getSourceTag() : app.getStore().getShortLabel();
            b.tvStoreBadge.setText(badge);

            if (app.getRating() > 0) {
                b.tvRating.setVisibility(View.VISIBLE);
                String revStr = app.getReviewCount() > 0
                    ? " (" + FormatUtils.formatCompactNumber(app.getReviewCount()) + ")"
                    : "";
                b.tvRating.setText(String.format(Locale.US, "★ %.1f%s", app.getRating(), revStr));
            } else {
                b.tvRating.setVisibility(View.GONE);
            }

            b.tvPrice.setText(app.getPriceLabel());

            if (!app.getExtraStatsSummary().isEmpty()) {
                b.tvExtraStats.setVisibility(View.VISIBLE);
                b.tvExtraStats.setText(app.getExtraStatsSummary());
                b.tvExtraStats.setTextColor(androidx.core.content.ContextCompat.getColor(
                    b.getRoot().getContext(),
                    app.isRemovedFromStore() ? com.example.R.color.aso_error : com.example.R.color.aso_primary));
            } else {
                b.tvExtraStats.setVisibility(View.GONE);
            }

            ImageLoader.load(b.ivIcon, app.getIconUrl());

            b.getRoot().setOnClickListener(v -> {
                if (listener != null) listener.onAppClick(app);
            });
            b.btnSave.setOnClickListener(v -> {
                if (listener != null) listener.onSaveClick(app);
            });
        }
    }
}
