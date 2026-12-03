package com.example.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.databinding.ItemLocalizationRowBinding;
import com.example.model.LocalizationCheckItem;
import com.example.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LocalizationAdapter extends RecyclerView.Adapter<LocalizationAdapter.ViewHolder> {
    private final List<LocalizationCheckItem> items = new ArrayList<>();

    public void submitList(List<LocalizationCheckItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLocalizationRowBinding binding = ItemLocalizationRowBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocalizationCheckItem item = items.get(position);
        holder.b.tvCountryCode.setText(item.countryCode);
        holder.b.tvCountryName.setText(item.countryName);
        holder.b.tvLocalizedTitle.setText(item.localizedTitle);

        if (item.available) {
            holder.b.tvLocStatus.setText("Live • " + item.priceLabel);
            holder.b.tvLocStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.aso_secondary));
            if (item.rating > 0) {
                holder.b.tvLocRating.setText(String.format(Locale.US, "★ %.1f (%s)", item.rating, FormatUtils.formatCompactNumber(item.reviewCount)));
            } else {
                holder.b.tvLocRating.setText("Available");
            }
        } else {
            holder.b.tvLocStatus.setText("Unavailable");
            holder.b.tvLocStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.aso_error));
            holder.b.tvLocRating.setText("—");
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemLocalizationRowBinding b;
        ViewHolder(ItemLocalizationRowBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }
}
