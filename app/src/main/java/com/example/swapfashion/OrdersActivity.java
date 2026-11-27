package com.example.swapfashion;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/**
 * Opens from the Profile screen. Shows the list behind "To Pay", "To Meet", "Offered" etc.
 * Extras: mode = purchase | swap, status = pending | accepted | declined | completed | all
 * Tab 1 = orders I made (I can cancel). Tab 2 = requests on my items (I can accept / decline / complete).
 */
public class OrdersActivity extends AppCompatActivity {

    private Repository repo;
    private boolean asSeller = false;
    private String mode, status;
    private LinearLayout list;
    private TextView tabA, tabB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, 0);
        repo = new Repository(this);

        mode = getIntent().getStringExtra("mode");
        status = getIntent().getStringExtra("status");
        if (mode == null) mode = "purchase";
        if (status == null) status = "all";

        boolean swap = "swap".equals(mode);
        ((TextView) findViewById(R.id.tvScreenTitle)).setText(swap ? "My Swaps" : "My Purchases");
        ((TextView) findViewById(R.id.tvScreenSub)).setText("Showing: " + filterName());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tabRow).setVisibility(View.VISIBLE);
        list = findViewById(R.id.listContainer);
        tabA = findViewById(R.id.tabA);
        tabB = findViewById(R.id.tabB);
        tabA.setText(swap ? "My offers" : "My orders");
        tabB.setText("Requests to me");
        tabA.setOnClickListener(v -> { asSeller = false; load(); });
        tabB.setOnClickListener(v -> { asSeller = true; load(); });
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) load();
    }

    private String filterName() {
        boolean swap = "swap".equals(mode);
        switch (status) {
            case "pending":   return swap ? "Offered" : "To Pay";
            case "accepted":  return "To Meet";
            case "declined":  return "Declined";
            case "completed": return "Completed";
            default:          return "Everything";
        }
    }

    private void load() {
        tabA.setBackgroundResource(asSeller ? R.drawable.bg_toggle_inactive : R.drawable.bg_toggle_active);
        tabB.setBackgroundResource(asSeller ? R.drawable.bg_toggle_active : R.drawable.bg_toggle_inactive);
        tabA.setTextColor(getColor(asSeller ? R.color.text_soft : R.color.white));
        tabB.setTextColor(getColor(asSeller ? R.color.white : R.color.text_soft));
        repo.getOrders(asSeller, Ui.ok(this, this::show));
    }

    private void show(List<Models.Order> orders) {
        list.removeAllViews();
        int shown = 0;
        for (Models.Order o : orders) {
            if (!mode.equals(o.mode)) continue;
            if (!"all".equals(status) && !status.equals(o.status)) continue;
            shown++;
            list.addView(card(o));
        }
        if (shown == 0) list.addView(text("Nothing here yet.", 14, R.color.text_soft, false));
    }

    private View card(final Models.Order o) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_plain);
        card.setPadding(40, 36, 40, 36);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 28;
        card.setLayoutParams(lp);

        StringBuilder names = new StringBuilder();
        if (o.order_items != null) {
            for (Models.OrderLine l : o.order_items) {
                if (l.items == null) continue;
                if (names.length() > 0) names.append(", ");
                names.append(l.items.name);
                if ("offered".equals(l.role)) names.append(" (offered)");
            }
        }
        card.addView(text(names.length() == 0 ? "Item" : names.toString(), 15, R.color.text_dark, true));
        Models.Profile who = asSeller ? o.buyer : o.seller;
        card.addView(text((asSeller ? "From " : "With ") + (who != null ? who.displayName() : "a student"),
                12, R.color.text_soft, false));
        card.addView(text(o.statusLabel() + " · " + Ui.timeAgo(o.created_at), 13, R.color.red_primary, true));

        final String otherId = asSeller ? o.buyer_id : o.seller_id;
        LinearLayout row = AdminUi.buttonRow(this);
        boolean open = "pending".equals(o.status) || "accepted".equals(o.status);
        if (asSeller) {
            if ("pending".equals(o.status)) {
                row.addView(AdminUi.button(this, "Accept", true, () -> confirm(o, "accept", "Accept this request?")));
                row.addView(AdminUi.button(this, "Decline", false, () -> confirm(o, "decline", "Decline this request?")));
            } else if ("accepted".equals(o.status)) {
                row.addView(AdminUi.button(this, "Mark completed", true, () -> confirm(o, "complete", "Mark as completed?")));
            }
        }
        if (open) {
            row.addView(AdminUi.button(this, "Cancel", false, () -> confirm(o, "cancel", "Cancel this order? The item goes back on sale.")));
        }
        row.addView(AdminUi.button(this, "Message", false, () -> ChatLauncher.open(this, repo, otherId, "Purchase")));
        card.addView(row);
        return card;
    }

    private void confirm(final Models.Order o, final String action, String question) {
        new AlertDialog.Builder(this)
                .setMessage(question)
                .setNegativeButton("No", null)
                .setPositiveButton("Yes", (d, w) ->
                        repo.orderAction(o.id, action, Ui.ok(this, r -> {
                            Ui.toast(this, "Done");
                            load();
                        })))
                .show();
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
