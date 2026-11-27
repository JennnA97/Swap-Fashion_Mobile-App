package com.example.swapfashion;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * BACKEND CORE: talks to Supabase over HTTPS.
 *  - Login / sign up / log out / token refresh  (Supabase Auth)
 *  - Generic REST calls to your database tables  (Supabase PostgREST)
 *  - Photo upload                                 (Supabase Storage)
 * Every network call runs on a background thread, then the result is delivered
 * back on the main (UI) thread through a Callback.
 */
public class SupabaseClient {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    public interface Task<T> {
        T run() throws Exception;
    }

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static SupabaseClient instance;

    public static synchronized SupabaseClient get(Context ctx) {
        if (instance == null) instance = new SupabaseClient(ctx.getApplicationContext());
        return instance;
    }

    private final OkHttpClient http = new OkHttpClient();
    private final ExecutorService io = Executors.newFixedThreadPool(4);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;

    private SupabaseClient(Context appContext) {
        prefs = appContext.getSharedPreferences("swapfashion_session", Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------------
    // Run any task in the background and deliver the result on the UI thread
    // ------------------------------------------------------------------
    public <T> void run(Task<T> task, Callback<T> cb) {
        io.execute(() -> {
            try {
                final T result = task.run();
                main.post(() -> cb.onSuccess(result));
            } catch (Exception e) {
                final String msg = e.getMessage() != null ? e.getMessage() : e.toString();
                main.post(() -> cb.onError(msg));
            }
        });
    }

    // ------------------------------------------------------------------
    // Session (who is logged in)
    // ------------------------------------------------------------------
    public boolean isLoggedIn() { return prefs.getString("refresh_token", null) != null; }
    public String userId()      { return prefs.getString("user_id", ""); }
    public String userEmail()   { return prefs.getString("email", ""); }

    // "Remember me": when it is off, the next time the app starts you sign in again
    public void setRemember(boolean remember) { prefs.edit().putBoolean("remember", remember).apply(); }
    public boolean isRemembered()             { return prefs.getBoolean("remember", true); }
    public void clearLocalSession()           { prefs.edit().clear().apply(); }

    private void saveSession(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        SharedPreferences.Editor e = prefs.edit();
        e.putString("access_token", o.get("access_token").getAsString());
        e.putString("refresh_token", o.get("refresh_token").getAsString());
        long expiresIn = o.has("expires_in") ? o.get("expires_in").getAsLong() : 3600;
        e.putLong("expires_at", System.currentTimeMillis() / 1000 + expiresIn);
        if (o.has("user") && o.get("user").isJsonObject()) {
            JsonObject user = o.getAsJsonObject("user");
            e.putString("user_id", user.get("id").getAsString());
            e.putString("email", user.has("email") && !user.get("email").isJsonNull()
                    ? user.get("email").getAsString() : "");
        }
        e.apply();
    }

    // ------------------------------------------------------------------
    // AUTH (call these from inside run(...), they are blocking)
    // ------------------------------------------------------------------
    public void signIn(String email, String password) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        saveSession(request("POST", "/auth/v1/token?grant_type=password", body.toString(), null));
    }

    /** @return true if the user is logged in right away, false if they must confirm their e-mail first */
    public boolean signUp(String email, String password, String studentNo) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        JsonObject data = new JsonObject();
        data.addProperty("student_no", studentNo);
        body.add("data", data);
        String res = request("POST", "/auth/v1/signup", body.toString(), null);
        JsonObject o = JsonParser.parseString(res).getAsJsonObject();
        if (o.has("access_token")) {
            saveSession(res);
            return true;
        }
        return false;
    }

