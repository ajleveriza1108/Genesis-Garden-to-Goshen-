package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.text.style.StyleSpan;
import android.view.View;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes a printable lesson kit as a PDF with Android's own PdfDocument: no library, no network.
 * A teacher whose children have no phones can print it and teach the whole lesson from paper.
 *
 * Layout rule (1.9.4): a question, a puzzle, a verse or an answer is never cut in two. Every such
 * piece is a Block. A Block is measured first by drawing it on a scratch canvas; if it does not fit
 * in the room left on the page it is made a little smaller (when it can be) or moved, whole, to the
 * next page.
 */
final class PdfExport {
    /** The parts a teacher can choose. */
    static final int GUIDE = 1, STORY = 2, PASSAGE = 4, ACTIVITIES = 8, COLORING = 16, GAME = 32, KEY = 64, HOME = 128;
    static final int ALL = GUIDE | STORY | PASSAGE | ACTIVITIES | COLORING | GAME | KEY | HOME;

    /** US Letter in points (1/72 inch); it also prints on A4 with "fit to page". */
    private static final int W = 612, H = 792, M = 44, TOP = 40, BOTTOM = 40;
    private static final float BODY = W - 2 * M;
    private static final int RED = 0xFFC3121D;
    /** Picture width in pixels. 720 pixels keeps a lesson small and still prints well at 5 inches. */
    private static final int PIC = 720;
    /** Small copies for the story-order thumbnails (a few inches wide at most). */
    private static final int THUMB = 240;
    private static final int MAZE = 8;
    private static final int[] TINT = {Ui.SKY, Ui.LEAF, Ui.SUN, Ui.CORAL, Ui.GRAPE, Ui.BERRY};
    /** Text sizes tried, largest first, when a part would run a few lines over a page. */
    private static final float[] SCALES = {1f, .95f, .91f, .87f};

    private interface Part { void run() throws Exception; }

    /** What the page planner needs from the page it is filling. */
    interface Host {
        float room();
        boolean fresh();
        /** Largest scale (1 = full size) at which block i fits in room; -1 if none, -2 if it cannot be drawn. */
        float fit(int block, float room);
        void place(int block, float scale);
        void next();
        void broken(int block);
    }

    /** One piece of a page that must stay whole. */
    private abstract class Block {
        /** Smallest scale allowed; 1 means the block never shrinks. */
        final float min;
        private final Map<Integer, Float> memo = new HashMap<>();

        Block(float min) { this.min = min; }

        abstract void draw(float k);

        float height(float k) {
            Integer key = Math.round(k * 100);
            Float hit = memo.get(key);
            if (hit == null) {
                hit = measure(this, k);
                memo.put(key, hit);
            }
            return hit;
        }
    }

    /** Makes a run-in heading use the title font inside body text. */
    private static final class FontSpan extends MetricAffectingSpan {
        private final Typeface face;

        FontSpan(Typeface face) { this.face = face; }

        @Override public void updateDrawState(TextPaint p) { p.setTypeface(face); }

        @Override public void updateMeasureState(TextPaint p) { p.setTypeface(face); }
    }

    private final Context c;
    private final Data data;
    private final int shelf;
    private final PdfDocument pdf = new PdfDocument();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint image = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Map<String, Bitmap> pics = new HashMap<>();
    private final int accent;
    private final String footer;
    private PdfDocument.Page page;
    private Canvas cv;
    private float y, floor = TOP, textScale = 1f;
    private int number, problems, dryPages;
    /** atomic: inside a Block, never start a new page. dry: only measuring, nothing is kept. */
    private boolean atomic, dry;
    private Picture rec;
    private List<String[]> qa = new ArrayList<>();

    private PdfExport(Context c, Data data, int shelf, Data.Lesson l, Data.Story[] st) {
        this.c = c;
        this.data = data;
        this.shelf = shelf;
        this.accent = st.length > 0 ? JourneyView.colour(st[0].stop()) : Ui.LEAF;
        this.footer = "Treasure Road Bible  -  " + l.title;
    }

    /**
     * Writes the PDF to out and returns how many parts could not be made (0 when all went well).
     * next is the title of next week's lesson, or null.
     */
    static int make(Context c, Data data, Data.Lesson l, int shelf, String when, String next, Data.Story[] st, int parts, File out) throws IOException {
        PdfExport p = new PdfExport(c, data, shelf, l, st);
        try {
            p.build(l, when, next, st, parts);
            if (p.page != null) p.pdf.finishPage(p.page);
            try (FileOutputStream o = new FileOutputStream(out)) {
                p.pdf.writeTo(o);
            }
            return p.problems;
        } finally {
            p.pdf.close();
            p.pics.clear();
        }
    }

    // ---------- the whole kit, in teaching order ----------
    private void build(final Data.Lesson l, final String when, final String next, final Data.Story[] st, int parts) {
        qa = questions(l, st);
        if ((parts & GUIDE) != 0) {
            safe(() -> cover(l, when, st));
            safe(() -> guide(l, st));
        }
        if ((parts & STORY) != 0) safe(() -> storyPages(st, (parts & PASSAGE) != 0));
        if ((parts & PASSAGE) != 0) safe(() -> passages(st, (parts & STORY) == 0));
        if ((parts & ACTIVITIES) != 0) for (final Data.Story s : st) safe(() -> activities(s));
        if ((parts & COLORING) != 0) for (final Data.Story s : st) safe(() -> coloring(s));
        if ((parts & GAME) != 0) safe(() -> game(l, st));
        if ((parts & KEY) != 0) {
            final boolean acts = (parts & ACTIVITIES) != 0, game = (parts & GAME) != 0;
            if (acts || game) safe(() -> key(st, acts, game));
        }
        if ((parts & HOME) != 0) safe(() -> home(l, next));
        if (page == null) newPage();
    }

    private void safe(Part p) {
        try {
            p.run();
        } catch (Exception | LinkageError e) {
            problems++;
        }
    }

    // ---------- page and text basics ----------
    private void newPage() {
        if (dry) {
            if (rec != null) rec.endRecording();
            rec = new Picture();
            cv = rec.beginRecording(W, H);
            y = TOP;
            floor = TOP;
            dryPages++;
            return;
        }
        if (page != null) pdf.finishPage(page);
        page = pdf.startPage(new PdfDocument.PageInfo.Builder(W, H, ++number).create());
        cv = page.getCanvas();
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(accent);
        cv.drawRect(0, 0, W, 12, fill);
        TextPaint small = tp(Ui.body, 9, Ui.SOFT);
        cv.drawText(footer + "  -  page " + number, M, H - 22, small);
        y = TOP;
        floor = TOP;
    }

    private float room() { return atomic ? 1e6f : H - BOTTOM - y; }

    private void need(float h) {
        if (h > room() && y > floor + 1) newPage();
    }

    private float z(float size) { return size * textScale; }

    private static TextPaint tp(Typeface f, float size, int color) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(f);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    private static StaticLayout layout(CharSequence s, TextPaint p, float w, Layout.Alignment a) {
        return StaticLayout.Builder.obtain(s, 0, s.length(), p, Math.max(1, Math.round(w)))
                .setAlignment(a).setLineSpacing(0f, 1.12f).setIncludePad(false).build();
    }

    /** A paragraph that may run over to the next page, one whole line at a time. */
    private void para(CharSequence s, TextPaint p, float x, float w, Layout.Alignment a, float after) {
        if (s == null || s.length() == 0) return;
        StaticLayout L = layout(s, p, w, a);
        int n = L.getLineCount(), line = 0;
        while (line < n) {
            float top = L.getLineTop(line);
            int last = line;
            while (last < n && L.getLineBottom(last) - top <= room()) last++;
            if (last == line) {
                if (y > floor + 1) { newPage(); continue; }
                last = line + 1;               // one line taller than a whole page: draw it anyway
            }
            float bottom = L.getLineBottom(last - 1);
            cv.save();
            cv.clipRect(x, y, x + w, y + (bottom - top));
            cv.translate(x, y - top);
            L.draw(cv);
            cv.restore();
            y += bottom - top;
            line = last;
            if (line < n) newPage();
        }
        y += after;
    }

