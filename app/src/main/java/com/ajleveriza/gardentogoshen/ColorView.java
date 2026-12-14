package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/** A colouring page: tap an area to fill it. */
final class ColorView extends View {
    private static final int W = 1000, H = 750;
    private final Bitmap page = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final int[] pixels = new int[W * H];
    private final ArrayList<int[]> undo = new ArrayList<>();
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect box = new Rect();
    private final Runnable painted;
    int colour = 0xFFE5484D;

    ColorView(Context c, String scene, Runnable painted) {
        super(c);
        this.painted = painted;
        setContentDescription("Colouring page. Choose a colour, then tap a shape.");
        load(scene);
    }

    void load(String scene) {
        Canvas canvas = new Canvas(page);
        canvas.drawColor(0xFFFFFFFF);
        Art.scene(new CanvasPen(canvas, 0, 0, W / Art.W), scene, true);
        page.getPixels(pixels, 0, W, 0, 0, W, H);
        undo.clear();
        invalidate();
    }

    void undo() {
        if (undo.isEmpty()) return;
        int[] last = undo.remove(undo.size() - 1);
        System.arraycopy(last, 0, pixels, 0, pixels.length);
        page.setPixels(pixels, 0, W, 0, 0, W, H);
        invalidate();
    }

    void clear(String scene) { load(scene); }

    @Override protected void onDraw(Canvas canvas) {
        float scale = Math.min(getWidth() / (float) W, getHeight() / (float) H);
        int w = Math.round(W * scale), h = Math.round(H * scale);
        box.set((getWidth() - w) / 2, (getHeight() - h) / 2, (getWidth() + w) / 2, (getHeight() + h) / 2);
        canvas.drawBitmap(page, null, box, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP && box.width() > 0) {
            int x = (int) ((e.getX() - box.left) * W / box.width()), y = (int) ((e.getY() - box.top) * H / box.height());
            int[] before = pixels.clone();
            if (Games.floodFill(pixels, W, H, x, y, colour)) {
                undo.add(before);
                if (undo.size() > 8) undo.remove(0);
                page.setPixels(pixels, 0, W, 0, 0, W, H);
                invalidate();
                performClick();
                painted.run();
            }
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }
}
