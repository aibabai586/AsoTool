package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.databinding.ItemPublicSourceBinding;
import com.example.model.PublicSourceInfo;

import java.util.ArrayList;
import java.util.List;

public class PublicSourceAdapter extends RecyclerView.Adapter<PublicSourceAdapter.ViewHolder> {
    private final List<PublicSourceInfo> items = new ArrayList<>();

    public PublicSourceAdapter(List<PublicSourceInfo> initial) {
        if (initial != null) items.addAll(initial);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPublicSourceBinding binding = ItemPublicSourceBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PublicSourceInfo info = items.get(position);
        holder.b.tvSourceTitle.setText(info.title);
        holder.b.tvSourceBadge.setText(info.badgeText);
        holder.b.tvSourceEndpoint.setText(info.endpoint);
        holder.b.tvSourceDesc.setText(info.description);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPublicSourceBinding b;
        ViewHolder(ItemPublicSourceBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
