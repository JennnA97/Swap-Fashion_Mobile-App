package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/** NOTIFICATIONS screen (converted from notifications.html). */
public class NotificationsActivity extends AppCompatActivity {

    private Repository repo;
    private NotifAdapter adapter;
    private final List<Models.Notif> all = new ArrayList<>();
    private String filter = "all";                // all / purchase / swap
    private TextView[] chips;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        Ui.applyInsets(this, R.id.notifHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.NOTIF);
        repo = new Repository(this);

        tvEmpty = findViewById(R.id.tvEmpty);
        chips = new TextView[]{findViewById(R.id.chipAll), findViewById(R.id.chipPurchases), findViewById(R.id.chipSwaps)};
        chips[0].setOnClickListener(v -> setFilter("all"));
        chips[1].setOnClickListener(v -> setFilter("purchase"));
        chips[2].setOnClickListener(v -> setFilter("swap"));
        findViewById(R.id.btnMarkRead).setOnClickListener(v ->
                repo.markAllNotificationsRead(Ui.ok(this, r -> load())));

        RecyclerView rv = findViewById(R.id.rvNotifs);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotifAdapter(this::openNotification);
        rv.setAdapter(adapter);
        setFilter("all");
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        repo.getNotifications(Ui.ok(this, list -> {
            all.clear();
            all.addAll(list);
            applyFilter();
        }));
    }

    // filterNotifs() in app.js
    private void setFilter(String f) {
        filter = f;
        String[] keys = {"all", "purchase", "swap"};
        for (int i = 0; i < chips.length; i++) {
            boolean on = keys[i].equals(f);
            chips[i].setBackgroundResource(on ? R.drawable.bg_filter_on : R.drawable.bg_filter_off);
            chips[i].setTextColor(ContextCompat.getColor(this, on ? R.color.white : R.color.text_soft));
        }
        applyFilter();
    }

    private void applyFilter() {
        List<Models.Notif> shown = new ArrayList<>();
        for (Models.Notif n : all) {
            if (filter.equals("all") || filter.equals(n.type)) shown.add(n);
        }
        adapter.setItems(shown);
        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Tap a notification: read it in full and jump to the chat, the item or your bids.
    private void openNotification(Models.Notif n) {
        if (!n.is_read) repo.markNotificationRead(n.id, Ui.ok(this, r -> load()));

        BottomSheetDialog dlg = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_notification, null);
        ((TextView) v.findViewById(R.id.nIcon)).setText(NotifAdapter.iconFor(n));
        ((TextView) v.findViewById(R.id.nTitle)).setText(n.title);
        ((TextView) v.findViewById(R.id.nTime)).setText(Ui.timeAgo(n.created_at));
        ((TextView) v.findViewById(R.id.nBody)).setText(n.body);

        View btnMsg = v.findViewById(R.id.nBtnMessage);
        if (n.related_user != null) {
            btnMsg.setVisibility(View.VISIBLE);
            btnMsg.setOnClickListener(x -> {
                dlg.dismiss();
                ChatLauncher.open(this, repo, n.related_user, "swap".equals(n.type) ? "Swap" : "Purchase");
            });
        }
        View btnItem = v.findViewById(R.id.nBtnItem);
        if (n.item_id != null) {
            btnItem.setVisibility(View.VISIBLE);
            btnItem.setOnClickListener(x -> {
                dlg.dismiss();
                Intent i = new Intent(this, ItemDetailsActivity.class);
                i.putExtra("item_id", n.item_id);
                startActivity(i);
            });
        }
        View btnBids = v.findViewById(R.id.nBtnBids);
        if ("bid".equals(n.type)) {
            btnBids.setVisibility(View.VISIBLE);
            btnBids.setOnClickListener(x -> {
                dlg.dismiss();
                startActivity(new Intent(this, BidsActivity.class));
            });
        }
        v.findViewById(R.id.nBtnClose).setOnClickListener(x -> dlg.dismiss());
        dlg.setContentView(v);
        dlg.show();
    }
}
