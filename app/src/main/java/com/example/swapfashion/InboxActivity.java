package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** INBOX screen (converted from inbox.html): list of chats with search + filter. */
public class InboxActivity extends AppCompatActivity {

    private Repository repo;
    private ConversationAdapter adapter;
    private final List<Models.Conversation> all = new ArrayList<>();
    private String filter = "All";                 // All / Purchase / Swap
    private EditText etSearch;
    private TextView tvEmpty, tvPinnedBadge;
    private TextView[] chips;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inbox);
        Ui.applyInsets(this, R.id.inboxHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.INBOX);
        repo = new Repository(this);

        etSearch = findViewById(R.id.etSearch);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvPinnedBadge = findViewById(R.id.tvPinnedBadge);
        chips = new TextView[]{findViewById(R.id.chipAll), findViewById(R.id.chipPurchases), findViewById(R.id.chipSwaps)};
        chips[0].setOnClickListener(v -> setFilter("All"));
        chips[1].setOnClickListener(v -> setFilter("Purchase"));
        chips[2].setOnClickListener(v -> setFilter("Swap"));

        findViewById(R.id.pinnedNotif).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));

        RecyclerView rv = findViewById(R.id.rvChats);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ConversationAdapter(repo.myId(), (conv, name) -> {
            Intent i = new Intent(this, ChatActivity.class);
            i.putExtra("conv_id", conv.id);
            i.putExtra("name", name);
            startActivity(i);
        });
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        setFilter("All");
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.getConversations(Ui.ok(this, list -> {
            all.clear();
            all.addAll(list);
            applyFilter();
        }));
        repo.getUnreadNotificationCount(Ui.ok(this, n -> {
            tvPinnedBadge.setText(String.valueOf(n));
            tvPinnedBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        }));
    }

    private void setFilter(String f) {
        filter = f;
        String[] keys = {"All", "Purchase", "Swap"};
        for (int i = 0; i < chips.length; i++) {
            boolean on = keys[i].equals(f);
            chips[i].setBackgroundResource(on ? R.drawable.bg_filter_on : R.drawable.bg_filter_off);
            chips[i].setTextColor(ContextCompat.getColor(this, on ? R.color.white : R.color.text_soft));
        }
        applyFilter();
    }

    private void applyFilter() {
        String q = etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Models.Conversation> shown = new ArrayList<>();
        for (Models.Conversation c : all) {
            if (!filter.equals("All") && !filter.equals(c.tag)) continue;
            String name = c.otherName(repo.myId()).toLowerCase(Locale.ROOT);
            String last = c.last_message != null ? c.last_message.toLowerCase(Locale.ROOT) : "";
            if (!q.isEmpty() && !name.contains(q) && !last.contains(q)) continue;
            shown.add(c);
        }
        adapter.setItems(shown);
        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
