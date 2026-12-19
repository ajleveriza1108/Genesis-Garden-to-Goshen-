package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.LruCache;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;

/** Bundled offline icons. Decorative symbols are separate from exact game objects. */
final class IconAssets {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };
    private static final HashSet<String> MISSING = new HashSet<>();
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static Bitmap load(Context c, String name) {
        if (name == null || !name.matches("[a-z_]+")) return null;
        Bitmap hit = CACHE.get(name);
        if (hit != null) return hit;
        if (MISSING.contains(name)) return null;
        try (InputStream in = c.getAssets().open("icons/" + name + ".png")) {
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b != null) { CACHE.put(name, b); return b; }
        } catch (IOException ignored) { }
        MISSING.add(name);
        return null;
    }
    static Bitmap picture(Context c, String name, boolean decorative) {
        Bitmap b = decorative ? load(c, "ui_" + name) : null;
        return b == null ? load(c, name) : b;
    }
    private static final HashMap<String, float[][]> LINES = new HashMap<>();

    /**
     * Clean outlines of an exact object picture in a 100 x 100 box, made from the picture itself (see Outline).
     * inside = true adds the lines between its main colours, for coloring; false gives the outer shape, for tracing.
     * Null when there is no picture for that name.
     */
    static float[][] outline(Context c, String name, boolean inside) {
        String key = name + (inside ? "+" : "");
        synchronized (LINES) {
            if (LINES.containsKey(key)) return LINES.get(key);
        }
        float[][] out = null;
        Bitmap b = load(c, name);
        if (b == null) b = drawn(name);                     // pictures that are only drawn in code, like the harp
        if (b != null) {
            try {
                int w = b.getWidth(), h = b.getHeight();
                int[] px = new int[w * h];
                b.getPixels(px, 0, w, 0, 0, w, h);
                out = inside ? Outline.drawing(px, w, h, 5) : Outline.outer(px, w, h);
                if (out.length == 0) out = null;
            } catch (RuntimeException | OutOfMemoryError e) {
                out = null;
            }
        }
        synchronized (LINES) {
            LINES.put(key, out);
        }
        return out;
    }

    /** A drawn-only picture on a see-through square, so it can be outlined like the others. */
    private static Bitmap drawn(String name) {
        try {
            int side = 160;
            Bitmap b = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(b);
            Art.icon(new CanvasPen(canvas, 0, 0, side / 100f), name, false);
            int[] px = new int[side * side];
            b.getPixels(px, 0, side, 0, 0, side, side);
            for (int p : px) if ((p >>> 24) > 0) return b;
            return null;                                  // nothing was drawn for this name
        } catch (RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    static void draw(Context c, Canvas canvas, String name, float x, float y, float side, boolean decorative) {
        Bitmap b = picture(c, name, decorative);
        if (b != null) canvas.drawBitmap(b, null, new RectF(x, y, x + side, y + side), PAINT);
        else Art.icon(new CanvasPen(canvas, x, y, side / 100), name, false);
    }
}
