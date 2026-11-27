package com.example.swapfashion;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/** MANAGE USERS: ban or unban accounts. A banned student cannot sign in, list, bid or buy. */
public class AdminUsersActivity extends AppCompatActivity {

    private Repository repo;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, 0);
        repo = new Repository(this);
        ((TextView) findViewById(R.id.tvScreenTitle)).setText("Manage Users");
        ((TextView) findViewById(R.id.tvScreenSub)).setText("Ban or unban accounts");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        list = findViewById(R.id.listContainer);
        load();
    }

    private void load() { repo.adminGetUsers(Ui.ok(this, this::show)); }

    private void show(List<Models.Profile> users) {
        list.removeAllViews();
        for (Models.Profile u : users) {
            LinearLayout card = AdminUi.card(this);
            card.addView(AdminUi.text(this, u.displayName() + (u.is_banned ? "  (BANNED)" : ""), 15, R.color.text_dark, true));
            card.addView(AdminUi.text(this, u.email + (u.student_no != null ? " · " + u.student_no : ""), 12, R.color.text_soft, false));
            LinearLayout row = AdminUi.buttonRow(this);
            row.addView(AdminUi.button(this, u.is_banned ? "Unban" : "Ban", !u.is_banned, () ->
                    repo.adminSetBanned(u.id, !u.is_banned, Ui.ok(this, r -> load()))));
            card.addView(row);
            list.addView(card);
        }
    }
}
