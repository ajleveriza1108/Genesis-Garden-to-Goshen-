package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** A story map: stops along a winding path. Stops 0-23 are Genesis, 24-31 the parables, 32-35 Exodus. */
final class JourneyView extends View {
    interface Listener { void onStop(int stop); }

    static final String[] NAMES = {"Creation", "Adam and Eve", "Cain and Abel", "Noah's ark", "The rainbow", "Tower of Babel",
            "God calls Abram", "Abram and Lot", "Count the stars", "Hagar", "Three visitors", "Isaac is born", "Abraham and Isaac", "A wife for Isaac",
            "Jacob and Esau", "Jacob's ladder", "Jacob's family", "Brothers make peace", "Joseph's coat", "Joseph in prison", "Before Pharaoh",
            "Brothers in Egypt", "I am Joseph", "The blessings",
            "Seeds and treasure", "Lost and found", "Love and mercy", "Prayer", "Wise living", "God invites", "Be ready", "Older children",
            "A baby in the river", "Moses in Midian", "The burning bush", "Let my people go",
            "Signs in Egypt", "Hail and darkness", "The Passover", "Through the sea", "Bread and water", "Helping hands",
            "Mount Sinai", "God's covenant", "A house for God", "The golden calf", "God's glory"};
    private static final String[] ICONS = {"sun", "tree", "altar", "ark", "rainbow", "tower", "camel", "sheep", "star", "well", "tent", "baby", "mountain", "cup", "bread", "ladder", "heart", "dove", "manycoat", "door", "wheat", "sack", "crown", "lion",
            "chest", "sheep", "heart", "temple", "house", "table", "lamp", "scroll",
            "baby", "well", "bush", "sceptre",
            "snake", "cloud", "door", "sea", "bread", "rock", "mountain", "scroll", "tent", "cow", "lamp"};
    static final int OPEN = ICONS.length;

    private final Listener listener;
    private final float[] progress;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[] x, y;
    private final int first, stops;
    private float downX, downY, radius;

    JourneyView(Context c, float[] progress, int first, Listener listener) {
        super(c);
        this.progress = progress;
        this.first = first;
        this.listener = listener;
        stops = progress.length;
        x = new float[stops];
        y = new float[stops];
        setContentDescription("Story map with " + stops + " stops.");
    }

    static int colour(int stop) {
        if (stop >= Data.EXODUS_FIRST) return EXODUS_COLOURS[(stop - Data.EXODUS_FIRST) % EXODUS_COLOURS.length];
        if (stop >= Data.GENESIS_STOPS) return PARABLE_COLOURS[(stop - Data.GENESIS_STOPS) % PARABLE_COLOURS.length];
        return stop < 6 ? Ui.SKY : stop < 14 ? Ui.LEAF : stop < 18 ? Ui.CORAL : Ui.SUN;
    }

    private static final int[] PARABLE_COLOURS = {Ui.LEAF, Ui.SKY, Ui.BERRY, Ui.GRAPE, Ui.SUN, Ui.CORAL, Ui.SKY, Ui.LEAF};

    private static final int[] EXODUS_COLOURS = {Ui.SKY, Ui.SUN, Ui.CORAL, Ui.LEAF};

    private int columns(int width) { return width >= Ui.dp(getContext(), 600) ? 6 : 4; }

