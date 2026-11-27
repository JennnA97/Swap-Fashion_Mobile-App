package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** CATEGORY screen (converted from category.html). Also shows search results. */
public class CategoryActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);
        Ui.applyInsets(this, R.id.categoryHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.NONE);

        String category = getIntent().getStringExtra("cat");
        String query = getIntent().getStringExtra("query");
        if (category == null) category = "formal";

        TextView tvTitle = findViewById(R.id.tvCategoryTitle);
        String passedTitle = getIntent().getStringExtra("title");
        if (passedTitle != null && !"all".equals(category)) {
            tvTitle.setText(passedTitle);
        } else {
            switch (category) {
                case "formal":  tvTitle.setText("Formal Attire"); break;
                case "casual":  tvTitle.setText("Casual Wear"); break;
                case "cosplay": tvTitle.setText("Cosplay"); break;
                case "sports":  tvTitle.setText("Sportswear"); break;
                case "all":
                    tvTitle.setText(query != null && !query.isEmpty() ? "Results for \"" + query + "\"" : "All Items");
                    break;
                default:
                    String cap = category.isEmpty() ? "Category"
                            : Character.toUpperCase(category.charAt(0)) + category.substring(1);
                    tvTitle.setText(cap);
                    break;
            }
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        final TextView tvEmpty = findViewById(R.id.tvEmpty);
        RecyclerView rv = findViewById(R.id.rvCategory);
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        final ItemAdapter adapter = new ItemAdapter(item -> {
            Intent i = new Intent(this, ItemDetailsActivity.class);
            i.putExtra("item_id", item.id);
            startActivity(i);
        });
        rv.setAdapter(adapter);

        new Repository(this).getItems(category, query, Ui.ok(this, items -> {
            adapter.setItems(items);
            tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        }));
    }
}