package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** A picture cut into square-cornered pieces. Drag one piece onto another, or tap two, to swap them. */
final class JigsawView extends View {
    private final Bitmap picture;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect from = new Rect();
    private final RectF frame = new RectF(), to = new RectF();
    private final Runnable solved;
    private int columns, rows, held = -1, chosen = -1;
    private int[] order;
    private float touchX, touchY;
    private boolean finished;

    JigsawView(Context c, Bitmap picture, int columns, int rows, int[] order, Runnable solved) {
        super(c);
        this.picture = picture;
        this.solved = solved;
        cut(columns, rows, order);
        setContentDescription("Jigsaw puzzle");
    }

    void cut(int columns, int rows, int[] order) {
        this.columns = columns;
        this.rows = rows;
        this.order = order;
        held = chosen = -1;
        finished = false;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        float ratio = picture.getHeight() / (float) picture.getWidth();
        float fw = Math.min(w, h / ratio), fh = fw * ratio;
        frame.set((w - fw) / 2, (h - fh) / 2, (w + fw) / 2, (h + fh) / 2);
    }

    private void cell(int i, float shrink) {
        float w = frame.width() / columns, h = frame.height() / rows;
        float x = frame.left + i % columns * w, y = frame.top + i / columns * h;
        to.set(x + shrink, y + shrink, x + w - shrink, y + h - shrink);
    }

    private void part(int piece) {
        int w = picture.getWidth() / columns, h = picture.getHeight() / rows;
        int x = piece % columns * w, y = piece / columns * h;
        from.set(x, y, x + w, y + h);
    }

    private int cellAt(float x, float y) {
        if (!frame.contains(x, y)) return -1;
        int c = Math.min(columns - 1, (int) ((x - frame.left) * columns / frame.width()));
        int r = Math.min(rows - 1, (int) ((y - frame.top) * rows / frame.height()));
        return r * columns + c;
    }

    @Override protected void onDraw(Canvas canvas) {
        float gap = finished ? 0 : Ui.dp(getContext(), 2);
        for (int i = 0; i < order.length; i++) {
            if (i == held) continue;
            part(order[i]);
            cell(i, gap);
            canvas.drawBitmap(picture, from, to, paint);
            if (i == chosen) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Ui.dp(getContext(), 5));
                paint.setColor(0xFFFFC94A);
                canvas.drawRect(to, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF000000);
            }
        }
        if (held >= 0) {
            part(order[held]);
            cell(held, gap);
            to.offsetTo(touchX - to.width() / 2, touchY - to.height() / 2);
            canvas.drawBitmap(picture, from, to, paint);
        }
    }

    private void swap(int a, int b) {
        int t = order[a];
        order[a] = order[b];
        order[b] = t;
        chosen = -1;
        if (Games.inOrder(order)) {
            finished = true;
            solved.run();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (finished) return false;
        touchX = e.getX();
        touchY = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                held = cellAt(touchX, touchY);
                if (held < 0) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_UP:
                int end = cellAt(touchX, touchY), start = held;
                held = -1;
                if (start >= 0 && end >= 0) {
                    if (end != start) swap(start, end);
                    else if (chosen >= 0 && chosen != end) swap(chosen, end);
                    else chosen = chosen == end ? -1 : end;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                held = -1;
                break;
            default:
                break;
        }
        invalidate();
        return true;
    }
}
