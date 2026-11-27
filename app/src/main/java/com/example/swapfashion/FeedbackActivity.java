package com.example.swapfashion;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** FEEDBACK form for students. The reports are read only in the Admin screen. */
public class FeedbackActivity extends AppCompatActivity {

    private static final String[] LABELS = {"Suggestion", "Bug / something is broken", "Complaint", "Other"};
    private static final String[] VALUES = {"suggestion", "bug", "complaint", "other"};

    private Repository repo;
    private int rating = 0;
    private final TextView[] stars = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);
        Ui.applyInsets(this, R.id.feedbackHeader, 0);
        repo = new Repository(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        Spinner sp = findViewById(R.id.spCategory);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, LABELS));

        LinearLayout row = findViewById(R.id.starRow);
        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            TextView s = new TextView(this);
            s.setText("☆");
            s.setTextSize(34);
            s.setTextColor(getColor(R.color.red_primary));
            s.setGravity(Gravity.CENTER);
            s.setPadding(0, 0, 14, 0);
            s.setOnClickListener(v -> { rating = value; drawStars(); });
            row.addView(s);
            stars[i] = s;
        }

        EditText et = findViewById(R.id.etMessage);
        TextView btn = findViewById(R.id.btnSend);
        btn.setOnClickListener(v -> {
            String msg = et.getText().toString().trim();
            if (msg.isEmpty()) { Ui.toast(this, "Please write your feedback first"); return; }
            btn.setEnabled(false);
            repo.sendFeedback(VALUES[sp.getSelectedItemPosition()], rating, msg,
                    new SupabaseClient.Callback<Void>() {
                        @Override public void onSuccess(Void r) {
                            Ui.toast(FeedbackActivity.this, "Thank you! Your feedback was sent.");
                            finish();
                        }
                        @Override public void onError(String m) {
                            btn.setEnabled(true);
                            Ui.toast(FeedbackActivity.this, m);
                        }
                    });
        });
    }

    private void drawStars() {
        for (int i = 0; i < 5; i++) stars[i].setText(i < rating ? "★" : "☆");
    }
}
