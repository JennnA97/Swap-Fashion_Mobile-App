package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** CART screen (converted from cart.html). Has two modes: Purchase and Swap. */
public class CartActivity extends AppCompatActivity {

    private Repository repo;
    private CartAdapter adapter;
    private final List<Models.CartRow> rows = new ArrayList<>();
    private final List<String> offeredIds = new ArrayList<>();
    private final List<String> offeredNames = new ArrayList<>();
    private String mode = "swap";   // "purchase" or "swap"

    private TextView modePurchase, modeSwap, modeHint, offerTitle, offerSub, tvEmpty;
    private TextView summaryCount, summarySubtotal, summaryTotal, barLabel, barCount, checkoutBtn;
    private View offerBox, orderSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);
        Ui.applyInsets(this, R.id.cartHeader, R.id.checkoutBar);
        repo = new Repository(this);

        String m = getIntent().getStringExtra("mode");
        if ("purchase".equals(m)) mode = m;

        modePurchase = findViewById(R.id.modePurchase);
        modeSwap = findViewById(R.id.modeSwap);
        modeHint = findViewById(R.id.modeHint);
        offerBox = findViewById(R.id.offerBox);
        offerTitle = findViewById(R.id.offerTitle);
        offerSub = findViewById(R.id.offerSub);
        orderSummary = findViewById(R.id.orderSummary);
        summaryCount = findViewById(R.id.summaryCount);
        summarySubtotal = findViewById(R.id.summarySubtotal);
        summaryTotal = findViewById(R.id.summaryTotal);
        barLabel = findViewById(R.id.barLabel);
        barCount = findViewById(R.id.barCount);
        checkoutBtn = findViewById(R.id.checkoutBtn);
        tvEmpty = findViewById(R.id.tvEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnClear).setOnClickListener(v -> confirmClear());
        modePurchase.setOnClickListener(v -> { mode = "purchase"; render(); });
        modeSwap.setOnClickListener(v -> { mode = "swap"; render(); });
        offerBox.setOnClickListener(v -> chooseOfferedItems());
        checkoutBtn.setOnClickListener(v -> next());

        RecyclerView rv = findViewById(R.id.rvCart);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        adapter = new CartAdapter(row -> repo.removeFromCart(row.id, Ui.ok(this, r -> loadCart())));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCart();
    }

    private void loadCart() {
        repo.getCart(Ui.ok(this, list -> {
            rows.clear();
            rows.addAll(list);
            adapter.setRows(rows);
            render();
        }));
    }

    private void confirmClear() {
        if (rows.isEmpty()) return;
        new AlertDialog.Builder(this)
                .setMessage("Remove all items from your cart?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove all", (d, w) -> repo.clearCart(Ui.ok(this, r -> loadCart())))
                .show();
    }

    // ----- shows/hides things depending on the mode (setMode() + updateCartCount() in app.js) -----
    private void render() {
        int count = rows.size();
        double total = 0;
        for (Models.CartRow r : rows) if (r.items.price != null) total += r.items.price;

        int red = ContextCompat.getColor(this, R.color.red_primary);
        int soft = ContextCompat.getColor(this, R.color.text_soft);
        int white = ContextCompat.getColor(this, R.color.white);
        styleTab(modePurchase, "purchase".equals(mode), white, soft);
        styleTab(modeSwap, "swap".equals(mode), white, soft);

        tvEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        String itemsText = count + (count == 1 ? " item" : " items");

        boolean swapMode = "swap".equals(mode);
        if (swapMode) {
            offerBox.setVisibility(View.VISIBLE);
            orderSummary.setVisibility(View.GONE);
            modeHint.setText("Offer one of your own items. The owner will accept or decline.");
            if (offeredIds.isEmpty()) {
                offerTitle.setText("Offer an item/s");
                offerSub.setText("Choose what you want to swap for these " + count + " items");
            } else {
                offerTitle.setText("Offering " + offeredIds.size() + (offeredIds.size() == 1 ? " item" : " items"));
                offerSub.setText(android.text.TextUtils.join(", ", offeredNames) + "\n(tap to change)");
            }
            barLabel.setText("Items");
            barCount.setText(itemsText);
            checkoutBtn.setText("Continue to swap");
        } else {
            offerBox.setVisibility(View.GONE);
            orderSummary.setVisibility(View.VISIBLE);
            modeHint.setText("Pay for your items, then meet the seller on campus.");
            summaryCount.setText(String.valueOf(count));
            summarySubtotal.setText(Models.peso(total));
            summaryTotal.setText(Models.peso(total));
            barLabel.setText("Total");
            barCount.setText(Models.peso(total));
            checkoutBtn.setText("Checkout");
        }
    }

    private void styleTab(TextView t, boolean active, int white, int soft) {
        t.setBackgroundResource(active ? R.drawable.bg_toggle_active : R.drawable.bg_toggle_inactive);
        t.setTextColor(active ? white : soft);
    }

    // ----- "Offer an item/s": pick from your own listings -----
    private void chooseOfferedItems() {
        repo.getMyItems(Ui.ok(this, mine -> {
            if (mine.isEmpty()) {
                Ui.toast(this, "You have no listings yet. Add a listing first!");
                return;
            }
            final String[] names = new String[mine.size()];
            final boolean[] checked = new boolean[mine.size()];
            for (int i = 0; i < mine.size(); i++) {
                names[i] = mine.get(i).name + " (" + mine.get(i).size + ")";
                checked[i] = offeredIds.contains(mine.get(i).id);
            }
            new AlertDialog.Builder(this)
                    .setTitle("Choose items to offer")
                    .setMultiChoiceItems(names, checked, (d, which, isChecked) -> checked[which] = isChecked)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Done", (d, w) -> {
                        offeredIds.clear();
                        offeredNames.clear();
                        for (int i = 0; i < mine.size(); i++) {
                            if (checked[i]) {
                                offeredIds.add(mine.get(i).id);
                                offeredNames.add(mine.get(i).name);
                            }
                        }
                        render();
                    })
                    .show();
        }));
    }

    // ----- continueToSwap() / checkout button in app.js -----
    private void next() {
        if (rows.isEmpty()) {
            Ui.toast(this, "Your cart is empty!");
            return;
        }
        boolean swapMode = "swap".equals(mode);
        if (swapMode && offeredIds.isEmpty()) {
            Ui.toast(this, "Please offer at least one of your items");
            return;
        }
        if (!swapMode) {
            for (Models.CartRow r : rows) {
                if (!r.items.canBuy() && !repo.myId().equals(r.items.won_by)) {
                    Ui.toast(this, "\"" + r.items.name + "\" cannot be bought directly. Remove it or use Swap mode.");
                    return;
                }
            }
        }
        Intent i = new Intent(this, CheckoutActivity.class);
        i.putExtra("mode", mode);
        i.putStringArrayListExtra("offered_ids", new ArrayList<>(offeredIds));
        startActivity(i);
    }
}
