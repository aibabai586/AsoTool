package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.data.local.MonitoredKeywordEntity;
import com.example.databinding.ItemMonitoredKeywordBinding;

import java.util.ArrayList;
import java.util.List;

public class MonitoredKeywordAdapter extends RecyclerView.Adapter<MonitoredKeywordAdapter.ViewHolder> {

    public interface Listener {
        void onKeywordClick(MonitoredKeywordEntity keyword);
        void onDeleteKeyword(MonitoredKeywordEntity keyword);
    }

    private final List<MonitoredKeywordEntity> items = new ArrayList<>();
    private final Listener listener;

    public MonitoredKeywordAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<MonitoredKeywordEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMonitoredKeywordBinding binding = ItemMonitoredKeywordBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MonitoredKeywordEntity kw = items.get(position);
        holder.b.tvKwText.setText(kw.keyword + " (" + kw.country + ")");
        holder.b.tvKwStats.setText("Difficulty: " + kw.difficultyScore + "/100 • Opportunity: " + kw.opportunityScore + "/100");
        holder.b.getRoot().setOnClickListener(v -> listener.onKeywordClick(kw));
        holder.b.btnDeleteKw.setOnClickListener(v -> listener.onDeleteKeyword(kw));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMonitoredKeywordBinding b;
        ViewHolder(ItemMonitoredKeywordBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
