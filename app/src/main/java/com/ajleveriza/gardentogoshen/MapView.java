package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The one Bible-lands map, shown through a window that suits each story. Outlines: Natural Earth (public domain). */
final class MapView extends View {
    private static final class Outline {
        float[][] land, lakes, rivers;
        /** West, south, east, north of the drawn land. */
        float[] box = new float[4];
    }

    private static Outline outline;

    private final Data.Card card;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float west, north, scaleX, scaleY;

    MapView(Context c, Data.Card card, String description) {
        super(c);
        this.card = card;
        if (outline == null) outline = load(c);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        setContentDescription(description);
    }

    private static float[][] lines(JSONArray all, boolean named) throws JSONException {
        float[][] out = new float[all.length()][];
        for (int i = 0; i < out.length; i++) {
            JSONArray a = named ? all.getJSONObject(i).getJSONArray("p") : all.getJSONArray(i);
            out[i] = new float[a.length()];
            for (int k = 0; k < a.length(); k++) out[i][k] = (float) a.getDouble(k);
        }
        return out;
    }

    private static Outline load(Context c) {
        try {
            InputStream in = c.getAssets().open("map.json");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) bytes.write(buf, 0, n);
            } finally {
                in.close();
            }
            JSONObject o = new JSONObject(new String(bytes.toByteArray(), "UTF-8"));
            Outline m = new Outline();
            for (int i = 0; i < 4; i++) m.box[i] = (float) o.getJSONArray("box").getDouble(i);
            m.land = lines(o.getJSONArray("land"), false);
            m.lakes = lines(o.getJSONArray("water"), true);
            m.rivers = lines(o.getJSONArray("rivers"), true);
            return m;
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("map.json could not be read", e);
        }
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec)
                : Math.min(Math.round(w * .66f), Ui.dp(getContext(), 360));
        setMeasuredDimension(w, h);
    }

    /** Fits the story's window into the view without stretching the land, showing a little more if the shapes differ. */
    private void fit() {
        float midLat = (card.box[1] + card.box[3]) / 2, midLon = (card.box[0] + card.box[2]) / 2;
        float narrow = (float) Math.cos(Math.toRadians(midLat));
        scaleY = Math.min(getWidth() / ((card.box[2] - card.box[0]) * narrow), getHeight() / (card.box[3] - card.box[1]));
        // Never look past the edge of the drawn land, or land would be shown as sea.
        float[] all = outline.box;
        scaleY = Math.max(scaleY, Math.max(getWidth() / ((all[2] - all[0]) * narrow), getHeight() / (all[3] - all[1])));
        scaleX = scaleY * narrow;
        float wide = getWidth() / scaleX, tall = getHeight() / scaleY;
        west = Math.max(all[0], Math.min(all[2] - wide, midLon - wide / 2));
        north = Math.min(all[3], Math.max(all[1] + tall, midLat + tall / 2));
    }

    private float x(float lon) { return (lon - west) * scaleX; }

    private float y(float lat) { return (north - lat) * scaleY; }

    private void trace(float[] p, boolean close) {
        path.moveTo(x(p[0]), y(p[1]));
        for (int i = 2; i + 1 < p.length; i += 2) path.lineTo(x(p[i]), y(p[i + 1]));
        if (close) path.close();
    }

    @Override protected void onDraw(Canvas canvas) {
        float unit = Ui.dp(getContext(), 1), round = 16 * unit;
        fit();
        RectF all = new RectF(0, 0, getWidth(), getHeight());
        Path frame = new Path();
        frame.addRoundRect(all, round, round, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(frame);
        canvas.drawColor(0xFF9FD3F2);

        path.reset();
        path.setFillType(Path.FillType.EVEN_ODD);
        for (float[] p : outline.land) trace(p, true);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFF3E2B3);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * unit);
        paint.setColor(0xFFC9A766);
        canvas.drawPath(path, paint);

        path.reset();
        for (float[] p : outline.rivers) trace(p, false);
        paint.setStrokeWidth(2.5f * unit);
        paint.setColor(0xFF3E94CE);
        canvas.drawPath(path, paint);

        path.reset();
        for (float[] p : outline.lakes) trace(p, true);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF6FBBE6);
        canvas.drawPath(path, paint);

        // Pins first: every name is then placed where it covers neither a pin nor another name.
        paint.setTextSize(14 * unit);
        paint.setTextAlign(Paint.Align.CENTER);
        List<RectF> taken = new ArrayList<>();
        for (int i = 0; i < card.names.length; i++) {
            if (!card.pin[i]) continue;
            float px = x(card.lon[i]), py = y(card.lat[i]);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(px, py, 7 * unit, paint);
            paint.setColor(0xFFD9363E);
            canvas.drawCircle(px, py, 5 * unit, paint);
            taken.add(new RectF(px - 7 * unit, py - 7 * unit, px + 7 * unit, py + 7 * unit));
        }
        // North to south, so the names of towns close together read in the same order as their pins.
        List<Integer> towns = new ArrayList<>();
        for (int i = 0; i < card.names.length; i++) if (card.pin[i]) towns.add(i);
        Collections.sort(towns, (a, b) -> Float.compare(card.lat[b], card.lat[a]));
        // Two places on the very same spot (Jerusalem and the Mount of Olives, seen from far off) share one name.
        boolean[] named = new boolean[card.names.length];
        for (int i : towns) {
            if (named[i]) continue;
            float px = x(card.lon[i]), py = y(card.lat[i]);
            StringBuilder name = new StringBuilder(card.names[i]);
            for (int k : towns)
                if (k != i && !named[k] && Math.hypot(x(card.lon[k]) - px, y(card.lat[k]) - py) < 4 * unit) {
                    name.append(" and ").append(card.names[k]);
                    named[k] = true;
                }
            label(canvas, taken, name.toString(), px, py, true, unit);
        }
        for (int i = 0; i < card.names.length; i++)
            if (!card.pin[i]) label(canvas, taken, card.names[i], x(card.lon[i]), y(card.lat[i]), false, unit);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(9 * unit);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF4A5578);
        canvas.drawText("Present-day coasts and rivers", getWidth() - 8 * unit, getHeight() - 6 * unit, paint);
        canvas.restore();
    }

    /**
     * Writes a name with a pale edge so it reads on land or water. A town's name goes above, below or beside its pin;
     * the name of a land or lake sits on its spot, or as near to it as there is room.
     */
    private void label(Canvas canvas, List<RectF> taken, String name, float px, float py, boolean pin, float unit) {
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, pin ? Typeface.BOLD : Typeface.BOLD_ITALIC));
        float half = paint.measureText(name) / 2 + 3 * unit;
        float[][] tries = pin
                ? new float[][]{{0, -11}, {0, 21}, {1, 5}, {-1, 5}, {0, -28}, {0, 38}, {1, -11}, {-1, -11}, {1, 21}, {-1, 21},
                        {1, -28}, {-1, -28}, {1, 38}, {-1, 38}, {0, -46}, {0, 56}}
                : new float[][]{{0, 5}, {0, -16}, {0, 26}, {1, 5}, {-1, 5}, {0, -34}, {0, 44}, {1, -20}, {-1, -20}, {1, 30}, {-1, 30}};
        RectF best = null;
        float least = Float.MAX_VALUE;
        for (float[] t : tries) {
            float cx = px + t[0] * (half + 8 * unit), base = py + t[1] * unit;
            cx = Math.max(half + unit, Math.min(getWidth() - half - unit, cx));
            base = Math.max(16 * unit, Math.min(getHeight() - 16 * unit, base));
            RectF r = new RectF(cx - half, base - 13 * unit, cx + half, base + 4 * unit);
            float covered = 0;
            for (RectF o : taken)
                covered += Math.max(0, Math.min(r.right, o.right) - Math.max(r.left, o.left))
                        * Math.max(0, Math.min(r.bottom, o.bottom) - Math.max(r.top, o.top));
            if (covered < least) {      // the first clear spot, or failing that the least crowded one
                least = covered;
                best = r;
            }
            if (covered == 0) break;
        }
        taken.add(best);
        float x = (best.left + best.right) / 2, y = best.bottom - 4 * unit;
        float nearX = Math.max(best.left, Math.min(best.right, px)), nearY = Math.max(best.top, Math.min(best.bottom, py));
        if (pin && Math.hypot(nearX - px, nearY - py) > 11 * unit) {      // pushed away: a thin line says which pin it names
            path.reset();
            path.moveTo(px, py);
            path.lineTo(nearX, nearY);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(unit);
            paint.setColor(0xFF1F2A55);
            canvas.drawPath(path, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3 * unit);
        paint.setColor(0xDDFFF8E4);
        canvas.drawText(name, x, y, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pin ? 0xFF1F2A55 : 0xFF6B5324);
        canvas.drawText(name, x, y, paint);
    }
}
