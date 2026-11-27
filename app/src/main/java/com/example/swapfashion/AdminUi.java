package com.example.swapfashion;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers so the admin list screens can build their rows in a few lines. */
public class AdminUi {

    public static LinearLayout card(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_plain);
        card.setPadding(40, 36, 40, 36);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 28;
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView text(Context c, String s, int sp, int colorRes, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(c.getColor(colorRes));
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        t.setPadding(0, 4, 0, 4);
        return t;
    }

    /** A row that pushes its buttons to the right. */
    public static LinearLayout buttonRow(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.END);
        row.setPadding(0, 20, 0, 0);
        return row;
    }

    public static TextView button(Context c, String label, boolean filled, Runnable onClick) {
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(13);
        t.setPadding(44, 22, 44, 22);
        t.setTextColor(c.getColor(filled ? R.color.white : R.color.red_primary));
        t.setBackgroundResource(filled ? R.drawable.bg_btn_red : R.drawable.bg_btn_outline_red);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = 20;
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> onClick.run());
        return t;
    }
}
