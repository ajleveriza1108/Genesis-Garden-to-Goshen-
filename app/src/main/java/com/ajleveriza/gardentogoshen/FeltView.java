package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** A felt board: drag figures from the tray onto the picture and move them while telling the story. */
final class FeltView extends View {
    private static final class Piece {
        String art;
        float[] box;
        float x, y;   // centre, in picture units
    }

    private final List<Piece> tray = new ArrayList<>(), placed = new ArrayList<>();
    private String backdrop = "day; ground";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final RectF board = new RectF(), shelf = new RectF();
    private Piece held;
    private float heldX, heldY;
    private int columns = 1, rows = 1;

    FeltView(Context c, List<String> figures) {
        super(c);
        for (String f : figures) {
            Piece p = new Piece();
            p.art = f;
            p.box = Felt.bounds(f);
            tray.add(p);
        }
        setContentDescription("Felt board with figures to move");
    }

    void backdrop(String art) {
        backdrop = art.isEmpty() ? "day; ground" : art;
        invalidate();
    }

    void clear() {
        placed.clear();
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        rows = tray.size() > 6 ? 2 : 1;
        columns = Math.max(1, (tray.size() + rows - 1) / rows);
        float cell = Math.min(w / (float) columns, h * .17f);
        float shelfHeight = cell * rows;
        float bw = Math.min(w, (h - shelfHeight - Ui.dp(getContext(), 8)) * Art.W / Art.H);
        float bh = bw * Art.H / Art.W;
        float top = Math.max(0, (h - shelfHeight - Ui.dp(getContext(), 8) - bh) / 2);
        board.set((w - bw) / 2, top, (w + bw) / 2, top + bh);
        shelf.set(0, h - shelfHeight, w, h);
    }

    private float unit() { return board.width() / Art.W; }

    private void piece(Canvas canvas, Piece p, float cx, float cy, float k) {
        float ox = cx - (p.box[0] + p.box[2]) / 2 * k, oy = cy - (p.box[1] + p.box[3]) / 2 * k;
        Art.scene(new CanvasPen(canvas, ox, oy, k), p.art, false);
    }

    @Override protected void onDraw(Canvas canvas) {
        clip.reset();
        clip.addRoundRect(board, board.width() * .045f, board.width() * .045f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        Art.scene(new CanvasPen(canvas, board.left, board.top, unit()), backdrop, false);
        for (Piece p : placed)
            if (p != held) piece(canvas, p, board.left + p.x * unit(), board.top + p.y * unit(), unit());
        canvas.restore();

        paint.setColor(0xFFDDF1FF);
        canvas.drawRoundRect(shelf, Ui.dp(getContext(), 16), Ui.dp(getContext(), 16), paint);
        float cw = shelf.width() / columns, ch = shelf.height() / rows;
        for (int i = 0; i < tray.size(); i++) {
            Piece p = tray.get(i);
            float w = p.box[2] - p.box[0], h = p.box[3] - p.box[1];
            float k = Math.min(cw * .84f / w, ch * .84f / h);
            piece(canvas, p, shelf.left + (i % columns + .5f) * cw, shelf.top + (i / columns + .5f) * ch, k);
        }
        if (held != null) piece(canvas, held, heldX, heldY, unit());
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                held = null;
                if (shelf.contains(x, y)) {
                    int i = (int) ((y - shelf.top) / (shelf.height() / rows)) * columns + (int) ((x - shelf.left) / (shelf.width() / columns));
                    if (i >= 0 && i < tray.size()) {
                        Piece copy = new Piece();
                        copy.art = tray.get(i).art;
                        copy.box = tray.get(i).box;
                        held = copy;
                    }
                } else {
                    float slack = Ui.dp(getContext(), 8);
                    for (int i = placed.size() - 1; i >= 0 && held == null; i--) {   // the top figure first
                        Piece p = placed.get(i);
                        float hw = (p.box[2] - p.box[0]) / 2 * unit() + slack, hh = (p.box[3] - p.box[1]) / 2 * unit() + slack;
                        if (Math.abs(x - board.left - p.x * unit()) <= hw && Math.abs(y - board.top - p.y * unit()) <= hh) {
                            held = placed.remove(i);
                        }
                    }
                }
                if (held == null) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_MOVE:
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                // let go over the picture to keep it; let go over the tray to put it away
                if (held != null && board.contains(x, y)) {
                    held.x = (x - board.left) / unit();
                    held.y = (y - board.top) / unit();
                    placed.add(held);
                }
                held = null;
                break;
            default:
                return true;
        }
        heldX = x;
        heldY = y;
        invalidate();
        return true;
    }
}
