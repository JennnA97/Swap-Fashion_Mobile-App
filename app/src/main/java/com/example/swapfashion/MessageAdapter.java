package com.example.swapfashion;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Draws chat bubbles (item_message.xml). Mine on the right in red, theirs on the left in white. */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    private final List<Models.Message> list = new ArrayList<>();
    private final String myId;

    public MessageAdapter(String myId) { this.myId = myId; }

    public void setItems(List<Models.Message> items) {
        list.clear();
        list.addAll(items);
        notifyDataSetChanged();
    }

    public int size() { return list.size(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Models.Message m = list.get(position);
        boolean mine = myId.equals(m.sender_id);
        h.tvBody.setText(m.body);
        h.tvBody.setBackgroundResource(mine ? R.drawable.bg_msg_sent : R.drawable.bg_msg_received);
        h.tvBody.setTextColor(ContextCompat.getColor(h.tvBody.getContext(), mine ? R.color.white : R.color.text_dark));
        // tvBody sits inside a FrameLayout, so we can push it to the left or right
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.tvBody.getLayoutParams();
        lp.gravity = mine ? Gravity.END : Gravity.START;
        h.tvBody.setLayoutParams(lp);
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvBody;
        VH(@NonNull View v) {
            super(v);
            tvBody = v.findViewById(R.id.tvBody);
        }
    }
}
