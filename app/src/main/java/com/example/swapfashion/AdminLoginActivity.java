package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * ADMIN SIGN IN (Figma: admin-sign-in-screen).
 * Signs in like anybody else, then asks the database "is this e-mail an admin?".
 * If not, the session is thrown away straight away.
 */
public class AdminLoginActivity extends AppCompatActivity {

    private SupabaseClient client;
    private EditText etEmail, etPassword;
    private TextView btn, tvToggle;
    private boolean visible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);
        Ui.applyInsets(this, R.id.adminLoginContent, 0);
        Ui.setHeaderHeight(this, R.id.headerImage, 0.26f, 150, 240);
        client = SupabaseClient.get(this);

        etEmail = findViewById(R.id.etAdminEmail);
        etPassword = findViewById(R.id.etAdminPassword);
        btn = findViewById(R.id.btnAdminSignIn);
        tvToggle = findViewById(R.id.tvAdminTogglePw);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvToggle.setOnClickListener(v -> {
            visible = !visible;
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | (visible
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            etPassword.setSelection(etPassword.getText().length());
            tvToggle.setText(visible ? "Hide" : "Show");
        });
        btn.setOnClickListener(v -> signIn());
    }

    private void signIn() {
        final String email = etEmail.getText().toString().trim().toLowerCase();
        final String password = etPassword.getText().toString();
        if (email.isEmpty() || password.length() < 6) {
            Ui.toast(this, "Enter your admin e-mail and password");
            return;
        }
        busy(true);
        client.run(() -> {
            client.signIn(email, password);
            return new Repository(this);
        }, new SupabaseClient.Callback<Repository>() {
            @Override public void onSuccess(Repository repo) {
                repo.isAdmin(new SupabaseClient.Callback<Boolean>() {
                    @Override public void onSuccess(Boolean admin) {
                        if (admin) {
                            client.setRemember(false);        // admin signs in every time
                            Intent i = new Intent(AdminLoginActivity.this, AdminDashboardActivity.class);
                            startActivity(i);
                            finish();
                        } else {
                            reject("This account is not an admin.");
                        }
                    }
                    @Override public void onError(String m) { reject(m); }
                });
            }
            @Override public void onError(String message) {
                busy(false);
                Ui.toast(AdminLoginActivity.this, "Login failed: " + message);
            }
        });
    }

    private void reject(String message) {
        client.run(() -> { client.signOut(); return true; }, Ui.ok(this, r -> { }));
        busy(false);
        Ui.toast(this, message);
    }

    private void busy(boolean b) {
        btn.setEnabled(!b);
        btn.setAlpha(b ? 0.6f : 1f);
        btn.setText(b ? "Signing in..." : "Sign in as admin");
    }
}
