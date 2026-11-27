package com.example.swapfashion;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/** MANAGE CATEGORIES: add or remove categories (a category that still has items cannot be removed). */
public class AdminCategoriesActivity extends AppCompatActivity {

    private Repository repo;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, R.id.btnAction);
        repo = new Repository(this);
        ((TextView) findViewById(R.id.tvScreenTitle)).setText("Manage Categories");
        ((TextView) findViewById(R.id.tvScreenSub)).setText("Add or remove categories");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        list = findViewById(R.id.listContainer);
        TextView add = findViewById(R.id.btnAction);
        add.setVisibility(android.view.View.VISIBLE);
        add.setText("+  Add category");
        add.setOnClickListener(v -> askName());
        load();
    }

    private void load() { repo.getCategories(Ui.ok(this, this::show)); }

    private void show(List<Models.Category> cats) {
        list.removeAllViews();
        for (Models.Category c : cats) {
            LinearLayout card = AdminUi.card(this);
            card.addView(AdminUi.text(this, c.label, 15, R.color.text_dark, true));
            LinearLayout row = AdminUi.buttonRow(this);
            row.addView(AdminUi.button(this, "Remove", false, () ->
                    new AlertDialog.Builder(this)
                            .setMessage("Remove the category \"" + c.label + "\"?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Remove", (d, w) -> repo.adminDeleteCategory(c.name, Ui.ok(this, r -> load())))
                            .show()));
            card.addView(row);
            list.addView(card);
        }
    }

    private void askName() {
        final EditText et = new EditText(this);
        et.setHint("Category name");
        new AlertDialog.Builder(this)
                .setTitle("New category")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) return;
                    repo.adminAddCategory(name, Ui.ok(this, r -> load()));
                })
                .show();
    }
}
