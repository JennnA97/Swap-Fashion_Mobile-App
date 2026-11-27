package com.example.swapfashion;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.function.Consumer;

/** Small helpers used by many screens. */
public class Ui {

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    /** A Callback that runs `onOk` on success and shows a Toast on error. */
    public static <T> SupabaseClient.Callback<T> ok(Context c, Consumer<T> onOk) {
        return new SupabaseClient.Callback<T>() {
            @Override public void onSuccess(T result) { onOk.accept(result); }
            @Override public void onError(String message) { toast(c, message); }
        };
    }

    /** Shows the item photo, or the emoji placeholder when there is no photo. */
    public static void showItemImage(Models.Item item, ImageView img, TextView placeholder) {
        if (item.image_url != null && !item.image_url.isEmpty()) {
            img.setVisibility(View.VISIBLE);
            placeholder.setVisibility(View.GONE);
            Glide.with(img.getContext()).load(item.image_url).centerCrop().into(img);
        } else {
            img.setVisibility(View.GONE);
            placeholder.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Keeps the header below the status bar and the bottom bar above the
     * gesture bar / keyboard (needed on Android 15+ where apps draw edge-to-edge).
     * Pass 0 for a view you do not have.
     */
    public static void applyInsets(Activity a, int headerId, int bottomId) {
        View root = a.findViewById(android.R.id.content);
        final View header = headerId != 0 ? a.findViewById(headerId) : null;
        final View bottom = bottomId != 0 ? a.findViewById(bottomId) : null;
        final int headerPad = header != null ? header.getPaddingTop() : 0;
        final int bottomPad = bottom != null ? bottom.getPaddingBottom() : 0;
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            if (header != null) {
                header.setPadding(header.getPaddingLeft(), headerPad + bars.top,
                        header.getPaddingRight(), header.getPaddingBottom());
            }
            if (bottom != null) {
                bottom.setPadding(bottom.getPaddingLeft(), bottom.getPaddingTop(),
                        bottom.getPaddingRight(), bottomPad + Math.max(bars.bottom, ime.bottom));
            }
            return insets;
        });
    }

    // ---------------- time helpers ----------------
    /** "now", "5m", "3h", "2d" */
    public static String timeAgo(String iso) {
        try {
            long s = Duration.between(OffsetDateTime.parse(iso).toInstant(), Instant.now()).getSeconds();
            if (s < 60) return "now";
            if (s < 3600) return (s / 60) + "m";
            if (s < 86400) return (s / 3600) + "h";
            return (s / 86400) + "d";
        } catch (Exception e) {
            return "";
        }
    }

    /** "Today", "Yesterday" or "Earlier" */
    public static String daySection(String iso) {
        try {
            LocalDate d = OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate();
            LocalDate today = LocalDate.now();
            if (d.equals(today)) return "Today";
            if (d.equals(today.minusDays(1))) return "Yesterday";
        } catch (Exception ignored) { }
        return "Earlier";
    }

    /** "Juan Dela Cruz" -> "JD" */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] p = name.trim().split("\\s+");
        if (p.length == 1) return p[0].substring(0, Math.min(2, p[0].length())).toUpperCase();
        return ("" + p[0].charAt(0) + p[1].charAt(0)).toUpperCase();
    }

    /**
     * Makes a header/photo area a share of the screen height (so it is not too tall on small
     * phones or too short on big ones), kept between minDp and maxDp.
     */
    public static void setHeaderHeight(Activity a, int viewId, float share, int minDp, int maxDp) {
        View v = a.findViewById(viewId);
        if (v == null) return;
        float density = a.getResources().getDisplayMetrics().density;
        int screen = a.getResources().getDisplayMetrics().heightPixels;
        int h = Math.round(Math.max(minDp * density, Math.min(maxDp * density, screen * share)));
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        lp.height = h;
        v.setLayoutParams(lp);
    }
}
