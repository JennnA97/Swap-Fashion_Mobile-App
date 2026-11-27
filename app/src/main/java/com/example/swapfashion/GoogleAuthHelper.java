package com.example.swapfashion;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

/**
 * Google sign-in through the phone's browser (no SHA-1 / Android OAuth client needed).
 */
public class GoogleAuthHelper {

    public static final String REDIRECT = "swapfashion://login-callback";

    public static void start(Activity activity) {
        String url = SupabaseConfig.URL + "/auth/v1/authorize?provider=google"
                + "&redirect_to=" + Uri.encode(REDIRECT)
                + "&prompt=select_account";
        activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    public interface Result {
        void onToken(String idToken);
        void onFail(String message);
    }

    public static void start(Activity activity, Result ignored) {
        try {
            start(activity);
        } catch (Exception e) {
            if (ignored != null) ignored.onFail("Could not open the browser");
        }
    }

    /** @return true if this intent is the callback from Google/Supabase */
    public static boolean isCallback(Intent intent) {
        Uri u = intent == null ? null : intent.getData();
        return u != null && "swapfashion".equals(u.getScheme()) && "login-callback".equals(u.getHost());
    }

    /** @return {accessToken, refreshToken}, or {null, errorMessage} when the sign-in failed */
    public static String[] readTokens(Intent intent) {
        Uri u = intent.getData();
        String frag = u.getEncodedFragment();
        String query = u.getEncodedQuery();
        String all = (frag == null ? "" : frag) + "&" + (query == null ? "" : query);
        String access = null, refresh = null, error = null;
        for (String part : all.split("&")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            String k = part.substring(0, eq);
            String v = Uri.decode(part.substring(eq + 1).replace("+", " "));
            if (k.equals("access_token")) access = v;
            else if (k.equals("refresh_token")) refresh = v;
            else if (k.equals("error_description") || (k.equals("error") && error == null)) error = v;
        }
        if (access == null || refresh == null) {
            return new String[]{null, error != null ? error : "No sign-in data came back from Google."};
        }
        return new String[]{access, refresh};
    }
}