    private float rowHeight() { return Ui.dp(getContext(), 132); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, Math.round((stops + columns(w) - 1) / columns(w) * rowHeight()) + Ui.dp(getContext(), 24));
    }

    @Override protected void onDraw(Canvas canvas) {
        int cols = columns(getWidth());
        float cw = getWidth() / (float) cols, unit = Ui.dp(getContext(), 1);
        radius = Math.min(Ui.dp(getContext(), 34), cw * .38f);
        for (int i = 0; i < stops; i++) {
            int row = i / cols, c = row % 2 == 0 ? i % cols : cols - 1 - i % cols;
            x[i] = cw * c + cw / 2;
            y[i] = Ui.dp(getContext(), 24) + radius + row * rowHeight();
        }
        paint.setShader(new LinearGradient(0, 0, 0, getHeight(), new int[]{0xFFCDEBFF, 0xFFD9F2C4, 0xFFFFE7B0}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), 28 * unit, 28 * unit, paint);
        paint.setShader(null);

        path.reset();
        path.moveTo(x[0], y[0]);
        for (int i = 1; i < stops; i++) {
            if (i / cols == (i - 1) / cols) path.lineTo(x[i], y[i]);
            else {
                float out = (x[i] < getWidth() / 2f ? -1 : 1) * cw * .42f;
                path.cubicTo(x[i - 1] + out, y[i - 1], x[i] + out, y[i], x[i], y[i]);
            }
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(20 * unit);
        paint.setColor(0xFFF3D9A4);
        canvas.drawPath(path, paint);
        paint.setStrokeWidth(4 * unit);
        paint.setColor(0xFFFFFFFF);
        paint.setPathEffect(new DashPathEffect(new float[]{2 * unit, 12 * unit}, 0));
        canvas.drawPath(path, paint);
        paint.setPathEffect(null);
        paint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < stops; i++) {
            boolean open = first + i < OPEN;
            int colour = open ? colour(first + i) : 0xFFE7E2D5;
            paint.setColor(0x33000000);
            canvas.drawCircle(x[i], y[i] + 7 * unit, radius, paint);
            paint.setColor(Ui.mix(colour, 0xFF000000, .24f));
            canvas.drawCircle(x[i], y[i] + 5 * unit, radius, paint);
            paint.setColor(Ui.WHITE);
            canvas.drawCircle(x[i], y[i], radius, paint);
            paint.setColor(colour);
            canvas.drawCircle(x[i], y[i], radius - 5 * unit, paint);
            if (open) {
                float side = radius * 1.35f;
                paint.setColor(Ui.WHITE);
                canvas.drawCircle(x[i], y[i], radius - 9 * unit, paint);
                Art.icon(new CanvasPen(canvas, x[i] - side / 2, y[i] - side / 2, side / 100), ICONS[first + i], false);
                if (progress[i] >= 1) {
                    paint.setColor(Ui.NAVY);
                    canvas.drawCircle(x[i] + radius * .75f, y[i] - radius * .75f, 12 * unit, paint);
                    Art.icon(new CanvasPen(canvas, x[i] + radius * .75f - 10 * unit, y[i] - radius * .75f - 10 * unit, 20 * unit / 100), "star", false);
                }
            } else {
                label(canvas, String.valueOf(first + i + 1), x[i], y[i] + 7 * unit, 20 * unit, Ui.SOFT);
            }
            name(canvas, NAMES[first + i], x[i], y[i] + radius + 20 * unit, cw, open);
        }
    }

    private void label(Canvas canvas, String s, float cx, float baseline, float size, int colour) {
        paint.setTypeface(Ui.title);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(colour);
        canvas.drawText(s, cx, baseline, paint);
    }

    private void name(Canvas canvas, String name, float cx, float top, float cw, boolean open) {
        float unit = Ui.dp(getContext(), 1), size = 13 * getResources().getDisplayMetrics().density;
        paint.setTypeface(Ui.title);
        paint.setTextSize(size);
        String first = name, second = null;
        if (paint.measureText(name) > cw - 10 * unit) {
            int cut = name.lastIndexOf(' ', name.length() / 2 + 3);
            if (cut < 0) cut = name.indexOf(' ');
            if (cut > 0) { first = name.substring(0, cut); second = name.substring(cut + 1); }
        }
        float w = Math.max(paint.measureText(first), second == null ? 0 : paint.measureText(second)) / 2 + 7 * unit;
        paint.setColor(open ? Ui.WHITE : 0xCCFFFFFF);
        canvas.drawRoundRect(new RectF(cx - w, top - size, cx + w, top + (second == null ? 6 : 6 + 15) * unit), 9 * unit, 9 * unit, paint);
        label(canvas, first, cx, top, size, open ? Ui.NAVY : Ui.SOFT);
        if (second != null) label(canvas, second, cx, top + 15 * unit, size, open ? Ui.NAVY : Ui.SOFT);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
            if (Math.abs(e.getX() - downX) <= slop && Math.abs(e.getY() - downY) <= slop) {
                for (int i = 0; i < stops; i++) {
                    float dx = e.getX() - x[i], dy = e.getY() - y[i] - radius * .4f;
                    if (dx * dx + dy * dy <= radius * radius * 2.6f) {
                        performClick();
                        listener.onStop(first + i);
                        break;
                    }
                }
            }
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }
}
