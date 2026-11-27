package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** HOME screen (converted from home.html). */
public class HomeActivity extends AppCompatActivity {

    private Repository repo;
    private ItemAdapter adapter;
    private TextView tvGreeting, tvCartBadge, tvEmpty;
    private EditText etSearch;
    private List<Models.Category> currentCategories;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        Ui.applyInsets(this, R.id.homeHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.HOME);
        repo = new Repository(this);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        tvEmpty = findViewById(R.id.tvEmpty);
        etSearch = findViewById(R.id.etSearch);

        // Items grid (2 columns)
        RecyclerView rv = findViewById(R.id.rvItems);
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        rv.setNestedScrollingEnabled(false);
        adapter = new ItemAdapter(item -> {
            Intent i = new Intent(this, ItemDetailsActivity.class);
            i.putExtra("item_id", item.id);
            startActivity(i);
        });
        rv.setAdapter(adapter);

        // Categories
        loadCategories();
        findViewById(R.id.tvSeeAllCategory).setOnClickListener(v -> showAllCategoriesDialog());
        findViewById(R.id.tvSeeAllItems).setOnClickListener(v -> openCategory("all", null));
        findViewById(R.id.imgBanner).setOnClickListener(v -> openCategory("all", null));

        findViewById(R.id.btnCart).setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));

        // Search: press the keyboard's search key
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                openCategory("all", etSearch.getText().toString().trim());
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.getMyProfile(Ui.ok(this, p -> {
            if (p != null) tvGreeting.setText("Hello, " + p.displayName().split(" ")[0]);
        }));
        repo.getItems("all", null, Ui.ok(this, items -> {
            adapter.setItems(items);
            tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }));
        repo.getCartCount(Ui.ok(this, n -> {
            tvCartBadge.setText(String.valueOf(n));
            tvCartBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        }));
    }

    // Category tiles come from the "categories" table, so whatever the admin or student adds shows up here.
    private void loadCategories() {
        repo.getCategories(new SupabaseClient.Callback<List<Models.Category>>() {
            @Override public void onSuccess(List<Models.Category> list) { showCategories(list); }
            @Override public void onError(String m) { showCategories(Models.Category.defaults()); }
        });
    }

    private void showCategories(List<Models.Category> list) {
        currentCategories = list;
        LinearLayout row = findViewById(R.id.catRow);
        row.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int totalTiles = list.size() + 1; // +1 for the "+ Add" tile
        boolean fitEvenly = totalTiles <= 5;
        boolean first = true;

        for (Models.Category c : list) {
            LinearLayout tile = buildCategoryTile(
                    c.emoji(), 22f,
                    c.label, first, fitEvenly, d
            );
            final Models.Category cat = c;
            tile.setOnClickListener(v -> {
                Intent i = new Intent(this, CategoryActivity.class);
                i.putExtra("cat", cat.name);
                i.putExtra("title", cat.label);
                startActivity(i);
            });
            row.addView(tile);
            first = false;
        }

        // Last tile: "+ Add" = add your own category
        LinearLayout addTile = buildCategoryTile(
                "+", 24f,
                "Add", false, fitEvenly, d
        );
        TextView plusView = (TextView) addTile.getChildAt(0);
        plusView.setTextColor(getColor(R.color.red_primary));
        addTile.setOnClickListener(v -> askNewCategory());
        row.addView(addTile);
    }

    private LinearLayout buildCategoryTile(String iconText, float iconSp, String labelText,
                                           boolean active, boolean fitEvenly, float d) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setBackgroundResource(active ? R.drawable.bg_category_active : R.drawable.bg_category);
        int pad = (int) (4 * d);
        tile.setPadding(pad, pad, pad, pad);

        LinearLayout.LayoutParams lp = fitEvenly
                ? new LinearLayout.LayoutParams(0, (int) (78 * d), 1f)
                : new LinearLayout.LayoutParams((int) (74 * d), (int) (78 * d));
        if (!active) lp.setMarginStart((int) (8 * d));
        tile.setLayoutParams(lp);

        TextView icon = new TextView(this);
        icon.setText(iconText);
        icon.setTextSize(iconSp);
        icon.setGravity(Gravity.CENTER);
        icon.setIncludeFontPadding(false);
        icon.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView label = new TextView(this);
        label.setText(labelText);
        label.setTextSize(10.5f);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(0, (int) (4 * d), 0, 0);
        label.setTextColor(getColor(active ? R.color.white : R.color.text_soft));
        label.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        tile.addView(icon);
        tile.addView(label);
        return tile;
    }

    private void showAllCategoriesDialog() {
        List<Models.Category> list = (currentCategories != null && !currentCategories.isEmpty())
                ? currentCategories
                : Models.Category.defaults();

        String[] labels = new String[list.size()];
        for (int idx = 0; idx < list.size(); idx++) {
            Models.Category c = list.get(idx);
            labels[idx] = c.emoji() + "  " + c.label;
        }

        new AlertDialog.Builder(this)
                .setTitle("Browse by Category")
                .setItems(labels, (dialog, which) -> {
                    Models.Category chosen = list.get(which);
                    Intent i = new Intent(this, CategoryActivity.class);
                    i.putExtra("cat", chosen.name);
                    i.putExtra("title", chosen.label);
                    startActivity(i);
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void askNewCategory() {
        final EditText box = new EditText(this);
        box.setHint("e.g. Uniform");
        box.setSingleLine(true);
        box.setFilters(new InputFilter[]{new InputFilter.LengthFilter(30)});
        new AlertDialog.Builder(this)
                .setTitle("Add new category")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", (d, w) -> repo.addCategory(box.getText().toString(),
                        Ui.ok(this, cat -> {
                            Ui.toast(this, "Category added");
                            loadCategories();
                        })))
                .show();
    }

    private void openCategory(String cat, String query) {
        Intent i = new Intent(this, CategoryActivity.class);
        i.putExtra("cat", cat);
        if (query != null) i.putExtra("query", query);
        startActivity(i);
    }
}