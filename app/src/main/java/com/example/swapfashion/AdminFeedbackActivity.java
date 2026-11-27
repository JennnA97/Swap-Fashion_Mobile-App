package com.example.swapfashion;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/**
 * ADMIN layout: only your admin e-mail gets in. It lists every feedback report.
 * Safety is in the database (is_admin() + Row Level Security), not just here:
 * anybody else asking for the feedback table gets nothing.
 */
public class AdminFeedbackActivity extends AppCompatActivity {

    private Repository repo;
    private LinearLayout list;
    private TextView sub;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        Ui.applyInsets(this, R.id.simpleHeader, 0);
        repo = new Repository(this);

        ((TextView) findViewById(R.id.tvScreenTitle)).setText("Feedback reports");
        sub = findViewById(R.id.tvScreenSub);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        list = findViewById(R.id.listContainer);
        // Double check: if this account is not an admin, leave immediately.
        repo.isAdmin(new SupabaseClient.Callback<Boolean>() {
            @Override public void onSuccess(Boolean admin) {
                if (admin) load();
                else { Ui.toast(AdminFeedbackActivity.this, "Admin access only"); finish(); }
            }
            @Override public void onError(String m) { Ui.toast(AdminFeedbackActivity.this, m); finish(); }
        });
    }

    private void load() {
        repo.getAllFeedback(Ui.ok(this, this::show));
    }

    private void show(List<Models.Feedback> items) {
        list.removeAllViews();
        double sum = 0; int n = 0;
        for (Models.Feedback f : items) if (f.rating != null) { sum += f.rating; n++; }
        sub.setText(items.size() + " reports" + (n > 0 ? " · average rating " + String.format("%.1f", sum / n) + " / 5" : ""));
        if (items.isEmpty()) {
            list.addView(text("No feedback yet.", 14, R.color.text_soft, false));
            return;
        }
        for (Models.Feedback f : items) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card_plain);
            card.setPadding(40, 36, 40, 36);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = 28;
            card.setLayoutParams(lp);

            String stars = "";
            if (f.rating != null) { for (int i = 1; i <= 5; i++) stars += i <= f.rating ? "★" : "☆"; stars = "   " + stars; }
            card.addView(text(f.category.toUpperCase() + stars, 13, R.color.red_primary, true));
            card.addView(text(f.message, 14, R.color.text_dark, false));
            String who = f.profiles != null ? f.profiles.displayName() + " · " + f.profiles.email : "Unknown";
            card.addView(text(who + " · " + Ui.timeAgo(f.created_at), 11, R.color.text_soft, false));

            TextView del = text("Delete", 12, R.color.red_primary, true);
            del.setPadding(0, 16, 0, 0);
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage("Delete this report?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, w) -> repo.deleteFeedback(f.id, Ui.ok(this, r -> load())))
                    .show());
            card.addView(del);
            list.addView(card);
        }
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
