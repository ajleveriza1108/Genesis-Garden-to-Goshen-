package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** Live responsive split: remeasure existing children instead of restarting a game or story. */
final class Split extends LinearLayout {
    private final boolean reading;
    Split(Context c, boolean reading) { super(c); this.reading = reading; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        if (getChildCount() != 2) { super.onMeasure(wSpec, hSpec); return; }
        int width = MeasureSpec.getSize(wSpec), height = MeasureSpec.getSize(hSpec);
        float density = getResources().getDisplayMetrics().density;
        int w = Math.round(width / density), h = Math.round(height / density);
        boolean wide = Adaptive.twoPane(w, h);
        int want = wide ? HORIZONTAL : VERTICAL;
        if (getOrientation() != want) setOrientation(want);
        View main = getChildAt(0), side = getChildAt(1);
        LayoutParams a = (LayoutParams) main.getLayoutParams(), b = (LayoutParams) side.getLayoutParams();
        a.width = wide ? 0 : LayoutParams.MATCH_PARENT;
        a.height = wide ? LayoutParams.MATCH_PARENT : 0;
        a.weight = 1;
        b.weight = 0;
        b.width = wide ? Ui.dp(getContext(), Adaptive.sideWidth(w)) : LayoutParams.MATCH_PARENT;
        b.height = LayoutParams.MATCH_PARENT;
        if (!wide) {
            side.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int desired = Math.round(side.getMeasuredHeight() / density);
            b.height = Math.min(height, Ui.dp(getContext(), Adaptive.sideHeight(h, desired, reading)));
        }
        super.onMeasure(wSpec, hSpec);
    }
}
