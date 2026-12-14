package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours, fonts and the rounded, raised look of the screens. */
final class Ui {
    static final int NAVY = 0xFF1F2A56, SOFT = 0xFF5A6386, CREAM = 0xFFFFF6E3, WHITE = 0xFFFFFFFF;
    static final int SKY = 0xFF4FB3E8, LEAF = 0xFF5BBF6A, CORAL = 0xFFFF7A66, SUN = 0xFFFFC94A, GOLD = 0xFFD99A1C, GRAPE = 0xFFA88BEB, BERRY = 0xFFF08AA4;
    static Typeface title = Typeface.DEFAULT_BOLD, body = Typeface.DEFAULT;

    static void init(Context c) {
        title = Typeface.createFromAsset(c.getAssets(), "fonts/title.ttf");
        body = Typeface.createFromAsset(c.getAssets(), "fonts/body.ttf");
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    static GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    static GradientDrawable gradient(int top, int bottom, float radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        d.setCornerRadius(radius);
        return d;
    }

    private static Drawable layer(Context c, int color, int lift, int sink) {
        float r = dp(c, 22);
        LayerDrawable d = new LayerDrawable(new Drawable[]{round(mix(color, 0xFF000000, .26f), r), gradient(mix(color, WHITE, .28f), color, r)});
        d.setLayerInset(0, 0, sink, 0, 0);
        d.setLayerInset(1, 0, sink, 0, lift);
        return d;
    }

    /** A button that looks raised and goes down when pressed. */
    static Drawable raised(Context c, int color) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, layer(c, color, dp(c, 2), dp(c, 3)));
        s.addState(new int[]{}, layer(c, color, dp(c, 5), 0));
        return s;
    }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(body);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    static TextView heading(Context c, String s, float sp) {
        TextView t = text(c, s, sp, NAVY);
        t.setTypeface(title);
        t.setLineSpacing(0, 1f);
        return t;
    }

    static void paint(Button b, Context c, int color) {
        b.setBackground(raised(c, color));
        b.setTextColor(color == NAVY ? WHITE : NAVY);
        b.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 13));
    }

    static Button button(Context c, String label, int color, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTypeface(title);
        b.setTextSize(18);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 60));
        b.setMinimumHeight(dp(c, 60));
        b.setMinWidth(dp(c, 56));
        b.setMinimumWidth(dp(c, 56));
        b.setGravity(Gravity.CENTER);
        paint(b, c, color);
        b.setOnClickListener(l);
        return b;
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

    static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        l.setBackground(round(WHITE, dp(c, 22)));
        l.setElevation(dp(c, 3));
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        return l;
    }

    static LinearLayout.LayoutParams wide(Context c, int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, topMargin);
        return p;
    }

    static LinearLayout.LayoutParams share(Context c, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        p.setMargins(dp(c, margin), dp(c, margin), dp(c, margin), dp(c, margin));
        return p;
    }
}