    /** Used by the optional Google sign-in (Part 12). */
    public void signInWithGoogleIdToken(String idToken) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("provider", "google");
        body.addProperty("id_token", idToken);
        saveSession(request("POST", "/auth/v1/token?grant_type=id_token", body.toString(), null));
    }

    /** Used by the browser Google sign-in: we receive the tokens, then ask Supabase who the user is. */
    public void signInWithTokens(String accessToken, String refreshToken) throws Exception {
        prefs.edit().putString("access_token", accessToken).putString("refresh_token", refreshToken)
                .putLong("expires_at", System.currentTimeMillis() / 1000 + 3600).apply();
        String res = request("GET", "/auth/v1/user", null, null);
        JsonObject user = JsonParser.parseString(res).getAsJsonObject();
        prefs.edit().putString("user_id", user.get("id").getAsString())
                .putString("email", user.has("email") && !user.get("email").isJsonNull()
                        ? user.get("email").getAsString() : "").apply();
    }

    public void resetPassword(String email) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        request("POST", "/auth/v1/recover", body.toString(), null);
    }

    public void signOut() {
        try { request("POST", "/auth/v1/logout", null, null); } catch (Exception ignored) { }
        prefs.edit().clear().apply();
    }

    private synchronized void refreshIfNeeded() throws Exception {
        long expiresAt = prefs.getLong("expires_at", 0);
        if (System.currentTimeMillis() / 1000 < expiresAt - 60) return;   // still valid
        String refresh = prefs.getString("refresh_token", null);
        if (refresh == null) throw new IOException("Please sign in again.");
        JsonObject body = new JsonObject();
        body.addProperty("refresh_token", refresh);
        try {
            saveSession(request("POST", "/auth/v1/token?grant_type=refresh_token", body.toString(), null));
        } catch (IOException e) {
            prefs.edit().clear().apply();            // refresh token no longer valid
            throw new IOException("Session expired. Please sign in again.");
        }
    }

    // ------------------------------------------------------------------
    // Generic HTTP request to Supabase. Returns the response text.
    // ------------------------------------------------------------------
    public String request(String method, String path, String jsonBody, String prefer) throws Exception {
        boolean publicEndpoint = path.startsWith("/auth/v1/token") || path.startsWith("/auth/v1/signup")
                || path.startsWith("/auth/v1/recover");
        String token = SupabaseConfig.ANON_KEY;
        if (!publicEndpoint) {
            refreshIfNeeded();
            token = prefs.getString("access_token", SupabaseConfig.ANON_KEY);
        }
        Request.Builder rb = new Request.Builder()
                .url(SupabaseConfig.URL + path)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Authorization", "Bearer " + token);
        if (prefer != null) rb.header("Prefer", prefer);

        RequestBody body = jsonBody != null ? RequestBody.create(jsonBody, JSON) : null;
        if (body == null && !method.equals("GET") && !method.equals("DELETE")) {
            body = RequestBody.create("", JSON);
        }
        rb.method(method, body);

        try (Response r = http.newCall(rb.build()).execute()) {
            String text = r.body() != null ? r.body().string() : "";
            if (!r.isSuccessful()) throw new IOException(extractError(text, r.code()));
            return text;
        }
    }

    // ------------------------------------------------------------------
    // Upload a photo to Supabase Storage. Returns its public URL.
    // ------------------------------------------------------------------
    public String uploadImage(byte[] bytes, String mimeType, String pathInBucket) throws Exception {
        refreshIfNeeded();
        Request req = new Request.Builder()
                .url(SupabaseConfig.URL + "/storage/v1/object/" + SupabaseConfig.BUCKET + "/" + pathInBucket)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Authorization", "Bearer " + prefs.getString("access_token", ""))
                .post(RequestBody.create(bytes, MediaType.parse(mimeType)))
                .build();
        try (Response r = http.newCall(req).execute()) {
            String text = r.body() != null ? r.body().string() : "";
            if (!r.isSuccessful()) throw new IOException(extractError(text, r.code()));
        }
        return SupabaseConfig.URL + "/storage/v1/object/public/" + SupabaseConfig.BUCKET + "/" + pathInBucket;
    }

    private String extractError(String body, int code) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            for (String k : new String[]{"msg", "message", "error_description", "error"}) {
                if (o.has(k) && !o.get(k).isJsonNull()) return o.get(k).getAsString();
            }
        } catch (Exception ignored) { }
        return "Request failed (" + code + ")";
    }
}
