package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/** Trace the dotted outline with a finger. */
final class TraceView extends View {
    interface Listener { void onProgress(int percent); }

    private final float[][] shape;
    private final float[] samples;
    private final boolean[] hit;
    private final String name;
    private final android.graphics.Bitmap picture;
    private final Listener listener;
    private final ArrayList<ArrayList<float[]>> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float left, top, scale, lastX, lastY;

    TraceView(Context c, String name, Listener listener) {
        super(c);
        this.name = name;
        this.listener = listener;
        float[][] drawn = IconAssets.outline(c, name, false);   // the outline of the app's own picture when there is one
        shape = drawn != null ? drawn : Games.traceShape(name);
        picture = drawn != null ? IconAssets.picture(c, name, false) : null;
        samples = Games.samples(shape, 2);
        hit = new boolean[samples.length / 2];
        setContentDescription("Trace the " + name);
    }

    void clear() {
        strokes.clear();
        for (int i = 0; i < hit.length; i++) hit[i] = false;
        listener.onProgress(0);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float side = Math.min(getWidth(), getHeight()) * .96f;
        left = (getWidth() - side) / 2;
        top = (getHeight() - side) / 2;
        scale = side / 100;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.WHITE);
        canvas.drawRoundRect(new android.graphics.RectF(left, top, left + side, top + side), 6 * scale, 6 * scale, paint);
        canvas.saveLayerAlpha(left, top, left + side, top + side, 46);
        if (picture != null) canvas.drawBitmap(picture, null, new android.graphics.RectF(left, top, left + side, top + side), null);
        else Art.icon(new CanvasPen(canvas, left, top, scale), name, false);
        canvas.restore();

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(1.4f * scale);
        paint.setColor(0xFF7A83AD);
        paint.setPathEffect(new DashPathEffect(new float[]{2 * scale, 2.6f * scale}, 0));
        for (float[] s : shape) {
            path.reset();
            path.moveTo(left + s[0] * scale, top + s[1] * scale);
            for (int i = 2; i + 1 < s.length; i += 2) path.lineTo(left + s[i] * scale, top + s[i + 1] * scale);
            canvas.drawPath(path, paint);
        }
        paint.setPathEffect(null);

        paint.setStrokeWidth(3.4f * scale);
        paint.setColor(0xFF2FA35A);
        for (ArrayList<float[]> s : strokes) {
            path.reset();
            path.moveTo(left + s.get(0)[0] * scale, top + s.get(0)[1] * scale);
            for (float[] p : s) path.lineTo(left + p[0] * scale + .1f, top + p[1] * scale);
            canvas.drawPath(path, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (scale == 0) return true;
        float x = (e.getX() - left) / scale, y = (e.getY() - top) / scale;
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            strokes.add(new ArrayList<float[]>());
            lastX = x;
            lastY = y;
        }
        if (strokes.isEmpty()) return true;
        if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE || e.getAction() == MotionEvent.ACTION_UP) {
            strokes.get(strokes.size() - 1).add(new float[]{x, y});
            int count = Games.cover(samples, hit, lastX, lastY, x, y, 5);
            lastX = x;
            lastY = y;
            listener.onProgress(count * 100 / hit.length);
            invalidate();
        }
        return true;
    }
}
