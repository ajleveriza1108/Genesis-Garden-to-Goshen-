package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Shows the painted picture when it has been added, otherwise the drawn scene or a single object. */
final class ArtView extends View {
    private final Bitmap painted;
    private final String spec;
    private final boolean icon;
    private final Path clip = new Path();
    private final RectF box = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private ArtView(Context c, String spec, Bitmap painted, boolean icon) {
        super(c);
        this.spec = spec;
        this.painted = painted;
        this.icon = icon;
    }

    static ArtView scene(Context c, String spec, String name, int width) {
        return new ArtView(c, spec, name == null ? null : Data.picture(c, name, width), false);
    }

    static ArtView icon(Context c, String name) {
        ArtView v = new ArtView(c, name, IconAssets.picture(c, name, false), true);
        v.setContentDescription(name);
        return v;
    }

    static ArtView uiIcon(Context c, String name) {
        ArtView v = new ArtView(c, name, IconAssets.picture(c, name, true), true);
        v.setContentDescription(name);
        return v;
    }

    private float ratio() {
        if (painted != null) return painted.getHeight() / (float) painted.getWidth();
        return icon ? 1f : Art.H / Art.W;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        if (MeasureSpec.getMode(hSpec) != MeasureSpec.EXACTLY) {
            int wanted = Math.round(w * ratio());
            h = MeasureSpec.getMode(hSpec) == MeasureSpec.AT_MOST ? Math.min(wanted, h) : wanted;
        }
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        float r = ratio(), w = getWidth(), h = getWidth() * r;
        if (h > getHeight()) { h = getHeight(); w = h / r; }
        float x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
        if (icon) {
            if (painted != null) canvas.drawBitmap(painted, null, new RectF(x, y, x + w, y + h), paint);
            else Art.icon(new CanvasPen(canvas, x, y, w / 100), spec, false);
            return;
        }
        box.set(x, y, x + w, y + h);
        clip.reset();
        clip.addRoundRect(box, w * .045f, w * .045f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        if (painted != null) canvas.drawBitmap(painted, null, box, paint);
        else Art.scene(new CanvasPen(canvas, x, y, w / Art.W), spec, false);
        canvas.restore();
    }
}
