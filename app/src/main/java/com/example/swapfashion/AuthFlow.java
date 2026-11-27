package com.example.swapfashion;

import android.app.Activity;
import android.content.Intent;

/** Sign-in steps shared by the Welcome and Sign-in screens. */
public class AuthFlow {

    /** After ANY successful student sign-in: refuse banned accounts, otherwise open Home. */
    public static void finishStudentSignIn(Activity a, boolean remember, Runnable onFailed) {
        SupabaseClient client = SupabaseClient.get(a);
        new Repository(a).getMyProfile(new SupabaseClient.Callback<Models.Profile>() {
            @Override public void onSuccess(Models.Profile p) {
                if (p != null && p.is_banned) {
                    client.run(() -> { client.signOut(); return true; }, Ui.ok(a, r -> { }));
                    Ui.toast(a, "Your account has been banned. Please contact the admin.");
                    if (onFailed != null) onFailed.run();
                    return;
                }
                client.setRemember(remember);
                Intent i = new Intent(a, HomeActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                a.startActivity(i);
                a.finish();
            }
            @Override public void onError(String message) {
                Ui.toast(a, message);
                if (onFailed != null) onFailed.run();
            }
        });
    }

    /** "Sign in with UE Gmail account": opens Google in the browser. The result comes back
     *  to MainActivity, which calls handleGoogleCallback below. */
    public static void googleSignIn(Activity a, Runnable onBusy, Runnable onFailed) {
        try {
            GoogleAuthHelper.start(a);
        } catch (Exception e) {
            Ui.toast(a, "Google sign-in: could not open the browser");
            if (onFailed != null) onFailed.run();
        }
    }

    /** Call from MainActivity (onCreate and onNewIntent). Returns true if the intent was the Google return link. */
    public static boolean handleGoogleCallback(Activity a, Intent intent, Runnable onFailed) {
        if (!GoogleAuthHelper.isCallback(intent)) return false;
        final String[] t = GoogleAuthHelper.readTokens(intent);
        intent.setData(null);   // so it is not handled twice
        if (t[0] == null) {
            Ui.toast(a, "Google sign-in: " + t[1]);
            if (onFailed != null) onFailed.run();
            return true;
        }
        SupabaseClient client = SupabaseClient.get(a);
        client.run(() -> {
            client.signInWithTokens(t[0], t[1]);
            String mail = client.userEmail() == null ? "" : client.userEmail().toLowerCase();
            if (!mail.endsWith("@ue.edu.ph")) {
                client.clearLocalSession();
                throw new Exception("Only @ue.edu.ph accounts are allowed.");
            }
            return true;
        }, new SupabaseClient.Callback<Boolean>() {
            @Override public void onSuccess(Boolean ok) { finishStudentSignIn(a, true, onFailed); }
            @Override public void onError(String message) {
                Ui.toast(a, "Google sign-in failed: " + message);
                if (onFailed != null) onFailed.run();
            }
        });
        return true;
    }
}
