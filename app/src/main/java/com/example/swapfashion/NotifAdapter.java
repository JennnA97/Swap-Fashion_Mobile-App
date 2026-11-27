package com.example.swapfashion;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Draws notifications grouped under "Today" / "Yesterday" / "Earlier" headers. */
public class NotifAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0, TYPE_NOTIF = 1;

    public interface OnNotifClick { void onClick(Models.Notif n); }
    private final OnNotifClick listener;
    public NotifAdapter(OnNotifClick listener) { this.listener = listener; }

    // each entry is either a String (header text) or a Models.Notif
    private final List<Object> rows = new ArrayList<>();

    public void setItems(List<Models.Notif> notifs) {
        rows.clear();
        String lastSection = null;
        for (Models.Notif n : notifs) {
            String section = Ui.daySection(n.created_at);
            if (!section.equals(lastSection)) {
                rows.add(section);
                lastSection = section;
            }
            rows.add(n);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position) instanceof String ? TYPE_HEADER : TYPE_NOTIF;
    }

    @NonNull @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderVH(inf.inflate(R.layout.item_section_label, parent, false));
        }
        return new NotifVH(inf.inflate(R.layout.item_notif, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object row = rows.get(position);
        if (holder instanceof HeaderVH) {
            ((HeaderVH) holder).tv.setText((String) row);
            return;
        }
        Models.Notif n = (Models.Notif) row;
        NotifVH h = (NotifVH) holder;
        h.tvTitle.setText(n.title);
        h.tvBody.setText(n.body);
        h.tvTime.setText(Ui.timeAgo(n.created_at));
        h.tvIcon.setText(iconFor(n));
        h.unreadDot.setVisibility(n.is_read ? View.GONE : View.VISIBLE);
        h.card.setBackgroundResource(n.is_read ? R.drawable.bg_card : R.drawable.bg_card_unread);
        h.itemView.setOnClickListener(v -> listener.onClick(n));
    }

    static String iconFor(Models.Notif n) {
        String t = n.title.toLowerCase();
        if (t.contains("declined")) return "❌";
        if (t.contains("meetup")) return "🤝";
        if (t.contains("accepted") || t.contains("complete") || t.contains("confirmed")) return "✅";
        return "swap".equals(n.type) ? "🔄" : "bid".equals(n.type) ? "🏷️" : "🛍️";
    }

    @Override
    public int getItemCount() { return rows.size(); }

    static class HeaderVH extends RecyclerView.ViewHolder {
        final TextView tv;
        HeaderVH(@NonNull View v) { super(v); tv = (TextView) v; }
    }

    static class NotifVH extends RecyclerView.ViewHolder {
        final View card, unreadDot;
        final TextView tvTitle, tvBody, tvTime, tvIcon;
        NotifVH(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.notifCard);
            unreadDot = v.findViewById(R.id.unreadDot);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvBody = v.findViewById(R.id.tvBody);
            tvTime = v.findViewById(R.id.tvTime);
            tvIcon = v.findViewById(R.id.tvIcon);
        }
    }
}
