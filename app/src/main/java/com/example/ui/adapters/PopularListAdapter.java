package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.databinding.ItemPopularListBinding;
import com.example.model.PopularListCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PopularListAdapter extends RecyclerView.Adapter<PopularListAdapter.ViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(PopularListCategory category);
    }

    private final List<PopularListCategory> allItems = new ArrayList<>();
    private final List<PopularListCategory> visibleItems = new ArrayList<>();
    private final OnCategoryClickListener listener;

    public PopularListAdapter(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<PopularListCategory> list) {
        allItems.clear();
        if (list != null) {
            allItems.addAll(list);
        }
        filter("");
    }

    public void filter(String query) {
        visibleItems.clear();
        String q = query != null ? query.trim().toLowerCase(Locale.US) : "";
        for (PopularListCategory item : allItems) {
            if (q.isEmpty()
                || item.title.toLowerCase(Locale.US).contains(q)
                || item.subtitle.toLowerCase(Locale.US).contains(q)) {
                visibleItems.add(item);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPopularListBinding binding = ItemPopularListBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PopularListCategory item = visibleItems.get(position);
        holder.b.tvListTitle.setText(item.title);
        holder.b.tvListSubtitle.setText(item.subtitle);

        String badgeText;
        int colorRes;
        switch (item.mode) {
            case ASOSPY_COLLECTION:
                badgeText = "LIVE ASOSPY";
                colorRes = R.color.aso_secondary;
                break;
            case LIVE_NEW_APPS:
            case LIVE_NEW_GAMES:
                badgeText = "LIVE RSS";
                colorRes = R.color.aso_secondary;
                break;
            case LIVE_COUNTRY_APPS_VS_US:
            case LIVE_COUNTRY_GAMES_VS_US:
                badgeText = "LIVE CHECK";
                colorRes = R.color.aso_secondary;
                break;
            case WATCHLIST_DIFF_ALERT:
                badgeText = "WATCHLIST DIFF";
                colorRes = R.color.aso_primary;
                break;
            case NEEDS_PAID_CRAWLER:
            default:
                badgeText = "NEEDS CRAWLER";
                colorRes = R.color.aso_warning;
                break;
        }
        holder.b.tvListBadge.setText(badgeText);
        holder.b.tvListBadge.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), colorRes));
        holder.b.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onCategoryClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return visibleItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPopularListBinding b;

        ViewHolder(ItemPopularListBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