    private void body(CharSequence s, float size, float after) {
        para(s, tp(Ui.body, z(size), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, after);
    }

    /** A title, kept with the text that follows it. */
    private void heading(String s, float size, Layout.Alignment a, float after) {
        need(size * 1.4f + 80);
        para(s, tp(Ui.title, size, Ui.NAVY), M, BODY, a, after);
    }

    private void sub(String s) {
        need(90);
        para(s, tp(Ui.title, z(15), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 4);
    }

    /** A small title at the top of a page that carries on from the one before. */
    private void pageHead(String text) {
        para(text, tp(Ui.body, 11, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_NORMAL, 8);
        floor = y;
    }

    private void rule() {
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.8f);
        fill.setColor(0xFFD7DAE6);
        cv.drawLine(M, y, W - M, y, fill);
        fill.setStyle(Paint.Style.FILL);
        y += 8;
    }

    private void box(float x, float top, float w, float h, float r, int color) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(color);
        cv.drawRoundRect(new RectF(x, top, x + w, top + h), r, r, fill);
    }

    private void frame(float x, float top, float w, float h, float r, int color, float width) {
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(width);
        fill.setColor(color);
        cv.drawRoundRect(new RectF(x, top, x + w, top + h), r, r, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    private void centred(String s, TextPaint p, float cx, float baseline) {
        p.setTextAlign(Paint.Align.CENTER);
        cv.drawText(s, cx, baseline, p);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private static float middle(Paint p) { return -(p.ascent() + p.descent()) / 2; }

    private static SpannableStringBuilder quote(String verse, boolean jesus, String after) {
        String all = "\u201C" + verse + "\u201D" + after;
        SpannableStringBuilder b = new SpannableStringBuilder(all);
        if (jesus) b.setSpan(new ForegroundColorSpan(RED), 1, 1 + verse.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    /** "Label:  text" with the label in the title font. */
    private static CharSequence runIn(String label, CharSequence text) {
        SpannableStringBuilder b = new SpannableStringBuilder(label);
        b.setSpan(new FontSpan(Ui.title), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.append("  ").append(text);
        return b;
    }

    /** Items poured into columns, top to bottom, left to right; the whole group stays on one page. */
    private void columns(List<CharSequence> items, int cols, TextPaint p, float x, float w, float colGap, float itemGap) {
        if (items.isEmpty()) return;
        cols = Math.max(1, Math.min(cols, items.size()));
        float cw = (w - (cols - 1) * colGap) / cols;
        int per = (items.size() + cols - 1) / cols;
        List<StaticLayout> ls = new ArrayList<>();
        for (CharSequence s : items) ls.add(layout(s, p, cw, Layout.Alignment.ALIGN_NORMAL));
        float h = 0;
        for (int col = 0; col < cols; col++) {
            float ch = 0;
            for (int i = col * per; i < Math.min(items.size(), (col + 1) * per); i++) ch += ls.get(i).getHeight() + itemGap;
            h = Math.max(h, ch);
        }
        need(h);
        for (int col = 0; col < cols; col++) {
            float yy = y;
            for (int i = col * per; i < Math.min(items.size(), (col + 1) * per); i++) {
                cv.save();
                cv.translate(x + col * (cw + colGap), yy);
                ls.get(i).draw(cv);
                cv.restore();
                yy += ls.get(i).getHeight() + itemGap;
            }
        }
        y += h;
    }

    /** A round tick-box and the text of one answer choice. */
    private void option(String text, TextPaint p, float x, float w) {
        StaticLayout L = layout(text, p, w - 22, Layout.Alignment.ALIGN_NORMAL);
        float cy = y + L.getLineBaseline(0) - p.getTextSize() * .34f;
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(1.1f);
        fill.setColor(Ui.NAVY);
        cv.drawCircle(x + 7, cy, 6, fill);
        fill.setStyle(Paint.Style.FILL);
        cv.save();
        cv.translate(x + 22, y);
        L.draw(cv);
        cv.restore();
        y += L.getHeight() + z(2);
    }

    /** A pale disc behind an icon so light icons (rays, sun, cloud) can still be seen on paper. */
    private void badge(float cx, float cy, float r) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFFE3F1FB);
        cv.drawCircle(cx, cy, r, fill);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.9f);
        fill.setColor(0xFFB3C6DE);
        cv.drawCircle(cx, cy, r, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    // ---------- keeping pieces whole ----------
    /** Height of a block at scale k, drawn on a scratch canvas; -1 if it cannot be drawn. */
    private float measure(Block b, float k) {
        Canvas keepCv = cv;
        float keepY = y, keepFloor = floor;
        boolean keepAtomic = atomic, keepDry = dry;
        int keepProblems = problems;
        Picture p = new Picture();
        float h;
        try {
            cv = p.beginRecording(W, H);
            y = 0;
            atomic = true;
            dry = true;
            b.draw(k);
            h = y;
            p.endRecording();
        } catch (RuntimeException | LinkageError e) {
            h = -1;
        } finally {
            cv = keepCv;
            y = keepY;
            floor = keepFloor;
            atomic = keepAtomic;
            dry = keepDry;
            problems = keepProblems;
        }
        return h;
    }

    private float fit(Block b, float room) {
        float k = 1f;
        while (true) {
            float h = b.height(k);
            if (h < 0) return -2;
            if (h <= room + .5f) return k;
            if (k <= b.min + .001f) return -1;
            k = Math.max(b.min, k - .05f);
        }
    }

    private void put(Block b, float k) {
        atomic = true;
        try {
            b.draw(k);
        } catch (RuntimeException | LinkageError e) {
            problems++;
        } finally {
            atomic = false;
        }
    }

    /**
     * Puts the blocks on pages, each one whole. With strict false a later block that fits is used
     * to fill a gap; with strict true the order is kept. A block taller than a whole page is drawn
     * at its smallest size anyway.
     */
    static void plan(int n, boolean strict, Host h) {
        ArrayList<Integer> left = new ArrayList<>();
        for (int i = 0; i < n; i++) left.add(i);
        while (!left.isEmpty()) {
            int pick = -1, bad = -1;
            float pk = 0;
            int look = strict ? 1 : left.size();
            for (int i = 0; i < look && pick < 0 && bad < 0; i++) {
                float k = h.fit(left.get(i), h.room());
                if (k == -2) bad = i;
                else if (k > 0) {
                    pick = i;
                    pk = k;
                }
            }
            if (bad >= 0) {
                h.broken(left.remove(bad));
                continue;
            }
            if (pick >= 0) {
                h.place(left.remove(pick), pk);
                continue;
            }
            if (h.fresh()) {
                h.place(left.remove(0), -1f);
                continue;
            }
            h.next();
        }
    }

    private void flow(final List<Block> blocks, final String again, boolean strict) {
        plan(blocks.size(), strict, new Host() {
            @Override public float room() { return PdfExport.this.room(); }

            @Override public boolean fresh() { return y <= floor + 1; }

            @Override public float fit(int i, float room) { return PdfExport.this.fit(blocks.get(i), room); }

            @Override public void place(int i, float k) {
                Block b = blocks.get(i);
                put(b, k < 0 ? b.min : k);
            }

            @Override public void next() {
                newPage();
                if (again != null) pageHead(again);
            }

            @Override public void broken(int i) { problems++; }
        });
    }

    // ---------- fitting a part into fewer pages ----------
    /** Runs a part on scratch pages at one text scale and returns how many pages it needs. */
    private int countPages(Part p, float scale) throws Exception {
        Canvas keepCv = cv;
        float keepY = y, keepFloor = floor;
        int keepProblems = problems;
        dry = true;
        dryPages = 0;
        rec = null;
        textScale = scale;
        try {
            p.run();
        } finally {
            if (rec != null) rec.endRecording();
            rec = null;
            dry = false;
            textScale = 1f;
            cv = keepCv;
            y = keepY;
            floor = keepFloor;
            problems = keepProblems;
        }
        return dryPages;
    }

    /** The largest text scale that needs the fewest pages (so a page is not left with one stray line). */
    private float bestScale(Part p) {
        float best = 1f;
        int fewest = Integer.MAX_VALUE;
        try {
            for (float s : SCALES) {
                int pages = countPages(p, s);
                if (pages < fewest) {
                    fewest = pages;
                    best = s;
                }
                if (pages <= 1) break;
            }
        } catch (Exception | LinkageError e) {
            return 1f;
        }
        return best;
    }

    /** Runs a part at the best text scale (see bestScale). */
    private void scaled(Part body) throws Exception {
        float k = bestScale(body);
        textScale = k;
        try {
            body.run();
        } finally {
            textScale = 1f;
        }
    }

    // ---------- pictures ----------
    /** A picture at the width needed, loaded once. The same Bitmap is stored once in the PDF. */
    private Bitmap pic(String name, int width) {
        if (name == null) return null;
        String key = name + "@" + width;
        if (pics.containsKey(key)) return pics.get(key);
        Bitmap b = null;
        for (String end : new String[]{".jpg", ".webp", ".png"}) {
            try (InputStream in = c.getAssets().open("art/" + name + end)) {
                ByteArrayOutputStream buf = new ByteArrayOutputStream(1 << 18);
                byte[] chunk = new byte[16384];
                for (int n; (n = in.read(chunk)) > 0; ) buf.write(chunk, 0, n);
                byte[] raw = buf.toByteArray();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                int sample = 1;                      // whole-number shrink first (smooth), then the last small step
                while (o.outWidth / (sample * 2) >= width) sample *= 2;
                o.inSampleSize = sample;
                int decoded = (o.outWidth + sample - 1) / sample;
                if (decoded > width) {              // the result is a fixed, opaque Bitmap of the width needed
                    o.inScaled = true;
                    o.inDensity = decoded;
                    o.inTargetDensity = width;
                }
                o.inJustDecodeBounds = false;
                b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                break;
            } catch (IOException missing) {
                // try the next file type
            } catch (OutOfMemoryError tooBig) {
                b = null;                           // the drawn scene is used instead
                break;
            }
        }
        pics.put(key, b);
        return b;
    }

    private float pictureHeight(String name, float w, int px) {
        Bitmap b = pic(name, px);
        return b != null ? w * b.getHeight() / b.getWidth() : w * Art.H / Art.W;
    }

    /** The painted picture, or the drawn scene if that picture has not been added. */
    private void picture(String name, String spec, float x, float w, int px) {
        Bitmap b = pic(name, px);
        float h = pictureHeight(name, w, px);
        RectF at = new RectF(x, y, x + w, y + h);
        Path clip = new Path();
        clip.addRoundRect(at, w * .035f, w * .035f, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        if (b != null) cv.drawBitmap(b, null, at, image);
        else Art.scene(new CanvasPen(cv, x, y, w / Art.W), spec, false);
        cv.restore();
        y += h;
    }

    // ---------- cover and introduction ----------
    private void cover(Data.Lesson l, String when, Data.Story[] st) {
        newPage();
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(accent);
        cv.drawRect(0, 0, W, 190, fill);
        StaticLayout t = layout(l.title, tp(Ui.title, 36, Ui.NAVY), BODY, Layout.Alignment.ALIGN_CENTER);
        cv.save();
        cv.translate(M, 36 + Math.max(0, (104 - t.getHeight()) / 2f));
        t.draw(cv);
        cv.restore();
        centred(when, tp(Ui.body, 14, Ui.NAVY), W / 2f, 168);
        y = 214;
        if (st.length > 0 && st[0].pages.length > 0) {
            Data.Page pg = st[0].pages[0];
            picture(pg.pic, pg.art, M + 10, BODY - 20, PIC);
            y += 18;
        }
        if (st.length > 0) {
            sub("The Bible stories");
            for (Data.Story s : st) body(s.title + "  (" + s.where + ")", 13, 2);
            y += 6;
        }
        SpannableStringBuilder v = quote(l.verse, l.verseRed, "   " + l.verseRef + " (KJV)");
        sub("Memory verse");
        body(v, 14, 8);
        para("Treasure Road Bible  -  King James Version", tp(Ui.body, 10, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_NORMAL, 0);
    }

    /** The teacher's guide, on as few pages as possible. */
    private void guide(final Data.Lesson l, final Data.Story[] st) throws Exception {
        scaled(() -> guideBody(l, st));
    }

    private void guideBody(Data.Lesson l, Data.Story[] st) {
        newPage();
        heading("Introduction", 26, Layout.Alignment.ALIGN_CENTER, 6);
        LinkedHashSet<String> points = new LinkedHashSet<>();
        for (Data.Story s : st) Collections.addAll(points, s.learned);
        if (points.isEmpty()) points.add(l.aim);
        sub("Key points");
        List<CharSequence> bullets = new ArrayList<>();
        int k = 0;
        for (String p : points) {
            if (k++ >= 6) break;
            bullets.add("\u2022  " + p);
        }
        columns(bullets, 2, tp(Ui.body, z(13), Ui.NAVY), M + 6, BODY - 6, 16, 3);
        y += 4;
        rule();
        Data.Card all = null;
        if (st.length > 0) {
            List<Data.Card> cards = new ArrayList<>();
            for (Data.Story s : st) cards.add(s.card);
            all = Data.Card.join(cards);
        }
        if (all != null) {
            String[][] lines = {{"People:", Data.Card.text(Arrays.asList(all.people), "; ")}, {"In the story:", all.told},
                    {"Place:", all.place}, {"What we will learn:", l.aim}};
            for (String[] line : lines) {
                if (line[1].isEmpty()) continue;
                need(40);
                para(runIn(line[0], line[1]), tp(Ui.body, z(13), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 4);
            }
            if (all.box != null) map(all);
        } else {
            para(runIn("What we will learn:", l.aim), tp(Ui.body, z(13), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 6);
        }
        rule();
        heading("Lesson Guide", 20, Layout.Alignment.ALIGN_NORMAL, 3);
        if (l.note != null) step("Teacher's note:", l.note);
        step("1. Opening game:", l.game);
        StringBuilder titles = new StringBuilder();
        for (Data.Story s : st) titles.append(titles.length() == 0 ? "" : "\n").append(s.title).append("  (").append(s.where).append(")");
        step("2. Tell the story:", st.length == 0 ? "Review week: let the children retell the stories they have learned."
                : "Read the story pages that follow, showing each picture, or tell it in your own words.\n" + titles);
        step("3. Memory verse (KJV):", quote(l.verse, l.verseRed, "\n" + l.verseRef));
        step("4. Talk about it:", "Ages 6\u20139: " + l.little + "\nAges 10\u201315: " + l.older);
        if (l.jesusRef != null) step("Points to Jesus (KJV):", quote(l.jesusText, l.jesusRed, "\n" + l.jesusRef));
        step("5. Craft or activity:", l.craft);
        step("6. Pray:", l.prayer);
        if (hasRed(l, st)) para("The words of Jesus are printed in red.", tp(Ui.body, z(11), RED), M, BODY, Layout.Alignment.ALIGN_NORMAL, 0);
    }

    private static boolean hasRed(Data.Lesson l, Data.Story[] st) {
        if (l.verseRed || l.jesusRed) return true;
        for (Data.Story s : st) for (String[] v : s.passage) if (v.length > 2 && !v[2].isEmpty()) return true;
        return false;
    }

    /** One step of the lesson guide: a run-in title, then the text; never split from its first line. */
    private void step(String title, CharSequence text) {
        need(54);
        para(runIn(title, text), tp(Ui.body, z(12.5f), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 5);
    }

    /** The story map, drawn by the same view the app shows. */
    private void map(Data.Card card) {
        float mw = 400, mh = 250;
        try {
            MapView v = new MapView(c, card, "Map");
            v.measure(View.MeasureSpec.makeMeasureSpec((int) mw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((int) mh, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, (int) mw, (int) mh);
            need(mh + 14);
            cv.save();
            cv.translate(M + (BODY - mw) / 2, y);
            cv.clipRect(0, 0, mw, mh);
            v.draw(cv);
            cv.restore();
            frame(M + (BODY - mw) / 2, y, mw, mh, 8, 0xFFC9C2B0, 1);
            y += mh + 10;
        } catch (RuntimeException e) {
            problems++;
        }
    }

    // ---------- the story ----------
    private void storyPages(Data.Story[] st, boolean passageDone) {
        boolean first = true;
        for (Data.Story s : st) {
            if (first) newPage();
            else {                                       // a new story starts on the same page when its first picture fits
                Data.Page one = s.pages[0];
                StaticLayout L1 = layout(one.text, tp(Ui.body, 15, Ui.NAVY), BODY - 20, Layout.Alignment.ALIGN_NORMAL);
                need(70 + pictureHeight(one.pic, 380, PIC) + 10 + L1.getHeight() + 16);
                if (y > floor + 1) {
                    y += 6;
                    rule();
                    y += 10;
                }
            }
            first = false;
            heading(s.title, 24, Layout.Alignment.ALIGN_CENTER, 0);
            para(s.ref + "   -   " + s.where, tp(Ui.body, 11, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 10);
            for (Data.Page pg : s.pages) {
                TextPaint p = tp(Ui.body, 15, Ui.NAVY);
                StaticLayout L = layout(pg.text, p, BODY - 20, Layout.Alignment.ALIGN_NORMAL);
                float pw = 380;
                need(pictureHeight(pg.pic, pw, PIC) + 10 + L.getHeight() + 16);
                picture(pg.pic, pg.art, M + (BODY - pw) / 2, pw, PIC);
                y += 10;
                para(pg.text, p, M + 10, BODY - 20, Layout.Alignment.ALIGN_NORMAL, 16);
            }
            if (passageDone) hardWords(s);
        }
    }

    private void passages(Data.Story[] st, final boolean withWords) {
        safe(() -> scaled(() -> {
            boolean first = true;
            for (final Data.Story s : st) {
                final boolean one = first;
                safe(() -> passageBody(s, withWords, one));
                first = false;
            }
        }));
    }

    /** Each passage starts on a new page only when the page before has too little room left. */
    private void passageBody(Data.Story s, boolean withWords, boolean first) {
        if (first) newPage();
        else {
            need(z(120));
            if (y > floor + 1) {
                y += 8;
                rule();
                y += 10;
            }
        }
        heading("Bible passage (KJV)", 22, Layout.Alignment.ALIGN_CENTER, 0);
        para(s.where, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 6);
        boolean red = false;
        for (String[] v : s.passage) if (v.length > 2 && !v[2].isEmpty()) red = true;
        if (red) para("The words of Jesus are in red.", tp(Ui.body, 11, RED), M, BODY, Layout.Alignment.ALIGN_NORMAL, 6);
        TextPaint verse = tp(Ui.body, z(14), Ui.NAVY);
        for (String[] v : s.passage) {
            SpannableStringBuilder b = new SpannableStringBuilder(v[0] + "  " + v[1]);
            b.setSpan(new ForegroundColorSpan(Ui.GOLD), 0, v[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new StyleSpan(Typeface.BOLD), 0, v[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (v.length > 2 && !v[2].isEmpty()) {
                int shift = v[0].length() + 2;
                for (String range : v[2].split(",")) {
                    int dash = range.indexOf('-');
                    if (dash < 0) continue;
                    int from = Math.min(b.length(), shift + Integer.parseInt(range.substring(0, dash)));
                    int to = Math.min(b.length(), shift + Integer.parseInt(range.substring(dash + 1)));
                    if (to > from) b.setSpan(new ForegroundColorSpan(RED), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            need(layout(b, verse, BODY, Layout.Alignment.ALIGN_NORMAL).getHeight() + 6);   // a verse is never cut in two
            para(b, verse, M, BODY, Layout.Alignment.ALIGN_NORMAL, 6);
        }
        if (withWords) hardWords(s);
    }

    /** What a tap on an underlined word shows in the app, printed for children without a phone. */
    private void hardWords(Data.Story s) {
        StringBuilder text = new StringBuilder();
        for (Data.Page pg : s.pages) text.append(pg.text).append(' ');
        for (String[] v : s.passage) text.append(v[1]).append(' ');
        Map<String, String[]> glossary = data.words(shelf);
        Map<String, String[]> found = new LinkedHashMap<>();
        Matcher m = Pattern.compile("[A-Za-z]+(?:['\u2019][a-z]+)?").matcher(text);
        while (m.find()) {
            String key = m.group().toLowerCase(Locale.US);
            String[] meaning = glossary.get(key);
            if (meaning != null && !found.containsKey(key)) found.put(key, meaning);
        }
        if (found.isEmpty()) return;
        need(120);
        sub("Words to know");
        for (Map.Entry<String, String[]> e : found.entrySet()) {
            SpannableStringBuilder b = new SpannableStringBuilder(e.getKey() + "  (say: " + e.getValue()[0] + ")  -  " + e.getValue()[1] + ".");
            b.setSpan(new StyleSpan(Typeface.BOLD), 0, e.getKey().length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            para(b, tp(Ui.body, z(12.5f), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 3);
        }
    }

    // ---------- puzzles ----------
    private static long seed(Data.Story s) { return s.no.hashCode() * 31L + 7; }

    /** A fixed shuffle of 0..n-1 that is never the plain order. */
    private static int[] order(int n, long seed, int[] not) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        Random r = new Random(seed);
        for (int i = n - 1; i > 0; i--) {
            int j = r.nextInt(i + 1), t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        if (n > 1 && (Arrays.equals(a, not) || isPlain(a))) {
            int first = a[0];
            System.arraycopy(a, 1, a, 0, n - 1);
            a[n - 1] = first;
        }
        return a;
    }

    private static boolean isPlain(int[] a) {
        for (int i = 0; i < a.length; i++) if (a[i] != i) return false;
        return true;
    }

    /** The activity pages of one story. Every puzzle, question and answer stays whole on its page. */
    private void activities(final Data.Story s) throws Exception {
        scaled(() -> activitiesBody(s));
    }

    private void activitiesBody(final Data.Story s) {
        newPage();
        heading("Activities", 26, Layout.Alignment.ALIGN_CENTER, 0);
        para(s.title, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 8);
        List<Block> blocks = new ArrayList<>();
        blocks.add(wordSearchBlock(s));
        blocks.add(mazeMatchBlock(s));
        blocks.add(verseBlankBlock(s));
        blocks.add(quizBlock(s));
        blocks.add(scrambleBlock(s));
        if (s.pages.length > 1) blocks.add(storyOrderBlock(s));
        flow(blocks, "Activities  -  " + s.title + "  (continued)", false);
    }

    private Block wordSearchBlock(final Data.Story s) {
        return new Block(.7f) {
            @Override void draw(float k) {
                Games.Grid g = Games.wordSearch(s.words, seed(s));
                float cell = Math.min(27f, 318f / g.n) * k * textScale, gw = cell * g.n;
                sub("Word search");
                float top = y;
                box(M, top, gw, gw, 4, Ui.WHITE);
                fill.setStyle(Paint.Style.STROKE);
                fill.setStrokeWidth(.5f);
                fill.setColor(0xFFD7DAE6);
                for (int i = 1; i < g.n; i++) {
                    cv.drawLine(M + i * cell, top, M + i * cell, top + gw, fill);
                    cv.drawLine(M, top + i * cell, M + gw, top + i * cell, fill);
                }
                frame(M, top, gw, gw, 4, Ui.NAVY, 1.2f);
                TextPaint letters = tp(Ui.title, cell * .62f, Ui.NAVY);
                float base = middle(letters);
                for (int r = 0; r < g.n; r++)
                    for (int col = 0; col < g.n; col++)
                        centred(String.valueOf(g.cells[r * g.n + col]), letters, M + (col + .5f) * cell, top + (r + .5f) * cell + base);
                float lx = M + gw + 22;
                TextPaint head = tp(Ui.title, z(13), Ui.NAVY), list = tp(Ui.body, z(13), Ui.NAVY);
                cv.drawText("Find these words:", lx, top + 12, head);
                float pitch = 19 * Math.max(k, .85f) * textScale, ly = top + 34;
                for (String w : s.words) {
                    frame(lx, ly - 9, 9, 9, 1.5f, Ui.NAVY, 1);
                    cv.drawText(w, lx + 16, ly, list);
                    ly += pitch;
                }
                y = top + Math.max(gw, ly - top) + 14;
            }
        };
    }

    private Block verseBlankBlock(final Data.Story s) {
        return new Block(1f) {
            @Override void draw(float k) {
                sub("Fill in the verse");
                String shown = s.kjv;
                Matcher m = Pattern.compile("(?i)\\b" + Pattern.quote(s.blank) + "\\b").matcher(shown);
                shown = m.replaceAll("__________");       // every place, so the answer never shows
                para(quote(shown, s.red, "\n" + s.vref + " (KJV)"), tp(Ui.body, z(14), Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, z(4));
                List<String> choices = new ArrayList<>(Arrays.asList(s.choices));
                Collections.shuffle(choices, new Random(seed(s)));
                body("Choose the missing word:   " + TextUtils.join("   /   ", choices), 12.5f, z(12));
            }
        };
    }

    /** The maze beside the matching game. Long words wrap; nothing is cut off. */
    private Block mazeMatchBlock(final Data.Story s) {
        return new Block(.7f) {
            @Override void draw(float k) {
                float cell = 31 * k * textScale, side = cell * MAZE, x2 = M + side + 28, top = y;
                TextPaint head = tp(Ui.title, z(15), Ui.NAVY), small = tp(Ui.body, z(11.5f), Ui.SOFT);
                cv.drawText("Maze", M, top + 12, head);
                StaticLayout help = layout("Help the " + s.maze[0] + " get to the " + s.maze[1] + ".", small, side + 12, Layout.Alignment.ALIGN_NORMAL);
                cv.save();
                cv.translate(M, top + 17);
                help.draw(cv);
                cv.restore();
                float mt = top + 17 + Math.max(help.getHeight(), 14) + 6;
                drawMaze(M, mt, cell, Games.maze(MAZE, MAZE, seed(s) + 1), s.maze[0], s.maze[1], null);
                cv.drawText("Match it", x2, top + 12, head);
                StaticLayout how = layout("Draw a line from each word to its picture.", small, W - M - x2, Layout.Alignment.ALIGN_NORMAL);
                cv.save();
                cv.translate(x2, top + 17);
                how.draw(cv);
                cv.restore();
                int n = s.match.length;
                int[] left = order(n, seed(s) + 2, null), right = order(n, seed(s) + 3, left);
                TextPaint word = tp(Ui.body, z(13), Ui.NAVY);
                float lw = 118, icon = 40 * Math.max(k, .85f) * textScale, yy = top + 17 + how.getHeight() + 8;
                for (int i = 0; i < n; i++) {
                    StaticLayout L = layout(s.match[left[i]][0], word, lw, Layout.Alignment.ALIGN_NORMAL);
                    float rh = Math.max(46 * Math.max(k, .85f) * textScale, L.getHeight() + 10), cy = yy + rh / 2;
                    cv.save();
                    cv.translate(x2, cy - L.getHeight() / 2f);
                    L.draw(cv);
                    cv.restore();
                    float d1 = x2 + lw + 8, d2 = d1 + 50;
                    dot(d1, cy);
                    dot(d2, cy);
                    badge(d2 + 8 + icon / 2, cy, icon / 2 + 3);
                    IconAssets.draw(c, cv, s.match[right[i]][1], d2 + 8, cy - icon / 2, icon, false);
                    yy += rh;
                }
                y = top + Math.max(mt - top + side, yy - top) + 14;
            }
        };
    }

    private void dot(float x, float cy) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Ui.NAVY);
        cv.drawCircle(x, cy, 3, fill);
    }

    /** Draws the maze; with a path it also shows the way through. */
    private void drawMaze(float x, float top, float cell, int[] walls, String from, String to, int[] path) {
        float side = cell * MAZE;
        box(x, top, side, side, 6, 0xFFE9F7DF);
        if (path != null) {
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeCap(Paint.Cap.ROUND);
            fill.setStrokeWidth(cell * .3f);
            fill.setColor(0xFFFFB300);
            for (int i = 1; i < path.length; i++)
                cv.drawLine(x + (path[i - 1] % MAZE + .5f) * cell, top + (path[i - 1] / MAZE + .5f) * cell,
                        x + (path[i] % MAZE + .5f) * cell, top + (path[i] / MAZE + .5f) * cell, fill);
            fill.setStrokeCap(Paint.Cap.BUTT);
        }
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(Math.max(1.6f, cell * .09f));
        fill.setColor(Ui.NAVY);
        for (int i = 0; i < MAZE * MAZE; i++) {
            float px = x + (i % MAZE) * cell, py = top + (i / MAZE) * cell;
            if ((walls[i] & Games.N) != 0) cv.drawLine(px, py, px + cell, py, fill);
            if ((walls[i] & Games.WEST) != 0) cv.drawLine(px, py, px, py + cell, fill);
            if (i % MAZE == MAZE - 1 && (walls[i] & Games.E) != 0) cv.drawLine(px + cell, py, px + cell, py + cell, fill);
            if (i / MAZE == MAZE - 1 && (walls[i] & Games.S) != 0) cv.drawLine(px, py + cell, px + cell, py + cell, fill);
        }
        fill.setStyle(Paint.Style.FILL);
        float s = cell * .74f;
        float gx = x + (MAZE - 1) * cell + (cell - s) / 2, gy = top + (MAZE - 1) * cell + (cell - s) / 2;
        badge(gx + s / 2, gy + s / 2, s * .62f);
        Art.icon(new CanvasPen(cv, gx, gy, s / 100), to, false);
        float sx = x + (cell - s) / 2, sy = top + (cell - s) / 2;
        badge(sx + s / 2, sy + s / 2, s * .62f);
        Art.icon(new CanvasPen(cv, sx, sy, s / 100), from, false);
    }

    private static int[] solve(int[] walls) {
        int goal = MAZE * MAZE - 1;
        int[] prev = new int[MAZE * MAZE];
        Arrays.fill(prev, -2);
        prev[0] = -1;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(0);
        while (!queue.isEmpty() && prev[goal] == -2) {
            int cell = queue.poll(), x = cell % MAZE, yy = cell / MAZE;
            for (int[] d : Games.STEPS) {
                int nx = x + d[0], ny = yy + d[1];
                if (nx < 0 || ny < 0 || nx >= MAZE || ny >= MAZE) continue;
                int next = ny * MAZE + nx;
                if (prev[next] == -2 && Games.canMove(walls, MAZE, MAZE, cell, next)) {
                    prev[next] = cell;
                    queue.add(next);
                }
            }
        }
        ArrayList<Integer> back = new ArrayList<>();
        for (int at = goal; at >= 0; at = prev[at]) back.add(at);
        Collections.reverse(back);
        int[] out = new int[back.size()];
        for (int i = 0; i < out.length; i++) out[i] = back.get(i);
        return out;
    }

    /** The whole quiz in one piece: every question with all of its answer choices. */
    private Block quizBlock(final Data.Story s) {
        return new Block(1f) {
            @Override void draw(float k) {
                sub("Quiz");
                TextPaint q = tp(Ui.title, z(13), Ui.NAVY), a = tp(Ui.body, z(12.5f), Ui.NAVY);
                for (int i = 0; i < s.quiz.length; i++) {
                    Data.Question question = s.quiz[i];
                    int n = question.answers.length;
                    para((i + 1) + ".  " + question.q, q, M, BODY, Layout.Alignment.ALIGN_NORMAL, z(2));
                    for (int j = 0; j < n; j++) option(question.answers[(j + i + 1) % n], a, M + 14, BODY - 14);
                    y += z(4);
                }
            }
        };
    }

    private static String letter(int i) { return String.valueOf((char) ('A' + i)); }

    /** The verse cut into pieces, out of order, with one answer box for each piece. */
    private Block scrambleBlock(final Data.Story s) {
        return new Block(1f) {
            @Override void draw(float k) {
                String[] parts = Games.chunks(s.kjv, 8);
                int[] shuffled = order(parts.length, seed(s) + 4, null);
                sub("Verse scramble");
                body("Write the letters in the right order to make the verse " + s.vref + " (KJV).", 12.5f, 4);
                List<CharSequence> items = new ArrayList<>();
                for (int i = 0; i < shuffled.length; i++) items.add(letter(i) + ")  " + parts[shuffled[i]]);
                columns(items, parts.length > 3 ? 2 : 1, tp(Ui.body, z(13), s.red ? RED : Ui.NAVY), M + 10, BODY - 10, 20, z(3));
                y += z(6);
                TextPaint label = tp(Ui.body, z(12.5f), Ui.NAVY);
                String text = "The verse in order:";
                float lw = label.measureText(text) + 12, bw = 26, gap = 8;
                cv.drawText(text, M, y + 17, label);
                for (int i = 0; i < parts.length; i++) frame(M + lw + i * (bw + gap), y, bw, 24, 4, Ui.NAVY, 1.2f);
                y += 24 + z(10);
            }
        };
    }

    /** The story pictures out of order, to number from first to last. */
    private Block storyOrderBlock(final Data.Story s) {
        return new Block(.55f) {
            @Override void draw(float k) {
                int n = s.pages.length;
                int[] shuffled = order(n, seed(s) + 5, null);
                sub("Story order");
                body("Write 1, 2, 3 ... in each box to put the pictures in the order of the story.", 12.5f, 4);
                float gap = 14, pw = 160 * k * textScale;
                int cols = Math.max(1, Math.min(n, (int) ((BODY + gap) / (pw + gap))));
                float ph = pictureHeight(s.pages[0].pic, pw, THUMB), rowH = ph + 32;
                float x0 = M + (BODY - (cols * pw + (cols - 1) * gap)) / 2;
                TextPaint p = tp(Ui.title, 13, Ui.NAVY);
                for (int i = 0; i < n; i++) {
                    int col = i % cols;
                    float x = x0 + col * (pw + gap), rowTop = y;
                    Data.Page pg = s.pages[shuffled[i]];
                    picture(pg.pic, pg.art, x, pw, THUMB);
                    cv.drawText(letter(i) + ")", x, rowTop + ph + 20, p);
                    frame(x + 36, rowTop + ph + 6, 26, 20, 3, Ui.NAVY, 1.2f);
                    y = rowTop;
                    if (col == cols - 1 || i == n - 1) y = rowTop + rowH;
                }
                y += 4;
            }
        };
    }

    // ---------- coloring and tracing ----------
    /** The coloring picture and the tracing shape of a story, both drawn as in the app. */
    /** Objects from the story with a clean outline to color: label and picture name. */
    private List<String[]> colorItems(Data.Story s) {
        List<String[]> out = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String[] m : s.match) {
            if (out.size() == 6 || !seen.add(m[1])) continue;
            if (IconAssets.outline(c, m[1], true) != null) out.add(new String[]{m[0], m[1]});
        }
        if (out.size() < 6 && seen.add(s.trace) && IconAssets.outline(c, s.trace, true) != null)
            out.add(new String[]{Character.toUpperCase(s.trace.charAt(0)) + s.trace.substring(1), s.trace});
        return out;
    }

    /** Draws outlines given in a 100 x 100 box; dashed for tracing. */
    private void lines(float[][] shape, float x, float top, float side, float width, int color, boolean dashed) {
        float k = side / 100;
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeCap(Paint.Cap.ROUND);
        fill.setStrokeJoin(Paint.Join.ROUND);
        fill.setStrokeWidth(width);
        fill.setColor(color);
        fill.setPathEffect(dashed ? new DashPathEffect(new float[]{3.2f, 3.6f}, 0) : null);
        Path path = new Path();
        for (float[] line : shape) {
            if (line.length < 4) continue;
            path.reset();
            path.moveTo(x + line[0] * k, top + line[1] * k);
            for (int i = 2; i + 1 < line.length; i += 2) path.lineTo(x + line[i] * k, top + line[i + 1] * k);
            if (!dashed) {                               // white first, so the shape covers the edge under it: one line, not two
                path.close();
                fill.setStyle(Paint.Style.FILL);
                fill.setColor(Ui.WHITE);
                cv.drawPath(path, fill);
                fill.setStyle(Paint.Style.STROKE);
                fill.setColor(color);
            }
            cv.drawPath(path, fill);
        }
        fill.setPathEffect(null);
        fill.setStrokeCap(Paint.Cap.BUTT);
        fill.setStyle(Paint.Style.FILL);
    }

    private void coloring(Data.Story s) {
        newPage();
        heading("Color it and trace it", 24, Layout.Alignment.ALIGN_CENTER, 0);
        para(s.title, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 8);
        List<String[]> items = colorItems(s);
        if (items.size() >= 2) {
            para("Color the pictures from the story. Look at the story pictures for ideas.", tp(Ui.body, 12.5f, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_CENTER, 10);
            int n = items.size(), cols = n <= 4 ? 2 : 3, rows = (n + cols - 1) / cols;
            float gap = 14, cellW = (BODY - gap * (cols - 1)) / cols;
            float avail = H - BOTTOM - y - 236;          // the tracing part below needs about 236 points
            float band = 38, side = Math.min(cellW - 16, avail / rows - band - 12);
            side = Math.max(side, 90);
            TextPaint label = tp(Ui.title, cols == 3 ? 12 : 13, Ui.NAVY);
            for (int r = 0; r < rows; r++) {
                float top = y;
                int inRow = Math.min(cols, n - r * cols);
                float shift = (cols - inRow) * (cellW + gap) / 2;     // a short last row is centred
                for (int col = 0; col < inRow; col++) {
                    int i = r * cols + col;
                    float cx = M + shift + col * (cellW + gap);
                    frame(cx, top, cellW, side + band, 10, 0xFFC9CEE0, 1);
                    float[][] shape = IconAssets.outline(c, items.get(i)[1], true);
                    lines(shape, cx + (cellW - side) / 2, top + 6, side - 8, 2f, Ui.NAVY, false);
                    StaticLayout L = layout(items.get(i)[0], label, cellW - 12, Layout.Alignment.ALIGN_CENTER);
                    cv.save();
                    cv.translate(cx + 6, top + side + 4);
                    L.draw(cv);
                    cv.restore();
                }
                y = top + side + band + 12;
            }
        } else {
            int best = 0;                                // no clean pictures: the drawn scene, as before
            for (int i = 1; i < s.pages.length; i++)
                if (s.pages[i].art.split(";").length > s.pages[best].art.split(";").length) best = i;
            float w = 450, h = w * Art.H / Art.W, x = M + (BODY - w) / 2;
            RectF at = new RectF(x, y, x + w, y + h);
            box(x, y, w, h, 10, Ui.WHITE);
            cv.save();
            Path clip = new Path();
            clip.addRoundRect(at, 10, 10, Path.Direction.CW);
            cv.clipPath(clip);
            Art.scene(new CanvasPen(cv, x, y, w / Art.W), s.pages[best].art, true);
            cv.restore();
            frame(x, y, w, h, 10, Ui.NAVY, 1.4f);
            y += h + 16;
        }
        safe(() -> trace(s));
    }

    private void trace(Data.Story s) {
        float side = 200;
        need(side + 30);
        float top = y;
        box(M, top, side, side, 8, Ui.WHITE);
        frame(M, top, side, side, 8, Ui.NAVY, 1.2f);
        float[][] shape = IconAssets.outline(c, s.trace, false);
        if (shape != null) lines(shape, M + 14, top + 14, side - 28, 2.2f, 0xFF5A6390, true);
        else {
            float k = side / 100;
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeCap(Paint.Cap.ROUND);
            fill.setStrokeJoin(Paint.Join.ROUND);
            fill.setStrokeWidth(1.6f * k);
            fill.setColor(0xFF7A83AD);
            fill.setPathEffect(new DashPathEffect(new float[]{2 * k, 2.6f * k}, 0));
            Path path = new Path();
            for (float[] line : Games.traceShape(s.trace)) {
                path.reset();
                path.moveTo(M + line[0] * k, top + line[1] * k);
                for (int i = 2; i + 1 < line.length; i += 2) path.lineTo(M + line[i] * k, top + line[i + 1] * k);
                cv.drawPath(path, fill);
            }
            fill.setPathEffect(null);
            fill.setStrokeCap(Paint.Cap.BUTT);
            fill.setStyle(Paint.Style.FILL);
        }
        float tx = M + side + 26, tw = W - M - tx;
        TextPaint head = tp(Ui.title, 15, Ui.NAVY), small = tp(Ui.body, 12.5f, Ui.NAVY);
        cv.drawText("Trace it", tx, top + 14, head);
        cv.drawText("Trace the dotted " + s.trace + " with a pencil.", tx, top + 34, small);
        cv.drawText("Trace the word, then write it.", tx, top + 60, small);
        String word = s.trace.toUpperCase(Locale.ROOT);
        TextPaint big = tp(Ui.body, 40, 0xFFB9BFD6);           // light grey letters to write over
        while (big.measureText(word) > tw - 8 && big.getTextSize() > 22) big.setTextSize(big.getTextSize() - 2);
        float cap = big.getTextSize() * .72f;
        writingLines(tx, top + 112, tw, cap);
        cv.drawText(word, tx + 4, top + 112, big);
        writingLines(tx, top + 112 + cap + 26, tw, cap);
        cv.drawText("Name:", tx, top + side - 2, small);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(1);
        fill.setColor(Ui.NAVY);
        cv.drawLine(tx + small.measureText("Name: ") + 4, top + side - 2, W - M, top + side - 2, fill);
        fill.setStyle(Paint.Style.FILL);
        y = top + side + 14;
        float left = H - BOTTOM - y;
        if (left > 110) {                                // the rest of the page: room to draw
            cv.drawText("Draw your favorite part of the story.", M, y + 12, small);
            frame(M, y + 20, BODY, left - 24, 10, 0xFFC9CEE0, 1);
            y = H - BOTTOM;
        }
    }

    /** Handwriting lines: top, dashed middle and base line. */
    private void writingLines(float x, float base, float w, float cap) {
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(.8f);
        fill.setColor(0xFF9AA3C4);
        cv.drawLine(x, base - cap, x + w, base - cap, fill);
        cv.drawLine(x, base, x + w, base, fill);
        fill.setPathEffect(new DashPathEffect(new float[]{3, 3}, 0));
        cv.drawLine(x, base - cap / 2, x + w, base - cap / 2, fill);
        fill.setPathEffect(null);
        fill.setStyle(Paint.Style.FILL);
    }

    // ---------- the Treasure Road board game ----------
    private List<String[]> questions(Data.Lesson l, Data.Story[] st) {
        List<String[]> out = new ArrayList<>();
        for (Data.Story s : st)
            for (Data.Question q : s.quiz) out.add(new String[]{q.q, q.answers[0]});
        if (out.isEmpty()) {
            out.add(new String[]{l.little, "Let the children answer in their own words."});
            out.add(new String[]{l.older, "Let the children answer in their own words."});
        }
        return out;
    }

    private void game(final Data.Lesson l, final Data.Story[] st) throws Exception {
        scaled(() -> gameBody(l, st));
    }

    private void gameBody(Data.Lesson l, Data.Story[] st) {
        newPage();
        heading("The Treasure Road Game", 26, Layout.Alignment.ALIGN_CENTER, 2);
        para("Walk the road from START to FINISH.", tp(Ui.body, 13, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 12);
        final String finish = placeShort(st);
        int cols = 6, rows = 4;
        float cw = 82, ch = 72, bx = M + (BODY - cols * cw) / 2, top = y;
        TextPaint num = tp(Ui.title, 11, Ui.NAVY), big = tp(Ui.title, 24, Ui.NAVY), tiny = tp(Ui.body, 10, Ui.NAVY), name = tp(Ui.title, 12, Ui.NAVY);
        int ask = 0;
        for (int i = 0; i < cols * rows; i++) {
            int row = i / cols, in = i % cols, col = row % 2 == 0 ? in : cols - 1 - in;
            float x = bx + col * cw, yy = top + row * ch;
            int tint = TINT[i % TINT.length];
            box(x + 3, yy + 3, cw - 6, ch - 6, 10, Ui.mix(tint, 0xFFFFFFFF, .55f));
            frame(x + 3, yy + 3, cw - 6, ch - 6, 10, tint, 1.6f);
            if (i == 0) {
                centred("START", name, x + cw / 2, yy + ch / 2 + 5);
            } else if (i == cols * rows - 1) {
                centred("FINISH", name, x + cw / 2, finish == null ? yy + ch / 2 + 5 : yy + 27);
                if (finish != null) {            // the place is written out in full, on as many lines as it needs
                    StaticLayout where = layout(finish, tiny, cw - 14, Layout.Alignment.ALIGN_CENTER);
                    if (where.getLineCount() > 2) where = layout(finish, tp(Ui.body, 8.5f, Ui.NAVY), cw - 12, Layout.Alignment.ALIGN_CENTER);
                    cv.save();
                    cv.translate(x + 7, yy + 31);
                    where.draw(cv);
                    cv.restore();
                }
            } else {
                cv.drawText(String.valueOf(i), x + 9, yy + 17, num);
                if (i % 3 == 2) {
                    centred("?", big, x + cw / 2, yy + ch / 2 + 9);
                    centred("Question " + (ask % qa.size() + 1), tiny, x + cw / 2, yy + ch - 12);
                    ask++;
                } else if (i == 7 || i == 15) {
                    centred("Say the", tiny, x + cw / 2, yy + ch / 2 - 1);
                    centred("memory verse", tiny, x + cw / 2, yy + ch / 2 + 11);
                } else if (i == 4 || i == 16) {
                    centred("Go ahead", tiny, x + cw / 2, yy + ch / 2 - 1);
                    centred("2 squares", tiny, x + cw / 2, yy + ch / 2 + 11);
                }
            }
        }
        y = top + rows * ch + 14;
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block(1f) {
            @Override void draw(float k) {
                sub("How to play");
                String[] rules = {"Each player puts a button on START. Take turns to roll a die and move that many squares.",
                        "On a ? square the teacher reads that question. If you answer right, roll again.",
                        "On a memory verse square, say the memory verse (the teacher may help). Then move ahead 1 square.",
                        "On a Go ahead square, move forward 2 squares.",
                        "The first player to reach FINISH wins. Cheer for each other!"};
                for (String r : rules) para("\u2022  " + r, tp(Ui.body, z(12), Ui.NAVY), M + 4, BODY - 4, Layout.Alignment.ALIGN_NORMAL, 2);
                y += z(6);
            }
        });
        blocks.add(new Block(1f) {
            @Override void draw(float k) {
                sub("Question cards");
                List<CharSequence> items = new ArrayList<>();
                for (int i = 0; i < qa.size() && i < 12; i++) items.add((i + 1) + ".  " + qa.get(i)[0]);
                columns(items, items.size() > 6 ? 2 : 1, tp(Ui.body, z(12), Ui.NAVY), M + 4, BODY - 4, 20, z(3));
            }
        });
        flow(blocks, "The Treasure Road Game  (continued)", true);
    }

    /** Opening words of a place line that is a note ("No place is named...") rather than a place. */
    private static final String[] NOT_A_PLACE = {"No place", "No journey", "Scripture does", "Told ", "In the story", "From ", "Not ", "Unknown"};

    /**
     * The last place of the lesson as a short name for the FINISH square ("The garden of Eden"), or
     * null when there is no short name. A long name is left out rather than cut off.
     */
    private static String placeShort(Data.Story[] st) {
        if (st.length == 0 || st[st.length - 1].card == null || st[st.length - 1].card.place == null) return null;
        String p = st[st.length - 1].card.place.trim();
        for (String note : NOT_A_PLACE) if (p.startsWith(note)) return null;
        for (char stop : new char[]{'(', ',', ';', ':'}) {
            int cut = p.indexOf(stop);
            if (cut > 0) p = p.substring(0, cut);
        }
        p = p.trim();
        return p.isEmpty() || p.length() > 26 ? null : p;
    }

    // ---------- answer key ----------
    private void key(final Data.Story[] st, final boolean activities, final boolean game) throws Exception {
        scaled(() -> keyBody(st, activities, game));
    }

    private void keyBody(Data.Story[] st, boolean activities, boolean game) {
        newPage();
        heading("Answer key", 28, Layout.Alignment.ALIGN_CENTER, 8);
        List<Block> blocks = new ArrayList<>();
        if (activities) for (Data.Story s : st) blocks.add(keyBlock(s));
        if (game) blocks.add(new Block(1f) {
            @Override void draw(float k) {
                sub("Treasure Road Game: question answers");
                List<CharSequence> items = new ArrayList<>();
                for (int i = 0; i < qa.size() && i < 12; i++) items.add((i + 1) + ".  " + qa.get(i)[1]);
                columns(items, items.size() > 6 ? 2 : 1, tp(Ui.body, z(12), Ui.NAVY), M + 4, BODY - 4, 20, z(3));
            }
        });
        flow(blocks, "Answer key  (continued)", true);
    }

    /** One story's whole key: the marked word search, the maze way and every written answer together. */
    private Block keyBlock(final Data.Story s) {
        return new Block(.7f) {
            @Override void draw(float k) {
                sub(s.title);
                Games.Grid g = Games.wordSearch(s.words, seed(s));
                int[] walls = Games.maze(MAZE, MAZE, seed(s) + 1);
                float cell = Math.min(19f, 230f / g.n) * k * textScale, gw = cell * g.n, mc = 22 * k * textScale;
                float top = y;
                // word search with every word marked
                boolean[] on = new boolean[g.n * g.n];
                for (String w : s.words) markWord(g, w, on);
                for (int r = 0; r < g.n; r++)
                    for (int col = 0; col < g.n; col++)
                        if (on[r * g.n + col]) box(M + col * cell, top + r * cell, cell, cell, 3, 0xFFFFE08A);
                frame(M, top, gw, gw, 3, Ui.NAVY, 1);
                TextPaint letters = tp(Ui.title, cell * .62f, Ui.NAVY);
                float base = middle(letters);
                for (int r = 0; r < g.n; r++)
                    for (int col = 0; col < g.n; col++)
                        centred(String.valueOf(g.cells[r * g.n + col]), letters, M + (col + .5f) * cell, top + (r + .5f) * cell + base);
                float mx = M + gw + 30;
                drawMaze(mx, top, mc, walls, s.maze[0], s.maze[1], solve(walls));
                cv.drawText("Word search", M, top + Math.max(gw, mc * MAZE) + 14, tp(Ui.body, 10, Ui.SOFT));
                cv.drawText("Maze", mx, top + Math.max(gw, mc * MAZE) + 14, tp(Ui.body, 10, Ui.SOFT));
                y = top + Math.max(gw, mc * MAZE) + 26;

                StringBuilder q = new StringBuilder("Quiz:  ");
                for (int i = 0; i < s.quiz.length; i++)
                    q.append(i == 0 ? "" : "   ").append(i + 1).append(". ").append(s.quiz[i].answers[0]).append(" (").append(s.quiz[i].where).append(")");
                body(q, 12, 3);
                body("Fill in the verse:  " + s.blank + "   (" + s.vref + ")", 12, 3);
                int n = s.match.length;
                StringBuilder m = new StringBuilder("Match it:  ");
                for (int i = 0; i < n; i++) m.append(i == 0 ? "" : ";  ").append(s.match[i][0]).append(" = ").append(s.match[i][1]);
                body(m, 12, 3);
                String[] parts = Games.chunks(s.kjv, 8);
                int[] shuffled = order(parts.length, seed(s) + 4, null);
                StringBuilder v = new StringBuilder("Verse scramble, in order:  ");
                for (int i = 0; i < parts.length; i++)
                    for (int j = 0; j < shuffled.length; j++)
                        if (shuffled[j] == i) v.append(letter(j)).append(i + 1 < parts.length ? ", " : "");
                body(v, 12, 3);
                if (s.pages.length > 1) {
                    int[] pic = order(s.pages.length, seed(s) + 5, null);
                    StringBuilder o = new StringBuilder("Story order:  ");
                    for (int i = 0; i < pic.length; i++) o.append(letter(i)).append(" = ").append(pic[i] + 1).append(i + 1 < pic.length ? ",  " : "");
                    body(o, 12, 3);
                }
                rule();
            }
        };
    }

    private static void markWord(Games.Grid g, String w, boolean[] on) {
        int[][] dirs = {{0, 1}, {1, 0}, {1, 1}};
        for (int r = 0; r < g.n; r++)
            for (int c = 0; c < g.n; c++)
                for (int[] d : dirs) {
                    int er = r + d[0] * (w.length() - 1), ec = c + d[1] * (w.length() - 1);
                    if (er >= g.n || ec >= g.n) continue;
                    boolean ok = true;
                    for (int i = 0; i < w.length() && ok; i++) ok = g.cells[(r + i * d[0]) * g.n + c + i * d[1]] == w.charAt(i);
                    if (!ok) continue;
                    for (int i = 0; i < w.length(); i++) on[(r + i * d[0]) * g.n + c + i * d[1]] = true;
                    return;
                }
    }

    // ---------- take-home page ----------
    private void home(Data.Lesson l, String next) {
        newPage();
        heading("Take-home page", 26, Layout.Alignment.ALIGN_CENTER, 2);
        para(l.title, tp(Ui.body, 13, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 12);
        SpannableStringBuilder v = quote(l.verse, l.verseRed, "\n" + l.verseRef + " (KJV)");
        StaticLayout L = layout(v, tp(Ui.title, 18, Ui.NAVY), BODY - 32, Layout.Alignment.ALIGN_CENTER);
        float bh = L.getHeight() + 36;
        need(bh + 20);
        box(M, y, BODY, bh, 14, Ui.mix(accent, 0xFFFFFFFF, .65f));
        frame(M, y, BODY, bh, 14, accent, 2);
        cv.save();
        cv.translate(M + 16, y + 18);
        L.draw(cv);
        cv.restore();
        y += bh + 8;
        centred("Learn this verse by heart this week.", tp(Ui.body, 11, Ui.SOFT), W / 2f, y + 8);
        y += 22;
        sub("Talk about it at home");
        body("Ages 6\u20139: " + l.little, 13, 4);
        body("Ages 10\u201315: " + l.older, 13, 8);
        sub("Pray together");
        body(l.prayer, 13, 10);
        sub("Today I learned");
        for (int i = 0; i < 3; i++) {
            need(30);
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(.8f);
            fill.setColor(Ui.NAVY);
            cv.drawLine(M, y + 20, W - M, y + 20, fill);
            fill.setStyle(Paint.Style.FILL);
            y += 26;
        }
        y += 8;
        sub("Draw your favorite part of the story");
        float h = Math.min(190, room() - 44);
        if (h > 80) {
            frame(M, y, BODY, h, 10, 0xFFC9C2B0, 1.4f);
            y += h + 10;
        }
        if (next != null) body("Next week: " + next, 13, 0);
    }
}
