package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.time.Duration;
import java.time.OffsetDateTime;

/** ITEM DETAILS screen (converted from itemDetails.html). */
public class ItemDetailsActivity extends AppCompatActivity {

    private Repository repo;
    private Models.Item item;
    private TextView tvCartBadge;

    // --- auction state ---
    private String how = "buy";                       // "buy", "swap" or "bid"
    private Models.BidInfo bidInfo;
    private long endsAtMillis = 0;
    private double bidAmount = 0;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { updateCountdown(); ticker.postDelayed(this, 1000); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_details);
        Ui.applyInsets(this, R.id.detailsHeader, R.id.actionBar);
        Ui.setHeaderHeight(this, R.id.imageArea, 0.34f, 200, 320);
        repo = new Repository(this);

        tvCartBadge = findViewById(R.id.tvCartBadge);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCart).setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        String itemId = getIntent().getStringExtra("item_id");
        repo.getItem(itemId, Ui.ok(this, this::showItem));
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.getCartCount(Ui.ok(this, n -> {
            tvCartBadge.setText(String.valueOf(n));
            tvCartBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        }));
    }

    private void showItem(Models.Item it) {
        item = it;
        ((TextView) findViewById(R.id.tvItemTitle)).setText(it.name);
        TextView tvPrice = findViewById(R.id.tvItemPrice);
        tvPrice.setText(it.priceText());
        tvPrice.setTextSize(it.isBuy() ? 20 : 16);
        ((TextView) findViewById(R.id.tvItemCategory)).setText(it.categoryLabel());
        ((TextView) findViewById(R.id.tvSize)).setText(it.size);
        ((TextView) findViewById(R.id.tvDescription)).setText(
                it.description != null && !it.description.isEmpty() ? it.description : "No description provided.");

        TextView badge = findViewById(R.id.tvBadge);
        badge.setText(it.modesText());
        badge.setBackgroundResource(it.isBuy() ? R.drawable.bg_badge_buy : R.drawable.bg_badge_swap);
        badge.setTextColor(ContextCompat.getColor(this, it.isBuy() ? R.color.white : R.color.red_primary));

        Ui.showItemImage(it, (ImageView) findViewById(R.id.imgItem), (TextView) findViewById(R.id.tvPlaceholder));

        String sellerName = it.profiles != null ? it.profiles.displayName() : "Student";
        ((TextView) findViewById(R.id.tvSellerAvatar)).setText(Ui.initials(sellerName));
        ((TextView) findViewById(R.id.tvSellerName)).setText(sellerName);
        ((TextView) findViewById(R.id.tvSellerMeta)).setText(
                "★ " + (it.profiles != null ? it.profiles.ratingText() : "5.0") + " · UE Caloocan student");

        boolean mine = it.owner_id.equals(repo.myId());
        findViewById(R.id.actionBar).setVisibility(mine ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnMessage).setVisibility(mine ? View.GONE : View.VISIBLE);

        findViewById(R.id.btnMessage).setOnClickListener(v ->
                repo.openConversation(it.owner_id, it.isBuy() ? "Purchase" : "Swap", Ui.ok(this, convId -> {
                    Intent i = new Intent(this, ChatActivity.class);
                    i.putExtra("conv_id", convId);
                    i.putExtra("name", sellerName);
                    startActivity(i);
                })));

        findViewById(R.id.btnAddCart).setOnClickListener(v ->
                repo.addToCart(it.id, Ui.ok(this, r -> {
                    Ui.toast(this, "Added to cart");
                    Intent i = new Intent(this, CartActivity.class);
                    i.putExtra("mode", "purchase");
                    startActivity(i);
                })));

        setupHow(it, mine);

        findViewById(R.id.btnOfferSwap).setOnClickListener(v ->
                repo.addToCart(it.id, Ui.ok(this, r -> {
                    Intent i = new Intent(this, CartActivity.class);
                    i.putExtra("mode", "swap");
                    startActivity(i);
                })));
    }

    // =====================================================================
    // AUCTION (Figma: Buy / Swap / Bid)
    // =====================================================================
    private void setupHow(Models.Item it, boolean mine) {
        View howBox = findViewById(R.id.howBox);
        if (mine) { howBox.setVisibility(View.GONE); return; }

        // only the modes this listing allows are shown; first allowed one is selected
        boolean buy = it.canBuy(), swap = it.canSwap(), bid = it.canBid();
        how = buy ? "buy" : swap ? "swap" : "bid";
        findViewById(R.id.optBuy).setVisibility(buy ? View.VISIBLE : View.GONE);
        findViewById(R.id.optSwap).setVisibility(swap ? View.VISIBLE : View.GONE);
        findViewById(R.id.optBid).setVisibility(bid ? View.VISIBLE : View.GONE);
        int count = (buy ? 1 : 0) + (swap ? 1 : 0) + (bid ? 1 : 0);
        howBox.setVisibility(count > 1 ? View.VISIBLE : View.GONE);   // nothing to choose when there is only one
        if (buy && it.price != null) ((TextView) findViewById(R.id.optBuy)).setText("Buy " + Models.peso(it.price));

        findViewById(R.id.optBuy).setOnClickListener(v -> { how = "buy"; renderHow(); });
        findViewById(R.id.optSwap).setOnClickListener(v -> { how = "swap"; renderHow(); });
        findViewById(R.id.optBid).setOnClickListener(v -> { how = "bid"; renderHow(); });

        findViewById(R.id.btnMinus).setOnClickListener(v -> { if (bidAmount > 10) { bidAmount -= 10; showAmount(); } });
        findViewById(R.id.btnPlus).setOnClickListener(v -> { bidAmount += 10; showAmount(); });
        findViewById(R.id.chip10).setOnClickListener(v -> { bidAmount += 10; showAmount(); });
        findViewById(R.id.chip20).setOnClickListener(v -> { bidAmount += 20; showAmount(); });
        findViewById(R.id.chip50).setOnClickListener(v -> { bidAmount += 50; showAmount(); });
        findViewById(R.id.btnPlaceBid).setOnClickListener(v -> placeBid());

        bidAmount = (it.price != null ? it.price : 0) + 20;
        showAmount();
        renderHow();
        if (!bid) return;
        repo.getBidInfo(it.id, Ui.ok(this, info -> {
            bidInfo = info;
            if (info != null && info.my_top != null) { bidAmount = info.my_top + 10; showAmount(); }
            showBidInfo();
        }));
    }

    private void renderHow() {
        int white = ContextCompat.getColor(this, R.color.white);
        int soft = ContextCompat.getColor(this, R.color.text_soft);
        style(R.id.optBuy, "buy".equals(how), white, soft);
        style(R.id.optSwap, "swap".equals(how), white, soft);
        style(R.id.optBid, "bid".equals(how), white, soft);

        boolean bid = "bid".equals(how);
        findViewById(R.id.bidPanel).setVisibility(bid ? View.VISIBLE : View.GONE);
        findViewById(R.id.bidBar).setVisibility(bid ? View.VISIBLE : View.GONE);
        findViewById(R.id.actionBar).setVisibility(bid ? View.GONE : View.VISIBLE);
        // Buy mode shows only "Add to Cart", Swap mode only "Offer Swap"
        findViewById(R.id.btnAddCart).setVisibility("swap".equals(how) ? View.GONE : View.VISIBLE);
        findViewById(R.id.btnOfferSwap).setVisibility("buy".equals(how) ? View.GONE : View.VISIBLE);
        ticker.removeCallbacks(tick);
        if (bid) ticker.post(tick);
    }

    private void style(int id, boolean active, int white, int soft) {
        TextView t = findViewById(id);
        t.setBackgroundResource(active ? R.drawable.bg_toggle_active : 0);
        t.setTextColor(active ? white : soft);
    }

    private void showAmount() {
        ((TextView) findViewById(R.id.tvBidAmount)).setText(Models.peso(bidAmount));
    }

    private void showBidInfo() {
        if (bidInfo == null) return;
        try {
            endsAtMillis = bidInfo.ends_at != null
                    ? OffsetDateTime.parse(bidInfo.ends_at).toInstant().toEpochMilli() : 0;
        } catch (Exception e) { endsAtMillis = 0; }
        ((TextView) findViewById(R.id.tvBidCount)).setText(
                bidInfo.bid_count + (bidInfo.bid_count == 1 ? " bid" : " bids") + " · amounts hidden");

        LinearLayout hist = findViewById(R.id.bidHistory);
        hist.removeAllViews();
        if (bidInfo.recent == null || bidInfo.recent.isEmpty()) {
            TextView none = new TextView(this);
            none.setText("No bids yet. Be the first!");
            none.setTextColor(ContextCompat.getColor(this, R.color.text_soft));
            none.setTextSize(13);
            hist.addView(none);
        } else {
            for (Models.BidInfo.Recent r : bidInfo.recent) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, 10, 0, 10);
                TextView name = new TextView(this);
                name.setText(r.name + "  ·  " + Ui.timeAgo(r.at));
                name.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
                name.setTextSize(13);
                name.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                TextView amt = new TextView(this);
                amt.setText("₱•••");
                amt.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
                amt.setTextSize(13);
                row.addView(name);
                row.addView(amt);
                hist.addView(row);
            }
        }
        updateCountdown();
    }

    private String remainingText() {
        long left = endsAtMillis - System.currentTimeMillis();
        if (endsAtMillis == 0) return "--:--:--";
        if (left <= 0) return "Ended";
        Duration d = Duration.ofMillis(left);
        long hours = d.toHours();
        return String.format("%02d:%02d:%02d", hours, d.toMinutes() % 60, d.getSeconds() % 60);
    }

    private void updateCountdown() {
        ((TextView) findViewById(R.id.tvCountdown)).setText(remainingText());
        boolean ended = endsAtMillis != 0 && endsAtMillis <= System.currentTimeMillis();
        TextView btn = findViewById(R.id.btnPlaceBid);
        btn.setEnabled(!ended);
        btn.setAlpha(ended ? 0.5f : 1f);
        btn.setText(ended ? "Auction ended" : "Place bid");
    }

    private void placeBid() {
        if (item == null) return;
        final double amount = bidAmount;
        repo.placeBid(item.id, amount, Ui.ok(this, r -> {
            showSuccessSheet(amount);
            repo.getBidInfo(item.id, Ui.ok(this, info -> { bidInfo = info; showBidInfo(); }));
        }));
    }

    private void showSuccessSheet(double amount) {
        BottomSheetDialog dlg = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_bid_placed, null);
        ((TextView) v.findViewById(R.id.sItem)).setText(item.name);
        ((TextView) v.findViewById(R.id.sBid)).setText(Models.peso(amount));
        ((TextView) v.findViewById(R.id.sEnds)).setText(remainingText());
        v.findViewById(R.id.btnViewBids).setOnClickListener(x -> {
            dlg.dismiss();
            startActivity(new Intent(this, BidsActivity.class));
        });
        v.findViewById(R.id.btnKeepBrowsing).setOnClickListener(x -> dlg.dismiss());
        dlg.setContentView(v);
        dlg.show();
    }
}