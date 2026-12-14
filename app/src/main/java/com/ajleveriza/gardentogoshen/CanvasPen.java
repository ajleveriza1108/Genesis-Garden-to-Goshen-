package com.ajleveriza.gardentogoshen;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Draws the artwork on an Android canvas. */
final class CanvasPen implements Pen {
    private final Canvas canvas;
    private final float ox, oy, k;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    CanvasPen(Canvas canvas, float ox, float oy, float scale) {
        this.canvas = canvas;
        this.ox = ox;
        this.oy = oy;
        this.k = scale;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private void trace(float[] p) {
        path.reset();
        path.moveTo(ox + p[0] * k, oy + p[1] * k);
        for (int i = 2; i + 1 < p.length; i += 2) path.lineTo(ox + p[i] * k, oy + p[i + 1] * k);
    }

    @Override public void poly(float[] xy, int fill, int stroke, float width) {
        trace(xy);
        path.close();
        if (fill != 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            canvas.drawPath(path, paint);
        }
        if (stroke != 0) line(stroke, width);
    }

    @Override public void line(float[] xy, int color, float width) {
        trace(xy);
        line(color, width);
    }

    private void line(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width * k);
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }

    @Override public void text(String s, float x, float y, float size, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextSize(size * k);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Ui.title);
        canvas.drawText(s, ox + x * k, oy + y * k - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
