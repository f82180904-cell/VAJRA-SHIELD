package com.myjarvis.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Midnight + cyan + violet "glass" look ke chhote helpers. */
final class Ui {
    static final int BG = Color.parseColor("#050A14");
    static final int BG_TOP = Color.parseColor("#0B1630");
    static final int PANEL = Color.parseColor("#CC101B30");
    static final int EDGE = Color.parseColor("#3338BDF8");
    static final int CYAN = Color.parseColor("#22D3EE");
    static final int ICE = Color.parseColor("#BAE6FD");
    static final int VIOLET = Color.parseColor("#8B5CF6");
    static final int TEXT = Color.parseColor("#EAF6FF");
    static final int MUTED = Color.parseColor("#8AA0BF");
    static final int AMBER = Color.parseColor("#FBBF24");
    static final int RED = Color.parseColor("#FB7185");
    static final int GREEN = Color.parseColor("#34D399");

    private Ui() {
    }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable shape(Context c, int fill, int stroke, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radius));
        if (stroke != 0) d.setStroke(dp(c, 1), stroke);
        return d;
    }

    static TextView text(Context c, String value, float size, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.1f);
        return t;
    }

    static TextView title(Context c, String value) {
        TextView t = text(c, value, 13, CYAN);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.12f);
        t.setPadding(dp(c, 4), dp(c, 18), 0, dp(c, 8));
        return t;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout panel(Context c) {
        LinearLayout l = column(c);
        l.setBackground(shape(c, PANEL, EDGE, 18));
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        l.setLayoutParams(wide(c, 0, 10));
        return l;
    }

    static LinearLayout.LayoutParams wide(Context c, int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(c, top), 0, dp(c, bottom));
        return p;
    }

    static LinearLayout.LayoutParams share(Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p.setMargins(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
        return p;
    }

    static Button button(Context c, String label, int accent, View.OnClickListener click) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(TEXT);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 46));
        b.setMinimumHeight(dp(c, 46));
        b.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
        GradientDrawable body = shape(c, Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent)), 14);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(90, 186, 230, 253)), body, null));
        b.setOnClickListener(click);
        b.setLayoutParams(wide(c, 4, 4));
        return b;
    }

    static EditText input(Context c, String hint, String value) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setTextSize(15);
        e.setBackground(shape(c, Color.parseColor("#0A1222"), EDGE, 12));
        e.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        e.setLayoutParams(wide(c, 4, 4));
        return e;
    }

    @SuppressWarnings("UseSwitchCompatOrMaterialCode")
    static Switch toggle(Context c, String label, boolean on) {
        Switch s = new Switch(c);
        s.setText(label);
        s.setTextColor(TEXT);
        s.setTextSize(15);
        s.setChecked(on);
        s.setPadding(0, dp(c, 8), 0, dp(c, 8));
        s.setLayoutParams(wide(c, 0, 0));
        return s;
    }
}
