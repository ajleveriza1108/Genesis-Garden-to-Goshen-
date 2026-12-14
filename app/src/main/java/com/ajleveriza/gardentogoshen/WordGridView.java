package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/** Word search: drag from the first letter to the last, or tap the first and then the last. */
final class WordGridView extends View {
    interface Listener { void onFound(int word); }

    private static final int[] COLOURS = {0x99FF9D42, 0x995BBF6A, 0x994FB3E8, 0x99F08AA4, 0x99A88BEB, 0x99FFC94A};
    private final Games.Grid grid;
    private final String[] words;
    private final boolean[] found;
    private final Listener listener;
    private final ArrayList<int[]> marks = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float left, top, cell;
    private int startR = -1, startC = -1, endR, endC;
    private boolean anchored;

    WordGridView(Context c, String[] words, long seed, Listener listener) {
        super(c);
        this.words = words;
        this.listener = listener;
        this.grid = Games.wordSearch(words, seed);
        this.found = new boolean[words.length];
        setContentDescription("Word search grid");
    }

    private void mark(Canvas canvas, int[] m, int colour) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(cell * .76f);
        paint.setColor(colour);
        canvas.drawLine(left + (m[1] + .5f) * cell, top + (m[0] + .5f) * cell, left + (m[3] + .5f) * cell + .1f, top + (m[2] + .5f) * cell, paint);
    }

    @Override protected void onDraw(Canvas canvas) {
        float side = Math.min(getWidth(), getHeight()) * .97f;
        left = (getWidth() - side) / 2;
        top = (getHeight() - side) / 2;
        cell = side / grid.n;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.WHITE);
        canvas.drawRoundRect(new RectF(left, top, left + side, top + side), cell * .4f, cell * .4f, paint);
        for (int i = 0; i < marks.size(); i++) mark(canvas, marks.get(i), COLOURS[i % COLOURS.length]);
        if (startR >= 0) mark(canvas, new int[]{startR, startC, endR, endC}, 0x661F2A56);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Ui.title);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(cell * .64f);
        paint.setColor(Ui.NAVY);
        for (int r = 0; r < grid.n; r++)
            for (int c = 0; c < grid.n; c++)
                canvas.drawText(String.valueOf(grid.cells[r * grid.n + c]), left + (c + .5f) * cell,
                        top + (r + .5f) * cell - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private int clamp(float v) { return Math.max(0, Math.min(grid.n - 1, (int) Math.floor(v))); }

    private void check(int r1, int c1, int r2, int c2) {
        int word = grid.find(r1, c1, r2, c2, words);
        if (word >= 0 && !found[word]) {
            found[word] = true;
            marks.add(new int[]{r1, c1, r2, c2});
            listener.onFound(word);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (cell == 0) return true;
        int r = clamp((e.getY() - top) / cell), c = clamp((e.getX() - left) / cell);
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                if (!anchored) { startR = r; startC = c; }
                endR = r;
                endC = c;
                break;
            case MotionEvent.ACTION_MOVE:
                endR = r;
                endC = c;
                break;
            case MotionEvent.ACTION_UP:
                if (!anchored && r == startR && c == startC) {
                    anchored = true;               // first letter tapped; wait for the last one
                } else {
                    check(startR, startC, r, c);
                    anchored = false;
                    startR = -1;
                }
                break;
            default:
                anchored = false;
                startR = -1;
        }
        invalidate();
        return true;
    }
}
