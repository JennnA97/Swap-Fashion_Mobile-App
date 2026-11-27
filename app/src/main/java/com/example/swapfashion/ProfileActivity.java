package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** PROFILE screen (converted from profile.html). */
public class ProfileActivity extends AppCompatActivity {

    private Repository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        Ui.applyInsets(this, R.id.profileHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.PROFILE);
        repo = new Repository(this);

        findViewById(R.id.btnCart).setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));
        findViewById(R.id.btnMyItems).setOnClickListener(v -> startActivity(new Intent(this, MyItemsActivity.class)));
        findViewById(R.id.btnBids).setOnClickListener(v -> startActivity(new Intent(this, BidsActivity.class)));
        findViewById(R.id.btnFeedback).setOnClickListener(v -> startActivity(new Intent(this, FeedbackActivity.class)));
        // stat boxes -> list of those orders (with Cancel etc.)
        openOrders(R.id.boxPToMeet, "purchase", "accepted");
        openOrders(R.id.boxPToPay, "purchase", "pending");
        openOrders(R.id.boxPCompleted, "purchase", "completed");
        openOrders(R.id.boxSOffered, "swap", "pending");
        openOrders(R.id.boxSToMeet, "swap", "accepted");
        openOrders(R.id.boxSDeclined, "swap", "declined");
        openOrders(R.id.boxSCompleted, "swap", "completed");
        // tapping the "Profile details" card edits the profile
        findViewById(R.id.tvNameRow).setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));
        ((View) findViewById(R.id.tvNameRow).getParent()).setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
    }

    @Override
    protected void onResume() {
        super.onResume();

        repo.getMyProfile(Ui.ok(this, p -> {
            if (p == null) return;
            ((TextView) findViewById(R.id.tvProfileName)).setText(p.displayName());
            ((TextView) findViewById(R.id.tvNameRow)).setText(p.displayName());
            ((TextView) findViewById(R.id.tvEmail)).setText(p.email);
            ((TextView) findViewById(R.id.tvBio)).setText(
                    p.bio != null && !p.bio.isEmpty() ? p.bio : "No bio yet. Tap Edit profile to add one.");
            ((TextView) findViewById(R.id.tvStudentNo)).setText(
                    p.student_no != null && !p.student_no.isEmpty() ? p.student_no : "Not set");
        }));

        // Count my orders by mode + status for the little stat boxes
        repo.getMyOrders(Ui.ok(this, orders -> {
            int[] p = new int[3];   // purchases: to pay (pending), to meet (accepted), completed
            int[] s = new int[4];   // swaps: offered (pending), to meet (accepted), declined, completed
            for (Models.OrderRow o : orders) {
                if ("purchase".equals(o.mode)) {
                    if ("pending".equals(o.status)) p[0]++;
                    else if ("accepted".equals(o.status)) p[1]++;
                    else if ("completed".equals(o.status)) p[2]++;
                } else {
                    if ("pending".equals(o.status)) s[0]++;
                    else if ("accepted".equals(o.status)) s[1]++;
                    else if ("declined".equals(o.status)) s[2]++;
                    else if ("completed".equals(o.status)) s[3]++;
                }
            }
            setCount(R.id.cntPToMeet, p[1]);
            setCount(R.id.cntPToPay, p[0]);
            setCount(R.id.cntPCompleted, p[2]);
            setCount(R.id.cntSOffered, s[0]);
            setCount(R.id.cntSToMeet, s[1]);
            setCount(R.id.cntSDeclined, s[2]);
            setCount(R.id.cntSCompleted, s[3]);
        }));
    }

    private void setCount(int id, int value) {
        ((TextView) findViewById(id)).setText(String.valueOf(value));
    }

    // logout button + signOut() in app.js
    private void openOrders(int viewId, String mode, String status) {
        findViewById(viewId).setOnClickListener(v -> {
            Intent i = new Intent(this, OrdersActivity.class);
            i.putExtra("mode", mode);
            i.putExtra("status", status);
            startActivity(i);
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage("Log out of Swap Fashion?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (d, w) -> {
                    final SupabaseClient client = SupabaseClient.get(this);
                    client.run(() -> {
                        client.signOut();
                        return true;
                    }, Ui.ok(this, r -> {
                        Intent i = new Intent(this, MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    }));
                })
                .show();
    }
}