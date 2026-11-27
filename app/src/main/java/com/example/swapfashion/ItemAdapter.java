package com.example.swapfashion;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Draws the item cards (item_card.xml) in the Home and Category grids. */
public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.VH> {

    public interface OnItemClick { void onClick(Models.Item item); }

    private final List<Models.Item> items = new ArrayList<>();
    private final OnItemClick listener;

    public ItemAdapter(OnItemClick listener) { this.listener = listener; }

    public void setItems(List<Models.Item> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Item item = items.get(position);
        h.tvName.setText(item.name);
        h.tvMeta.setText(item.metaText());
        h.tvPrice.setText(item.priceText());

        int red = ContextCompat.getColor(h.itemView.getContext(), R.color.red_primary);
        int white = ContextCompat.getColor(h.itemView.getContext(), R.color.white);
        if (item.isBuy()) {
            h.tvBadge.setText(item.modesText());
            h.tvBadge.setBackgroundResource(R.drawable.bg_badge_buy);
            h.tvBadge.setTextColor(white);
            h.tvPrice.setTextSize(14);
        } else {
            h.tvBadge.setText(item.modesText());
            h.tvBadge.setBackgroundResource(R.drawable.bg_badge_swap);
            h.tvBadge.setTextColor(red);
            h.tvPrice.setTextSize(12);
        }
        Ui.showItemImage(item, h.imgItem, h.tvPlaceholder);
        h.itemView.setOnClickListener(v -> listener.onClick(item));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvMeta, tvPrice, tvBadge, tvPlaceholder;
        final ImageView imgItem;

        VH(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvBadge = v.findViewById(R.id.tvBadge);
            tvPlaceholder = v.findViewById(R.id.tvPlaceholder);
            imgItem = v.findViewById(R.id.imgItem);
        }
    }
}
