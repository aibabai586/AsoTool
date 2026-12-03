package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.local.AlertHistoryEntity;
import com.example.databinding.ItemAlertHistoryBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertHistoryAdapter extends RecyclerView.Adapter<AlertHistoryAdapter.ViewHolder> {
    private final List<AlertHistoryEntity> items = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("MMM dd, HH:mm", Locale.US);

    public void submitList(List<AlertHistoryEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAlertHistoryBinding binding = ItemAlertHistoryBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AlertHistoryEntity alert = items.get(position);
        holder.b.tvAlertBadge.setText(alert.changeType.replace('_', ' '));
        holder.b.tvAlertTitle.setText(alert.appTitle + " (" + alert.appId + ")");
        holder.b.tvAlertSummary.setText(alert.summary);
        holder.b.tvAlertTime.setText(fmt.format(new Date(alert.detectedAt)));

        int colorRes = R.color.aso_primary;
        if ("APP_REMOVED".equals(alert.changeType)) {
            colorRes = R.color.aso_error;
        } else if ("TITLE_CHANGED".equals(alert.changeType)
            || "ICON_CHANGED".equals(alert.changeType)
            || "APP_TRANSFER".equals(alert.changeType)) {
            colorRes = R.color.aso_warning;
        } else if ("APP_UPDATED".equals(alert.changeType)
            || "RESTORED".equals(alert.changeType)
            || "REPUBLISHED".equals(alert.changeType)) {
            colorRes = R.color.aso_secondary;
        }
        holder.b.tvAlertBadge.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), colorRes));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAlertHistoryBinding b;
        ViewHolder(ItemAlertHistoryBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
