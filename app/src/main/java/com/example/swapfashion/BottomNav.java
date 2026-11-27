package com.example.swapfashion;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** Makes the bottom navigation bar (layout_bottom_nav.xml) work on every screen. */
public class BottomNav {

    public static final int HOME = 0, NOTIF = 1, ADD = 2, INBOX = 3, PROFILE = 4, NONE = -1;

    public static void setup(final Activity a, final int active) {
        int[] itemIds = {R.id.navHome, R.id.navNotif, R.id.navAdd, R.id.navInbox, R.id.navProfile};
        int[] iconIds = {R.id.navHomeIcon, R.id.navNotifIcon, 0, R.id.navInboxIcon, R.id.navProfileIcon};
        int[] textIds = {R.id.navHomeText, R.id.navNotifText, 0, R.id.navInboxText, R.id.navProfileText};
        final Class<?>[] targets = {HomeActivity.class, NotificationsActivity.class,
                AddListingActivity.class, InboxActivity.class, ProfileActivity.class};

        for (int i = 0; i < itemIds.length; i++) {
            if (iconIds[i] != 0) {
                int color = ContextCompat.getColor(a, i == active ? R.color.red_primary : R.color.text_muted);
                ((ImageView) a.findViewById(iconIds[i])).setColorFilter(color);
                TextView label = a.findViewById(textIds[i]);
                label.setTextColor(color);
                label.setTypeface(null, i == active ? Typeface.BOLD : Typeface.NORMAL);
            }
            final int index = i;
            a.findViewById(itemIds[i]).setOnClickListener((View v) -> {
                if (index == active) return;
                Intent intent = new Intent(a, targets[index]);
                if (index == HOME) {
                    // go back to the existing Home screen instead of opening a new one
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    a.startActivity(intent);
                } else {
                    a.startActivity(intent);
                    if (!(a instanceof HomeActivity)) a.finish();
                }
            });
        }
    }
}
