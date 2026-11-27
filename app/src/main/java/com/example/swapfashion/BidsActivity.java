package com.example.swapfashion;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/** BIDS screen: tab 1 = bids I placed, tab 2 = bids on MY items. The highest bid wins when time runs out. */
public class BidsActivity extends AppCompatActivity {

    private Repository repo;
    private boolean received = false;
    private LinearLayout list;
    private TextView tabA, tabB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, 0);
        repo = new Repository(this);

        ((TextView) findViewById(R.id.tvScreenTitle)).setText("My Bids");
        ((TextView) findViewById(R.id.tvScreenSub)).setText("Auction bids you placed and bids on your items");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tabRow).setVisibility(View.VISIBLE);
        list = findViewById(R.id.listContainer);
        tabA = findViewById(R.id.tabA);
        tabB = findViewById(R.id.tabB);
        tabA.setText("My bids");
        tabB.setText("On my items");
        tabA.setOnClickListener(v -> { received = false; load(); });
        tabB.setOnClickListener(v -> { received = true; load(); });
        load();
    }

    private void load() {
        tabA.setBackgroundResource(received ? R.drawable.bg_toggle_inactive : R.drawable.bg_toggle_active);
        tabB.setBackgroundResource(received ? R.drawable.bg_toggle_active : R.drawable.bg_toggle_inactive);
        tabA.setTextColor(getColor(received ? R.color.text_soft : R.color.white));
        tabB.setTextColor(getColor(received ? R.color.white : R.color.text_soft));
        // close finished auctions first, then show the list
        repo.finalizeAuctions(new SupabaseClient.Callback<Void>() {
            @Override public void onSuccess(Void r) { repo.getBids(received, Ui.ok(BidsActivity.this, BidsActivity.this::show)); }
            @Override public void onError(String m) { repo.getBids(received, Ui.ok(BidsActivity.this, BidsActivity.this::show)); }
        });
    }

    private void show(List<Models.Bid> bids) {
        list.removeAllViews();
        if (bids.isEmpty()) {
            list.addView(text("No bids yet.", 14, R.color.text_soft, false));
            return;
        }
        for (Models.Bid b : bids) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card_plain);
            card.setPadding(40, 36, 40, 36);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = 28;
            card.setLayoutParams(lp);

            String itemName = b.items != null ? b.items.name : "Item";
            card.addView(text(itemName, 15, R.color.text_dark, true));
            card.addView(text((received ? "Bid: " : "Your bid: ") + Models.peso(b.amount), 14, R.color.red_primary, true));
            if (received && b.bidder != null) card.addView(text("From " + b.bidder.displayName(), 12, R.color.text_soft, false));
            card.addView(text(statusText(b.status) + " · " + Ui.timeAgo(b.created_at), 12, R.color.text_soft, false));
            final String other = received ? b.bidder_id : b.seller_id;
            LinearLayout row = AdminUi.buttonRow(this);
            row.addView(AdminUi.button(this, "Message", false, () -> ChatLauncher.open(this, repo, other, "Purchase")));
            card.addView(row);
            list.addView(card);
        }
    }

    private String statusText(String status) {
        if ("accepted".equals(status)) return received ? "Won by this bidder" : "WON - the item is in your cart";
        if ("declined".equals(status)) return received ? "Outbid" : "Lost - someone bid higher";
        return "Active - waiting for the auction to end";
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(getColor(color));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(0, 4, 0, 4);
        return t;
    }
}
