package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/** Drag from the first picture to the second without crossing a wall. */
final class MazeView extends View {
    private static final int N = 8;
    private final String from, to;
    private final Runnable solved;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayList<Integer> trail = new ArrayList<>();
    private int[] walls;
    private float left, top, cell;
    private boolean done;

    MazeView(Context c, String from, String to, long seed, Runnable solved) {
        super(c);
        this.from = from;
        this.to = to;
        this.solved = solved;
        setContentDescription("Maze from the " + from + " to the " + to);
        reset(seed);
    }

    void reset(long seed) {
        walls = Games.maze(N, N, seed);
        trail.clear();
        trail.add(0);
        done = false;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float side = Math.min(getWidth(), getHeight()) * .96f;
        left = (getWidth() - side) / 2;
        top = (getHeight() - side) / 2;
        cell = side / N;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFE9F7DF);
        canvas.drawRoundRect(new RectF(left, top, left + side, top + side), cell * .3f, cell * .3f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(cell * .34f);
        paint.setColor(0xAAFFC94A);
        for (int i = 1; i < trail.size(); i++) {
            int a = trail.get(i - 1), b = trail.get(i);
            canvas.drawLine(cx(a), cy(a), cx(b), cy(b), paint);
        }

        paint.setStrokeWidth(Math.max(3, cell * .12f));
        paint.setColor(0xFF2F7D46);
        for (int i = 0; i < N * N; i++) {
            float x = left + (i % N) * cell, y = top + (i / N) * cell;
            if ((walls[i] & Games.N) != 0) canvas.drawLine(x, y, x + cell, y, paint);
            if ((walls[i] & Games.WEST) != 0) canvas.drawLine(x, y, x, y + cell, paint);
            if (i % N == N - 1 && (walls[i] & Games.E) != 0) canvas.drawLine(x + cell, y, x + cell, y + cell, paint);
            if (i / N == N - 1 && (walls[i] & Games.S) != 0) canvas.drawLine(x, y + cell, x + cell, y + cell, paint);
        }

        picture(canvas, to, N * N - 1);
        int here = trail.get(trail.size() - 1);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.WHITE);
        canvas.drawCircle(cx(here), cy(here), cell * .42f, paint);
        picture(canvas, from, here);
    }

    private float cx(int i) { return left + (i % N + .5f) * cell; }

    private float cy(int i) { return top + (i / N + .5f) * cell; }

    private void picture(Canvas canvas, String name, int at) {
        float s = cell * .78f;
        Art.icon(new CanvasPen(canvas, cx(at) - s / 2, cy(at) - s / 2, s / 100), name, false);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        if (done || cell == 0) return true;
        int tx = (int) Math.floor((e.getX() - left) / cell), ty = (int) Math.floor((e.getY() - top) / cell);
        if (tx < 0 || ty < 0 || tx >= N || ty >= N) return true;
        boolean moved = true;
        while (moved && !done) {
            moved = false;
            int here = trail.get(trail.size() - 1), x = here % N, y = here / N;
            int[] tries = {tx != x ? here + Integer.signum(tx - x) : -1, ty != y ? here + Integer.signum(ty - y) * N : -1};
            for (int next : tries) {
                // only move when the finger is in the same row or column, so corners are never cut
                if (next < 0 || (tx != x && ty != y && Math.abs(tx - x) + Math.abs(ty - y) > 2)) continue;
                if (!Games.canMove(walls, N, N, here, next)) continue;
                if (trail.size() > 1 && trail.get(trail.size() - 2) == next) trail.remove(trail.size() - 1);
                else trail.add(next);
                moved = x != tx || y != ty;
                if (next == N * N - 1) {
                    done = true;
                    solved.run();
                }
                break;
            }
            if (trail.get(trail.size() - 1) == ty * N + tx) moved = false;
            if (trail.size() > 4 * N * N) break;
        }
        invalidate();
        return true;
    }
}
