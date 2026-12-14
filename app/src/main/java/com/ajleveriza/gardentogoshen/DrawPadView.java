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
import java.util.Locale;

/**
 * The journal page: draw with a finger, and drag stickers around.
 * Everything is kept as fractions of the pad, so turning the tablet is safe.
 */
final class DrawPadView extends View {
    private static final class Stroke {
        final int colour;
        final ArrayList<float[]> points = new ArrayList<>();
        Stroke(int colour) { this.colour = colour; }
    }

    private static final class Sticker {
        final String name;
        float x, y;   // centre
        Sticker(String name, float x, float y) { this.name = name; this.x = x; this.y = y; }
    }

    private static final float SIZE = .18f;   // of the pad's width

    private final ArrayList<Stroke> strokes = new ArrayList<>();
    private final ArrayList<Sticker> stickers = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private Bitmap earlier;
    private Stroke drawing;
    private Sticker held;
    private float grabX, grabY;
    private boolean changed;
    int colour = 0xFF1F2A56;

    /** placed is what placed() returned when the page was last saved. */
    DrawPadView(Context c, Bitmap earlier, String placed) {
        super(c);
        this.earlier = earlier;
        for (String one : placed.split(";")) {
            String[] part = one.split(",");
            if (part.length != 3) continue;
            try {
                stickers.add(new Sticker(part[0], Float.parseFloat(part[1]), Float.parseFloat(part[2])));
            } catch (NumberFormatException ignored) {
                // a damaged entry is skipped
            }
        }
        setContentDescription("Drawing and sticker page");
    }

    boolean changed() { return changed; }

    void add(String name) {
        int n = stickers.size() % 7;
        stickers.add(new Sticker(name, .2f + .1f * n, n % 2 == 0 ? .4f : .6f));
        changed = true;
        invalidate();
    }

    void removeSticker() {
        if (stickers.isEmpty()) return;
        stickers.remove(stickers.size() - 1);
        changed = true;
        invalidate();
    }

    String placed() {
        StringBuilder b = new StringBuilder();
        for (Sticker s : stickers) b.append(String.format(Locale.US, "%s,%.4f,%.4f;", s.name, s.x, s.y));
        return b.toString();
    }

    void clear() {
        strokes.clear();
        stickers.clear();
        earlier = null;
        changed = true;
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, w * 2 / 3);
    }

    private void paintInk(Canvas canvas, float w, float h) {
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

    private void paintStickers(Canvas canvas, float w, float h) {
        float side = w * SIZE;
        for (Sticker s : stickers)
            Art.icon(new CanvasPen(canvas, s.x * w - side / 2, s.y * h - side / 2, side / 100), s.name, false);
    }

    /** The drawing without stickers, so that they can still be moved next time. */
    Bitmap ink() {
        Bitmap b = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888);
        paintInk(new Canvas(b), 900, 600);
        return b;
    }

    /** The finished page, shown in My Journal. */
    Bitmap snapshot() {
        Bitmap b = ink();
        paintStickers(new Canvas(b), 900, 600);
        return b;
    }

    @Override protected void onDraw(Canvas canvas) {
        paintInk(canvas, getWidth(), getHeight());
        paintStickers(canvas, getWidth(), getHeight());
    }

    private Sticker at(float x, float y) {
        float reach = getWidth() * SIZE / 2;
        for (int i = stickers.size() - 1; i >= 0; i--) {
            Sticker s = stickers.get(i);
            if (Math.abs(x - s.x * getWidth()) <= reach && Math.abs(y - s.y * getHeight()) <= reach) return s;
        }
        return null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float w = getWidth(), h = getHeight(), x = e.getX(), y = e.getY();
        if (w <= 0 || h <= 0) return true;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            held = at(x, y);
            drawing = null;
            if (held != null) {
                grabX = held.x - x / w;
                grabY = held.y - y / h;
            } else {
                drawing = new Stroke(colour);
                drawing.points.add(new float[]{x / w, y / h});
                strokes.add(drawing);
                changed = true;
            }
        } else if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
            if (held != null) {
                float nx = x / w + grabX, ny = y / h + grabY;
                if (nx != held.x || ny != held.y) changed = true;
                held.x = nx;
                held.y = ny;
                // dragged off the page: take it away
                if (action == MotionEvent.ACTION_UP && (x < 0 || y < 0 || x > w || y > h)) {
                    stickers.remove(held);
                    changed = true;
                }
            } else if (drawing != null) {
                drawing.points.add(new float[]{x / w, y / h});
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            held = null;
            drawing = null;
        }
        invalidate();
        return true;
    }
}
