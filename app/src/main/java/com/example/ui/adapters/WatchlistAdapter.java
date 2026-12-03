package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.local.WatchlistEntity;
import com.example.data.local.WatchlistEntryEntity;
import com.example.databinding.ItemWatchlistCardBinding;
import com.example.model.AppItem;
import com.example.model.StorePlatform;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WatchlistAdapter extends RecyclerView.Adapter<WatchlistAdapter.ViewHolder> {

    public interface Listener {
        void onDeleteList(WatchlistEntity list);
        void onOpenEntry(AppItem app);
        void onRemoveEntry(WatchlistEntryEntity entry);
    }

    private final List<WatchlistEntity> watchlists = new ArrayList<>();
    private final List<WatchlistEntryEntity> allEntries = new ArrayList<>();
    private final Listener listener;

    public WatchlistAdapter(Listener listener) {
        this.listener = listener;
    }

    public void updateData(List<WatchlistEntity> lists, List<WatchlistEntryEntity> entries) {
        watchlists.clear();
        if (lists != null) watchlists.addAll(lists);
        allEntries.clear();
        if (entries != null) allEntries.addAll(entries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemWatchlistCardBinding binding = ItemWatchlistCardBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WatchlistEntity list = watchlists.get(position);
        List<WatchlistEntryEntity> matching = new ArrayList<>();
        for (WatchlistEntryEntity e : allEntries) {
            if (e.listId == list.id) matching.add(e);
        }

        holder.b.tvListName.setText(list.name + " (" + matching.size() + ")");
        holder.b.tvListDesc.setText(list.description.isEmpty() ? "Custom local watchlist" : list.description);
        holder.b.btnDeleteList.setOnClickListener(v -> listener.onDeleteList(list));

        holder.b.llEntriesContainer.removeAllViews();
        if (matching.isEmpty()) {
            TextView empty = new TextView(holder.b.getRoot().getContext());
            empty.setText("No apps saved in this list yet.");
            empty.setTextSize(12f);
            empty.setPadding(0, 6, 0, 6);
            holder.b.llEntriesContainer.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(holder.b.getRoot().getContext());
        for (WatchlistEntryEntity entry : matching) {
            LinearLayout row = new LinearLayout(holder.b.getRoot().getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 8, 0, 8);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            LinearLayout info = new LinearLayout(holder.b.getRoot().getContext());
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            info.setLayoutParams(lp);

            TextView title = new TextView(holder.b.getRoot().getContext());
            title.setText(entry.appTitle);
            title.setTextSize(14f);
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);

            TextView sub = new TextView(holder.b.getRoot().getContext());
            String ratingTxt = entry.rating > 0 ? String.format(Locale.US, " • ★ %.1f", entry.rating) : "";
            sub.setText(entry.storeName + " • " + entry.developer + ratingTxt);
            sub.setTextSize(12f);

            info.addView(title);
            info.addView(sub);

            ImageButton removeBtn = new ImageButton(holder.b.getRoot().getContext());
            int minSize = (int) (48 * holder.b.getRoot().getResources().getDisplayMetrics().density);
            removeBtn.setLayoutParams(new LinearLayout.LayoutParams(minSize, minSize));
            removeBtn.setBackgroundResource(android.R.color.transparent);
            removeBtn.setImageResource(R.drawable.ic_delete);
            removeBtn.setContentDescription("Remove app from watchlist");
            removeBtn.setOnClickListener(v -> listener.onRemoveEntry(entry));

            row.addView(info);
            row.addView(removeBtn);

            row.setOnClickListener(v -> {
                AppItem item = new AppItem();
                item.setId(entry.appId);
                item.setTitle(entry.appTitle);
                item.setDeveloper(entry.developer);
                item.setStore(StorePlatform.fromString(entry.storeName));
                item.setIconUrl(entry.iconUrl);
                item.setRating(entry.rating);
                item.setReviewCount(entry.reviewCount);
                item.setStoreUrl(entry.storeUrl);
                listener.onOpenEntry(item);
            });

            View divider = new View(holder.b.getRoot().getContext());
            divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(0x22919EAB);

            holder.b.llEntriesContainer.addView(divider);
            holder.b.llEntriesContainer.addView(row);
        }
    }

    @Override
    public int getItemCount() {
        return watchlists.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemWatchlistCardBinding b;
        ViewHolder(ItemWatchlistCardBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
