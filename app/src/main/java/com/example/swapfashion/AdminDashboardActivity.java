package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** ADMIN DASHBOARD (Figma: admin-dashboard-screen). Numbers + the four things the admin manages. */
public class AdminDashboardActivity extends AppCompatActivity {

    private Repository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);
        Ui.applyInsets(this, R.id.adminHeader, R.id.btnAdminLogout);
        repo = new Repository(this);

        ((TextView) findViewById(R.id.tvAdminEmail)).setText(
                "Signed in as " + SupabaseClient.get(this).userEmail());

        findViewById(R.id.cardUsers).setOnClickListener(v -> go(AdminUsersActivity.class));
        findViewById(R.id.cardItems).setOnClickListener(v -> go(AdminItemsActivity.class));
        findViewById(R.id.cardCategories).setOnClickListener(v -> go(AdminCategoriesActivity.class));
        findViewById(R.id.cardFeedback).setOnClickListener(v -> go(AdminFeedbackActivity.class));
        findViewById(R.id.btnAdminLogout).setOnClickListener(v -> {
            SupabaseClient c = SupabaseClient.get(this);
            c.run(() -> { c.signOut(); return true; }, Ui.ok(this, r -> {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            }));
        });

        // Safety net: a non-admin can never stay on this screen.
        repo.isAdmin(new SupabaseClient.Callback<Boolean>() {
            @Override public void onSuccess(Boolean admin) {
                if (!admin) { Ui.toast(AdminDashboardActivity.this, "Admin access only"); finish(); }
            }
            @Override public void onError(String m) { Ui.toast(AdminDashboardActivity.this, m); finish(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.adminStats(Ui.ok(this, n -> {
            ((TextView) findViewById(R.id.statUsers)).setText(String.valueOf(n[0]));
            ((TextView) findViewById(R.id.statItems)).setText(String.valueOf(n[1]));
            ((TextView) findViewById(R.id.badgePending)).setText(String.valueOf(n[1]));
            ((TextView) findViewById(R.id.badgeFeedback)).setText(String.valueOf(n[3]));
        }));
    }

    private void go(Class<?> cls) { startActivity(new Intent(this, cls)); }
}