package com.example.swapfashion;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** SIGN IN screen (converted from index.html). Also handles "Create account". */
public class MainActivity extends AppCompatActivity {

    private SupabaseClient client;
    private EditText etStudentNo, etEmail, etPassword;
    private CheckBox cbRemember;
    private TextView tvTitle, tvSubtitle, btnSignIn, tvSwitchMode, tvTogglePw;
    private boolean signUpMode = false;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        client = SupabaseClient.get(this);

        // Already logged in (and "Remember me" was on)? Skip this screen.
        if (client.isLoggedIn()) {
            if (client.isRemembered()) {
                goHome();
                return;
            }
            client.clearLocalSession();
        }

        setContentView(R.layout.activity_main);
        Ui.applyInsets(this, R.id.signinContent, 0);
        Ui.setHeaderHeight(this, R.id.headerImage, 0.26f, 150, 240);

        etStudentNo = findViewById(R.id.etStudentNo);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        tvTitle = findViewById(R.id.tvTitle);
        tvSubtitle = findViewById(R.id.tvSubtitle);
        btnSignIn = findViewById(R.id.btnSignIn);
        tvSwitchMode = findViewById(R.id.tvSwitchMode);
        tvTogglePw = findViewById(R.id.tvTogglePw);

        tvTogglePw.setOnClickListener(v -> togglePassword());
        btnSignIn.setOnClickListener(v -> submit());
        tvSwitchMode.setOnClickListener(v -> setSignUpMode(!signUpMode));
        findViewById(R.id.btnAdmin).setOnClickListener(v -> startActivity(new Intent(this, AdminLoginActivity.class)));
        findViewById(R.id.btnGoogle).setOnClickListener(v -> onGoogleClick());
        AuthFlow.handleGoogleCallback(this, getIntent(), null);
    }

    // Toggle password visibility (togglePassword() in app.js)
    private void togglePassword() {
        passwordVisible = !passwordVisible;
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT |
                (passwordVisible ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        : InputType.TYPE_TEXT_VARIATION_PASSWORD));
        etPassword.setSelection(etPassword.getText().length());
        tvTogglePw.setText(passwordVisible ? "Hide" : "Show");
    }

    private void setSignUpMode(boolean signUp) {
        signUpMode = signUp;
        tvTitle.setText(signUp ? "Create account" : "Sign in");
        tvSubtitle.setText(signUp ? "Join the UE swap community, Warrior!"
                : "Welcome back, Warrior! Enter your details.");
        btnSignIn.setText(signUp ? "Create account" : "Sign in");
        ((TextView) findViewById(R.id.btnGoogle)).setText(signUp ? "G   Sign up with UE Gmail account" : "G   Sign in with UE Gmail account");
        tvSwitchMode.setText(signUp ? "Already have an account? Sign in" : "New here? Create account");
    }

    // EMAIL SIGN IN / SIGN UP (loginForm submit in app.js)
    private void submit() {
        final String email = etEmail.getText().toString().trim().toLowerCase();
        final String password = etPassword.getText().toString();
        final String studentNo = etStudentNo.getText().toString().trim();

        if (!email.endsWith("@ue.edu.ph")) {
            Ui.toast(this, "Please use your UE email (name@ue.edu.ph)");
            return;
        }
        if (password.length() < 6) {
            Ui.toast(this, "Password must be at least 6 characters");
            return;
        }
        if (signUpMode && studentNo.isEmpty()) {
            Ui.toast(this, "Please enter your student number");
            return;
        }

        setBusy(true);
        client.run(() -> {
            if (signUpMode) return client.signUp(email, password, studentNo);
            client.signIn(email, password);
            return true;
        }, new SupabaseClient.Callback<Boolean>() {
            @Override public void onSuccess(Boolean loggedIn) {
                setBusy(false);
                if (loggedIn) {
                    client.setRemember(cbRemember.isChecked());
                    checkBannedThenHome();
                } else {
                    Ui.toast(MainActivity.this, "Account created! Check your UE email to confirm, then sign in.");
                    setSignUpMode(false);
                }
            }
            @Override public void onError(String message) {
                setBusy(false);
                Ui.toast(MainActivity.this, (signUpMode ? "Sign up failed: " : "Login failed: ") + message);
            }
        });
    }

    // A banned student is signed out again (the admin can ban/unban in Manage Users).
    private void checkBannedThenHome() {
        new Repository(this).getMyProfile(new SupabaseClient.Callback<Models.Profile>() {
            @Override public void onSuccess(Models.Profile p) {
                if (p != null && p.is_banned) {
                    client.run(() -> { client.signOut(); return true; }, Ui.ok(MainActivity.this, r -> { }));
                    Ui.toast(MainActivity.this, "This account has been suspended by the admin.");
                } else {
                    goHome();
                }
            }
            @Override public void onError(String m) { goHome(); }
        });
    }

    // "Sign in with UE Gmail account": browser -> Google -> comes back to onNewIntent
    private void onGoogleClick() {
        AuthFlow.googleSignIn(this, null, null);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        AuthFlow.handleGoogleCallback(this, intent, null);
    }

    private void setBusy(boolean busy) {
        btnSignIn.setEnabled(!busy);
        btnSignIn.setAlpha(busy ? 0.6f : 1f);
        if (busy) btnSignIn.setText(signUpMode ? "Creating account..." : "Signing in...");
        else btnSignIn.setText(signUpMode ? "Create account" : "Sign in");
    }

    private void goHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
