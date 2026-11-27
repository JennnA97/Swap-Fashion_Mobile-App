package com.example.swapfashion;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/** MANAGE ITEMS: view live listings and remove any that violate rules. */
public class AdminItemsActivity extends AppCompatActivity {

    private Repository repo;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, 0);
        repo = new Repository(this);

        ((TextView) findViewById(R.id.tvScreenTitle)).setText("Manage Items");
        ((TextView) findViewById(R.id.tvScreenSub)).setText("Remove listings");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tabRow).setVisibility(View.GONE);
        list = findViewById(R.id.listContainer);

        load();
    }

    private void load() {
        repo.adminGetItems("approved", Ui.ok(this, this::show));
    }

    private void show(List<Models.Item> items) {
        list.removeAllViews();
        if (items.isEmpty()) {
            list.addView(AdminUi.text(this, "No listings yet.", 14, R.color.text_soft, false));
            return;
        }
        for (Models.Item it : items) {
            LinearLayout card = AdminUi.card(this);
            card.addView(AdminUi.text(this, it.name, 15, R.color.text_dark, true));
            card.addView(AdminUi.text(this, it.priceText() + " · " + it.metaText(), 13, R.color.red_primary, false));
            card.addView(AdminUi.text(this, "By " + (it.profiles != null ? it.profiles.displayName() : "Student"), 12, R.color.text_soft, false));
            LinearLayout row = AdminUi.buttonRow(this);
            row.addView(AdminUi.button(this, "Remove", false, () ->
                    repo.adminSetApproval(it.id, "removed", Ui.ok(this, r -> load()))));
            card.addView(row);
            list.addView(card);
        }
    }
}