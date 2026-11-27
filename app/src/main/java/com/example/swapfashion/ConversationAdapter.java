package com.example.swapfashion;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Draws the chat list in the Inbox (item_conversation.xml). */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {

    public interface OnClick { void onClick(Models.Conversation c, String otherName); }

    private final List<Models.Conversation> list = new ArrayList<>();
    private final String myId;
    private final OnClick listener;

    public ConversationAdapter(String myId, OnClick listener) {
        this.myId = myId;
        this.listener = listener;
    }

    public void setItems(List<Models.Conversation> items) {
        list.clear();
        list.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Conversation c = list.get(position);
        String name = c.otherName(myId);
        h.tvAvatar.setText(Ui.initials(name));
        h.tvName.setText(name);
        h.tvTime.setText(Ui.timeAgo(c.last_message_at));
        h.tvLast.setText(c.last_message != null ? c.last_message : "Say hi!");
        h.tvTag.setText(c.tag);
        h.itemView.setOnClickListener(v -> listener.onClick(c, name));
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvName, tvTime, tvLast, tvTag;

        VH(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvName = v.findViewById(R.id.tvName);
            tvTime = v.findViewById(R.id.tvTime);
            tvLast = v.findViewById(R.id.tvLast);
            tvTag = v.findViewById(R.id.tvTag);
        }
    }
}
