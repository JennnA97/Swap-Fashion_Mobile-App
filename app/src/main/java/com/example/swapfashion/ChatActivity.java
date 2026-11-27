package com.example.swapfashion;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** CHAT window (the "chatView" part of inbox.html). New messages are checked every 3 seconds. */
public class ChatActivity extends AppCompatActivity {

    private static final long REFRESH_MS = 3000;

    private Repository repo;
    private MessageAdapter adapter;
    private RecyclerView rv;
    private EditText etMessage;
    private String convId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            loadMessages();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        Ui.applyInsets(this, R.id.chatHeader, R.id.chatInputArea);
        repo = new Repository(this);

        convId = getIntent().getStringExtra("conv_id");
        String name = getIntent().getStringExtra("name");
        ((TextView) findViewById(R.id.chatName)).setText(name);
        ((TextView) findViewById(R.id.chatAvatar)).setText(Ui.initials(name));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etMessage = findViewById(R.id.chatInput);
        rv = findViewById(R.id.rvMessages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        rv.setLayoutManager(lm);
        adapter = new MessageAdapter(repo.myId());
        rv.setAdapter(adapter);

        findViewById(R.id.btnSend).setOnClickListener(v -> send());
        etMessage.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) { send(); return true; }
            return false;
        });
    }

    @Override protected void onStart()  { super.onStart();  handler.post(poll); }
    @Override protected void onStop()   { super.onStop();   handler.removeCallbacks(poll); }

    private void loadMessages() {
        repo.getMessages(convId, Ui.ok(this, list -> {
            boolean changed = list.size() != adapter.size();
            adapter.setItems(list);
            if (changed && !list.isEmpty()) rv.scrollToPosition(list.size() - 1);
        }));
    }

    // sendMessage() in app.js
    private void send() {
        final String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        etMessage.setText("");
        repo.sendMessage(convId, text, Ui.ok(this, r -> loadMessages()));
    }
}
