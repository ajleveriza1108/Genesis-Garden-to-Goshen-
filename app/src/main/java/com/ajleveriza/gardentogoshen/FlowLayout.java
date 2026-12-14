package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Places its children side by side and starts a new line when a row is full. */
final class FlowLayout extends ViewGroup {
    private final int gap;

    FlowLayout(Context c) {
        super(c);
        gap = Ui.dp(c, 6);
    }

    private int arrange(int width, boolean place) {
        int x = 0, y = 0, line = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            if (x > 0 && x + w > width) {
                x = 0;
                y += line + gap;
                line = 0;
            }
            if (place) v.layout(x, y, x + w, y + h);
            x += w + gap;
            line = Math.max(line, h);
        }
        return y + line;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int width = MeasureSpec.getSize(wSpec);
        for (int i = 0; i < getChildCount(); i++)
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        setMeasuredDimension(width, arrange(width, false));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        arrange(r - l, true);
    }
}
