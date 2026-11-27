package com.example.swapfashion;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Draws the rows of the cart list (item_cart.xml). */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {

    public interface OnDelete { void onDelete(Models.CartRow row); }

    private final List<Models.CartRow> rows = new ArrayList<>();
    private final OnDelete listener;

    public CartAdapter(OnDelete listener) { this.listener = listener; }

    public void setRows(List<Models.CartRow> list) {
        rows.clear();
        rows.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.CartRow row = rows.get(position);
        Models.Item item = row.items;
        h.tvName.setText(item.name);
        h.tvMeta.setText(item.metaText());
        h.tvTag.setText(item.modesText());
        h.tvPrice.setText(item.priceText());
        Ui.showItemImage(item, h.imgItem, h.tvPlaceholder);
        h.btnDelete.setOnClickListener(v -> listener.onDelete(row));
    }

    @Override
    public int getItemCount() { return rows.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvMeta, tvTag, tvPrice, tvPlaceholder;
        final ImageView imgItem, btnDelete;

        VH(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvTag = v.findViewById(R.id.tvTag);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvPlaceholder = v.findViewById(R.id.tvPlaceholder);
            imgItem = v.findViewById(R.id.imgItem);
            btnDelete = v.findViewById(R.id.btnDelete);
        }
    }
}
