package com.example.swapfashion;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** MY ITEMS screen: displays the current user's posted listings with tap-to-view and long-press-to-delete. */
public class MyItemsActivity extends AppCompatActivity {

    private Repository repo;
    private ItemAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repo = new Repository(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.white));

        int p = dp(16);

        // Top bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(p, p, p, p);

        TextView btnBack = new TextView(this);
        btnBack.setText("← Back");
        btnBack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        btnBack.setTextColor(getColor(R.color.red_primary));
        btnBack.setTypeface(null, Typeface.BOLD);
        btnBack.setOnClickListener(v -> finish());
        topBar.addView(btnBack);

        TextView title = new TextView(this);
        title.setText("My Items");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTextColor(getColor(R.color.text_dark));
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(dp(16), 0, 0, 0);
        topBar.addView(title);

        root.addView(topBar);

        tvEmpty = new TextView(this);
        tvEmpty.setText("You haven't listed any items yet. Tap + on the bottom bar to post one!");
        tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvEmpty.setTextColor(getColor(R.color.text_muted));
        tvEmpty.setGravity(Gravity.CENTER);
        tvEmpty.setPadding(dp(24), dp(40), dp(24), dp(24));
        tvEmpty.setVisibility(View.GONE);
        root.addView(tvEmpty);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        rv.setPadding(p, 0, p, p);
        rv.setClipToPadding(false);

        adapter = new ItemAdapter(item -> showItemOptions(item));
        rv.setAdapter(adapter);
        root.addView(rv, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMyItems();
    }

    private void loadMyItems() {
        repo.getMyItems(Ui.ok(this, items -> {
            adapter.setItems(items);
            tvEmpty.setVisibility(items == null || items.isEmpty() ? View.VISIBLE : View.GONE);
        }));
    }

    private void showItemOptions(Models.Item item) {
        new AlertDialog.Builder(this)
                .setTitle(item.name)
                .setItems(new String[]{"View listing", "Delete listing"}, (dialog, which) -> {
                    if (which == 0) {
                        Intent i = new Intent(this, ItemDetailsActivity.class);
                        i.putExtra("item_id", item.id);
                        startActivity(i);
                    } else {
                        confirmDelete(item);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void confirmDelete(Models.Item item) {
        new AlertDialog.Builder(this)
                .setTitle("Delete listing?")
                .setMessage("Remove \"" + item.name + "\" from SwapFashion?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> repo.deleteItem(item.id, Ui.ok(this, v -> {
                    Ui.toast(this, "Listing deleted");
                    loadMyItems();
                })))
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}