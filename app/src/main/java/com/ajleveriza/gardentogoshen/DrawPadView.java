package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/** The journal drawing pad. Lines are kept as fractions of the pad, so turning the tablet is safe. */
final class DrawPadView extends View {
    private static final class Stroke {
        final int colour;
        final ArrayList<float[]> points = new ArrayList<>();
        Stroke(int colour) { this.colour = colour; }
    }

    private final ArrayList<Stroke> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private Bitmap earlier;
    private boolean changed;
    int colour = 0xFF1F2A56;

    DrawPadView(Context c, Bitmap earlier) {
        super(c);
        this.earlier = earlier;
        setContentDescription("Drawing pad");
    }

    boolean changed() { return changed; }

    void clear() {
        strokes.clear();
        earlier = null;
        changed = true;
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, w * 2 / 3);
    }

    private void paintTo(Canvas canvas, float w, float h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.WHITE);
        canvas.drawRect(0, 0, w, h, paint);
        if (earlier != null) canvas.drawBitmap(earlier, null, new RectF(0, 0, w, h), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(w * .014f);
        for (Stroke s : strokes) {
            paint.setColor(s.colour);
            path.reset();
            path.moveTo(s.points.get(0)[0] * w, s.points.get(0)[1] * h);
            for (float[] p : s.points) path.lineTo(p[0] * w + .1f, p[1] * h);
            canvas.drawPath(path, paint);
        }
    }

    Bitmap snapshot() {
        Bitmap b = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888);
        paintTo(new Canvas(b), 900, 600);
        return b;
    }

    @Override protected void onDraw(Canvas canvas) { paintTo(canvas, getWidth(), getHeight()); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            strokes.add(new Stroke(colour));
            changed = true;
        }
        if (!strokes.isEmpty() && getWidth() > 0 && e.getAction() != MotionEvent.ACTION_CANCEL) {
            strokes.get(strokes.size() - 1).points.add(new float[]{e.getX() / getWidth(), e.getY() / getHeight()});
            invalidate();
        }
        return true;
    }
}
