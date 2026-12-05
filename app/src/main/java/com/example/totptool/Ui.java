package com.example.totptool;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

/** Shared neon-glass look and animations. */
final class Ui {
    static final int BG = 0xFF070B1A, CARD = 0xE6141B34, CYAN = 0xFF22D3EE,
            VIOLET = 0xFF8B5CF6, PINK = 0xFFEC4899, MUTED = 0xFF8A94B8;

    static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable shape(Context c, int radius, int... colors) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                colors.length > 1 ? colors : new int[]{colors[0], colors[0]});
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    static Button button(Context c, String label, Runnable action) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66FFFFFF),
                shape(c, 16, VIOLET, 0xFF2563EB, CYAN), null));
        b.setOnClickListener(v -> action.run());
        b.setOnTouchListener((v, e) -> {
            press(v, e);
            return false;
        });
        return b;
    }

    static void press(View v, MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN)
            v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start();
        else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL)
            v.animate().scaleX(1).scaleY(1).setDuration(160).start();
    }

    static EditText input(Context c, String hint) {
        EditText t = new EditText(c);
        t.setHint(hint);
        t.setSingleLine(true);
        t.setTextColor(Color.WHITE);
        t.setHintTextColor(MUTED);
        GradientDrawable g = shape(c, 14, 0xFF0C1228);
        g.setStroke(dp(c, 1), 0x668B5CF6);
        t.setBackground(g);
        t.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        return t;
    }

    static TextView text(Context c, String s, int size, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = shape(c, 22, CARD, 0xE61B1440);
        g.setStroke(dp(c, 1), 0x5522D3EE);
        l.setBackground(g);
        l.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        return l;
    }

    static void add(LinearLayout parent, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(parent.getContext(), 10);
        parent.addView(child, p);
    }

    static void enter(View v, int order) {
        v.setAlpha(0);
        v.setTranslationY(dp(v.getContext(), 40));
        v.animate().alpha(1).translationY(0).setStartDelay(order * 90L).setDuration(420)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    /** Slowly shifting background gradient. Cancel the returned animator when done. */
    static ValueAnimator aurora(View v) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{BG, 0xFF1E1250, BG});
        v.setBackground(g);
        ValueAnimator a = ValueAnimator.ofArgb(0xFF1E1250, 0xFF06384A, 0xFF3B0F3F);
        a.setDuration(6000);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.addUpdateListener(x -> g.setColors(new int[]{BG, (int) x.getAnimatedValue(), BG}));
        return a;
    }
}
