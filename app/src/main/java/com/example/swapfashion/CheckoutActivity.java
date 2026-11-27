package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** CHECKOUT screen (converted from checkout.html): pick a meetup date + time and place the order. */
public class CheckoutActivity extends AppCompatActivity {

    private static final String[] TIMES = {"9:00 AM", "10:30 AM", "12:00 PM", "1:00 PM", "3:00 PM", "4:30 PM"};
    private static final int DISABLED_TIME = 2;      // 12:00 PM is taken (like the HTML)

    private Repository repo;
    private String mode;
    private List<String> offeredIds;
    private final List<Models.CartRow> rows = new ArrayList<>();

    private final List<LocalDate> dates = new ArrayList<>();
    private final List<LinearLayout> dateViews = new ArrayList<>();
    private final List<TextView> timeViews = new ArrayList<>();
    private int selectedDate = 0;
    private int selectedTime = 3;                    // 1:00 PM

    private TextView tvScheduleText, tvPlaceOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);
        Ui.applyInsets(this, R.id.checkoutHeader, R.id.bottomBar);
        repo = new Repository(this);

        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "swap";
        offeredIds = getIntent().getStringArrayListExtra("offered_ids");
        if (offeredIds == null) offeredIds = new ArrayList<>();

        tvScheduleText = findViewById(R.id.tvScheduleText);
        tvPlaceOrder = findViewById(R.id.btnPlaceOrder);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvPlaceOrder.setText(mode.equals("swap") ? "Send Swap Offer" : "Place Order");
        tvPlaceOrder.setOnClickListener(v -> placeOrder());

        buildDates();
        buildTimes();
        updateScheduleText();

        repo.getCart(Ui.ok(this, list -> {
            rows.clear();
            rows.addAll(list);
            showCart();
        }));
    }

    // ----- items, seller and totals from the cart -----
    private void showCart() {
        LinearLayout container = findViewById(R.id.itemsContainer);
        container.removeAllViews();
        double total = 0;
        for (Models.CartRow r : rows) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_checkout_row, container, false);
            ((TextView) row.findViewById(R.id.tvName)).setText(r.items.name);
            ((TextView) row.findViewById(R.id.tvMeta)).setText(r.items.metaText());
            ((TextView) row.findViewById(R.id.tvPrice)).setText(mode.equals("swap") ? "Swap" : r.items.priceText());
            Ui.showItemImage(r.items, row.findViewById(R.id.imgItem), row.findViewById(R.id.tvPlaceholder));
            container.addView(row);
            if (r.items.price != null) total += r.items.price;
        }
        if (mode.equals("swap")) total = 0;

        int n = rows.size();
        ((TextView) findViewById(R.id.tvSubtotalLabel)).setText(
                (mode.equals("swap") ? "Items (" : "Subtotal (") + n + (n == 1 ? " item)" : " items)"));
        ((TextView) findViewById(R.id.tvSubtotal)).setText(mode.equals("swap") ? "Swap" : Models.peso(total));
        ((TextView) findViewById(R.id.tvTotal)).setText(Models.peso(total));
        ((TextView) findViewById(R.id.tvBottomTotal)).setText(Models.peso(total));

        // Seller card (first seller in the cart)
        if (!rows.isEmpty()) {
            final Models.Item first = rows.get(0).items;
            String name = first.profiles != null ? first.profiles.displayName() : "Student";
            int others = (int) rows.stream().map(r -> r.items.owner_id).distinct().count() - 1;
            ((TextView) findViewById(R.id.tvSellerAvatar)).setText(Ui.initials(name));
            ((TextView) findViewById(R.id.tvSellerName)).setText(others > 0 ? name + " +" + others + " more" : name);
            ((TextView) findViewById(R.id.tvSellerMeta)).setText("★ "
                    + (first.profiles != null ? first.profiles.ratingText() : "5.0") + " · UE Caloocan student");
            final String sellerName = name;
            findViewById(R.id.btnMessage).setOnClickListener(v ->
                    repo.openConversation(first.owner_id, mode.equals("swap") ? "Swap" : "Purchase",
                            Ui.ok(this, convId -> {
                                Intent i = new Intent(this, ChatActivity.class);
                                i.putExtra("conv_id", convId);
                                i.putExtra("name", sellerName);
                                startActivity(i);
                            })));
        }
    }

    // ----- next 5 weekdays (the HTML had fixed dates; we use real ones) -----
    private void buildDates() {
        LinearLayout dateRow = findViewById(R.id.dateRow);
        LocalDate d = LocalDate.now();
        while (dates.size() < 5) {
            d = d.plusDays(1);
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            dates.add(d);
        }
        DateTimeFormatter dow = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);
        for (int i = 0; i < dates.size(); i++) {
            LinearLayout cell = (LinearLayout) LayoutInflater.from(this).inflate(R.layout.view_date_chip, dateRow, false);
            ((TextView) cell.findViewById(R.id.tvDow)).setText(dates.get(i).format(dow));
            ((TextView) cell.findViewById(R.id.tvDay)).setText(String.valueOf(dates.get(i).getDayOfMonth()));
            final int index = i;
            cell.setOnClickListener(v -> { selectedDate = index; styleChips(); updateScheduleText(); });
            dateRow.addView(cell);
            dateViews.add(cell);
        }
        ((TextView) findViewById(R.id.tvMonthLabel)).setText("Date · "
                + dates.get(0).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
        styleChips();
    }

    private void buildTimes() {
        GridLayout grid = findViewById(R.id.timeGrid);
        for (int i = 0; i < TIMES.length; i++) {
            TextView t = new TextView(this);
            t.setText(TIMES[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize(13);
            t.setPadding(0, dp(12), 0, dp(12));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            t.setLayoutParams(lp);
            final int index = i;
            if (i != DISABLED_TIME) {
                t.setOnClickListener(v -> { selectedTime = index; styleChips(); updateScheduleText(); });
            }
            grid.addView(t);
            timeViews.add(t);
        }
        styleChips();
    }

    // selectDate() / selectTime() highlighting in app.js
    private void styleChips() {
        int white = ContextCompat.getColor(this, R.color.white);
        int dark = ContextCompat.getColor(this, R.color.text_dark);
        for (int i = 0; i < dateViews.size(); i++) {
            boolean on = i == selectedDate;
            LinearLayout cell = dateViews.get(i);
            cell.setBackgroundResource(on ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
            ((TextView) cell.findViewById(R.id.tvDow)).setTextColor(on ? white : ContextCompat.getColor(this, R.color.text_soft));
            ((TextView) cell.findViewById(R.id.tvDay)).setTextColor(on ? white : dark);
        }
        for (int i = 0; i < timeViews.size(); i++) {
            TextView t = timeViews.get(i);
            if (i == DISABLED_TIME) {
                t.setBackgroundResource(R.drawable.bg_chip_disabled);
                t.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
                t.setPaintFlags(t.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                t.setBackgroundResource(i == selectedTime ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
                t.setTextColor(i == selectedTime ? white : dark);
            }
        }
    }

    private void updateScheduleText() {
        String d = dates.get(selectedDate).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH));
        tvScheduleText.setText(d + " · " + TIMES[selectedTime] + " · UE Caloocan");
    }

    // ----- placeOrder() in app.js -----
    private void placeOrder() {
        if (rows.isEmpty()) {
            Ui.toast(this, "Your cart is empty");
            return;
        }
        final String dateIso = dates.get(selectedDate).toString();           // 2026-11-23
        final String time = TIMES[selectedTime];
        final String prettyDate = dates.get(selectedDate)
                .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH));

        List<String> itemIds = new ArrayList<>();
        for (Models.CartRow r : rows) itemIds.add(r.item_id);

        tvPlaceOrder.setEnabled(false);
        repo.placeOrder(itemIds, offeredIds, mode, dateIso, time, new SupabaseClient.Callback<Integer>() {
            @Override public void onSuccess(Integer orders) {
                new AlertDialog.Builder(CheckoutActivity.this)
                        .setTitle(mode.equals("swap") ? "Swap offer sent!" : "Order placed!")
                        .setMessage("Meetup: " + prettyDate + " at " + time + "\nLocation: UE Caloocan\n\nSee you there, Warrior!")
                        .setCancelable(false)
                        .setPositiveButton("OK", (d, w) -> {
                            Intent i = new Intent(CheckoutActivity.this, HomeActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(i);
                        })
                        .show();
            }
            @Override public void onError(String message) {
                tvPlaceOrder.setEnabled(true);
                Ui.toast(CheckoutActivity.this, message);
            }
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
