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
    static void draw(Context c, Canvas canvas, String name, float x, float y, float side, boolean decorative) {
        Bitmap b = picture(c, name, decorative);
        if (b != null) canvas.drawBitmap(b, null, new RectF(x, y, x + side, y + side), PAINT);
        else Art.icon(new CanvasPen(canvas, x, y, side / 100), name, false);
    }
}
