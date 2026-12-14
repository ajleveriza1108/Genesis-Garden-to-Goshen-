package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** First child is the picture or game, second the controls: stacked when tall, side by side when wide. */
final class Split extends LinearLayout {
    Split(Context c) { super(c); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        boolean wide = MeasureSpec.getSize(wSpec) > MeasureSpec.getSize(hSpec);
        int want = wide ? HORIZONTAL : VERTICAL;
        if (getOrientation() != want) setOrientation(want);
        View main = getChildAt(0), side = getChildAt(1);
        LayoutParams a = (LayoutParams) main.getLayoutParams(), b = (LayoutParams) side.getLayoutParams();
        a.width = wide ? 0 : LayoutParams.MATCH_PARENT;
        a.height = wide ? LayoutParams.MATCH_PARENT : 0;
        a.weight = 1;
        b.width = wide ? Math.min(Ui.dp(getContext(), 340), MeasureSpec.getSize(wSpec) * 2 / 5) : LayoutParams.MATCH_PARENT;
        b.height = LayoutParams.MATCH_PARENT;
        if (!wide) {
            // as tall as its content, but never more than 55% of the screen (it scrolls)
            side.measure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(wSpec), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            b.height = Math.min(side.getMeasuredHeight(), MeasureSpec.getSize(hSpec) * 55 / 100);
        }
        super.onMeasure(wSpec, hSpec);
    }
}
