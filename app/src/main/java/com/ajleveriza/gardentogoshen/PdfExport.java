package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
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
import android.text.style.StyleSpan;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
    private static final int MAZE = 8;
    private static final int[] TINT = {Ui.SKY, Ui.LEAF, Ui.SUN, Ui.CORAL, Ui.GRAPE, Ui.BERRY};

    private interface Part { void run() throws Exception; }

    private final Context c;
    private final Data data;
    private final int shelf;
    private final PdfDocument pdf = new PdfDocument();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint image = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final int accent;
    private final String footer;
    private PdfDocument.Page page;
    private Canvas cv;
    private float y;
    private int number, problems;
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
        if (page != null) pdf.finishPage(page);
        page = pdf.startPage(new PdfDocument.PageInfo.Builder(W, H, ++number).create());
        cv = page.getCanvas();
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(accent);
        cv.drawRect(0, 0, W, 12, fill);
        TextPaint small = tp(Ui.body, 9, Ui.SOFT);
        cv.drawText(footer + "  -  page " + number, M, H - 22, small);
        y = TOP;
    }

    private float room() { return H - BOTTOM - y; }

    private void need(float h) {
        if (h > room() && y > TOP + 1) newPage();
    }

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
                if (y > TOP + 1) { newPage(); continue; }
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
        para(s, tp(Ui.body, size, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, after);
    }

    /** A title, kept with the text that follows it. */
    private void heading(String s, float size, Layout.Alignment a, float after) {
        need(size * 1.4f + 80);
        para(s, tp(Ui.title, size, Ui.NAVY), M, BODY, a, after);
    }

    private void sub(String s) {
        need(90);
        para(s, tp(Ui.title, 15, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 4);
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

    // ---------- pictures ----------
    private float pictureHeight(String name, float w) {
        Bitmap b = name == null ? null : Data.picture(c, name, PIC);
        return b != null ? w * b.getHeight() / b.getWidth() : w * Art.H / Art.W;
    }

    /** The painted picture, or the drawn scene if that picture has not been added. */
    private void picture(String name, String spec, float x, float w) {
        Bitmap b = name == null ? null : Data.picture(c, name, PIC);
        float h = pictureHeight(name, w);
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
            picture(pg.pic, pg.art, M + 10, BODY - 20);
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

    private void guide(Data.Lesson l, Data.Story[] st) {
        newPage();
        heading("Introduction", 28, Layout.Alignment.ALIGN_CENTER, 8);
        LinkedHashSet<String> points = new LinkedHashSet<>();
        for (Data.Story s : st) Collections.addAll(points, s.learned);
        if (points.isEmpty()) points.add(l.aim);
        sub("Key points");
        int k = 0;
        for (String p : points) {
            if (k++ >= 6) break;
            para("\u2022  " + p, tp(Ui.body, 13, Ui.NAVY), M + 6, BODY - 6, Layout.Alignment.ALIGN_NORMAL, 3);
        }
        y += 6;
        rule();
        Data.Card all = null;
        if (st.length > 0) {
            List<Data.Card> cards = new ArrayList<>();
            for (Data.Story s : st) cards.add(s.card);
            all = Data.Card.join(cards);
        }
        if (all != null) {
            String[][] lines = {{"People", Data.Card.text(Arrays.asList(all.people), "; ")}, {"In the story", all.told},
                    {"Place", all.place}, {"What we will learn", l.aim}};
            for (String[] line : lines) {
                if (line[1].isEmpty()) continue;
                need(60);
                para(line[0], tp(Ui.body, 10, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_NORMAL, 0);
                body(line[1], 13, 5);
            }
            if (all.box != null) map(all);
        } else {
            sub("What we will learn");
            body(l.aim, 13, 6);
        }
        rule();
        heading("Lesson Guide", 20, Layout.Alignment.ALIGN_NORMAL, 4);
        if (l.note != null) step("Teacher's note", l.note);
        step("1. Opening game", l.game);
        StringBuilder titles = new StringBuilder();
        for (Data.Story s : st) titles.append(titles.length() == 0 ? "" : "\n").append(s.title).append("  (").append(s.where).append(")");
        step("2. Tell the story", st.length == 0 ? "Review week: let the children retell the stories they have learned."
                : "Read the story pages that follow, showing each picture, or tell it in your own words.\n" + titles);
        step("3. Memory verse (KJV)", quote(l.verse, l.verseRed, "\n" + l.verseRef));
        step("4. Talk about it", "Ages 6\u20139: " + l.little + "\n\nAges 10\u201315: " + l.older);
        if (l.jesusRef != null) step("Points to Jesus (KJV)", quote(l.jesusText, l.jesusRed, "\n" + l.jesusRef));
        step("5. Craft or activity", l.craft);
        step("6. Pray", l.prayer);
        if (hasRed(l, st)) para("The words of Jesus are printed in red.", tp(Ui.body, 11, RED), M, BODY, Layout.Alignment.ALIGN_NORMAL, 0);
    }

    private static boolean hasRed(Data.Lesson l, Data.Story[] st) {
        if (l.verseRed || l.jesusRed) return true;
        for (Data.Story s : st) for (String[] v : s.passage) if (v.length > 2 && !v[2].isEmpty()) return true;
        return false;
    }

    private void step(String title, CharSequence text) {
        sub(title);
        body(text, 12.5f, 6);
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
        for (Data.Story s : st) {
            newPage();
            heading(s.title, 24, Layout.Alignment.ALIGN_CENTER, 0);
            para(s.ref + "   -   " + s.where, tp(Ui.body, 11, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 10);
            for (Data.Page pg : s.pages) {
                TextPaint p = tp(Ui.body, 15, Ui.NAVY);
                StaticLayout L = layout(pg.text, p, BODY - 20, Layout.Alignment.ALIGN_NORMAL);
                float pw = 380;
                need(pictureHeight(pg.pic, pw) + 10 + L.getHeight() + 16);
                picture(pg.pic, pg.art, M + (BODY - pw) / 2, pw);
                y += 10;
                para(pg.text, p, M + 10, BODY - 20, Layout.Alignment.ALIGN_NORMAL, 16);
            }
            if (passageDone) hardWords(s);
        }
    }

    private void passages(Data.Story[] st, boolean withWords) {
        for (Data.Story s : st) {
            newPage();
            heading("Bible passage (KJV)", 22, Layout.Alignment.ALIGN_CENTER, 0);
            para(s.where, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 6);
            boolean red = false;
            for (String[] v : s.passage) if (v.length > 2 && !v[2].isEmpty()) red = true;
            if (red) para("The words of Jesus are in red.", tp(Ui.body, 11, RED), M, BODY, Layout.Alignment.ALIGN_NORMAL, 6);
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
                para(b, tp(Ui.body, 14, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 6);
            }
            if (withWords) hardWords(s);
        }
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
            para(b, tp(Ui.body, 12.5f, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 3);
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

    private void activities(Data.Story s) {
        newPage();
        heading("Activities", 26, Layout.Alignment.ALIGN_CENTER, 0);
        para(s.title, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 8);
        safe(() -> wordSearch(s));
        safe(() -> verseBlank(s));
        safe(() -> mazeAndMatch(s));
        safe(() -> quiz(s));
        safe(() -> scramble(s));
        safe(() -> storyOrder(s));
    }

    private void wordSearch(Data.Story s) {
        Games.Grid g = Games.wordSearch(s.words, seed(s));
        float cell = Math.min(27f, 318f / g.n), gw = cell * g.n;
        sub("Word search");
        need(gw + 12);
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
            for (int k = 0; k < g.n; k++)
                centred(String.valueOf(g.cells[r * g.n + k]), letters, M + (k + .5f) * cell, top + (r + .5f) * cell + base);
        float lx = M + gw + 22;
        TextPaint head = tp(Ui.title, 13, Ui.NAVY), list = tp(Ui.body, 13, Ui.NAVY);
        cv.drawText("Find these words:", lx, top + 12, head);
        float ly = top + 34;
        for (String w : s.words) {
            frame(lx, ly - 9, 9, 9, 1.5f, Ui.NAVY, 1);
            cv.drawText(w, lx + 16, ly, list);
            ly += 19;
        }
        y = top + Math.max(gw, ly - top) + 14;
    }

    private void verseBlank(Data.Story s) {
        sub("Fill in the verse");
        String shown = s.kjv;
        Matcher m = Pattern.compile("(?i)\\b" + Pattern.quote(s.blank) + "\\b").matcher(shown);
        if (m.find()) shown = shown.substring(0, m.start()) + "__________" + shown.substring(m.end());
        para(quote(shown, s.red, "   " + s.vref + " (KJV)"), tp(Ui.body, 14, Ui.NAVY), M, BODY, Layout.Alignment.ALIGN_NORMAL, 4);
        List<String> choices = new ArrayList<>(Arrays.asList(s.choices));
        Collections.shuffle(choices, new Random(seed(s)));
        body("Choose the missing word:   " + TextUtils.join("   /   ", choices), 12.5f, 12);
    }

    /** The maze beside the matching game. */
    private void mazeAndMatch(Data.Story s) {
        float cell = 31, side = cell * MAZE, x2 = M + side + 30;
        need(side + 56);
        float top = y;
        TextPaint head = tp(Ui.title, 15, Ui.NAVY), small = tp(Ui.body, 11.5f, Ui.SOFT);
        cv.drawText("Maze", M, top + 12, head);
        cv.drawText("Help the " + s.maze[0] + " get to the " + s.maze[1] + ".", M, top + 28, small);
        drawMaze(M, top + 38, cell, Games.maze(MAZE, MAZE, seed(s) + 1), s.maze[0], s.maze[1], null);
        cv.drawText("Match it", x2, top + 12, head);
        cv.drawText("Draw a line from each word", x2, top + 28, small);
        cv.drawText("to its picture.", x2, top + 41, small);
        int n = s.match.length;
        int[] left = order(n, seed(s) + 2, null), right = order(n, seed(s) + 3, left);
        TextPaint word = tp(Ui.body, 13, Ui.NAVY);
        float row = Math.min(40f, (side - 8) / Math.max(1, n));
        for (int i = 0; i < n; i++) {
            float cy = top + 58 + i * row;
            String label = TextUtils.ellipsize(s.match[left[i]][0], word, 96, TextUtils.TruncateAt.END).toString();
            cv.drawText(label, x2, cy + 4, word);
            dot(x2 + 104, cy);
            dot(x2 + 160, cy);
            IconAssets.draw(c, cv, s.match[right[i]][1], x2 + 168, cy - 15, 30, false);
        }
        y = top + Math.max(side + 44, 58 + n * row) + 12;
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
        Art.icon(new CanvasPen(cv, x + (MAZE * MAZE - 1) % MAZE * cell + (cell - s) / 2, top + (MAZE - 1) * cell + (cell - s) / 2, s / 100), to, false);
        Art.icon(new CanvasPen(cv, x + (cell - s) / 2, top + (cell - s) / 2, s / 100), from, false);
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

    private void quiz(Data.Story s) {
        sub("Quiz");
        TextPaint q = tp(Ui.title, 13, Ui.NAVY), a = tp(Ui.body, 12.5f, Ui.NAVY);
        for (int k = 0; k < s.quiz.length; k++) {
            Data.Question question = s.quiz[k];
            int n = question.answers.length;
            need(30 + 18 * n);
            para((k + 1) + ".  " + question.q, q, M, BODY, Layout.Alignment.ALIGN_NORMAL, 2);
            for (int i = 0; i < n; i++)
                para("(   )  " + question.answers[(i + k + 1) % n], a, M + 14, BODY - 14, Layout.Alignment.ALIGN_NORMAL, 1);
            y += 6;
        }
    }

    private static String letter(int i) { return String.valueOf((char) ('A' + i)); }

    /** The verse cut into pieces, out of order, to put back together on paper. */
    private void scramble(Data.Story s) {
        String[] parts = Games.chunks(s.kjv, 8);
        int[] shuffled = order(parts.length, seed(s) + 4, null);
        sub("Verse scramble");
        body("Write the letters in the right order to make the verse " + s.vref + " (KJV).", 12.5f, 4);
        for (int i = 0; i < shuffled.length; i++)
            para(letter(i) + ")  " + parts[shuffled[i]], tp(Ui.body, 13, s.red ? RED : Ui.NAVY), M + 10, BODY - 10, Layout.Alignment.ALIGN_NORMAL, 2);
        y += 4;
        need(40);
        body("The verse in order:   ______   ______   ______   ______   ______   ______   ______   ______", 12.5f, 10);
    }

    /** The story pictures out of order, to number from first to last. */
    private void storyOrder(Data.Story s) {
        int n = s.pages.length;
        if (n < 2) return;
        int[] shuffled = order(n, seed(s) + 5, null);
        sub("Story order");
        body("Write 1, 2, 3 ... in each box to put the pictures in the order of the story.", 12.5f, 4);
        float pw = 160, gap = (BODY - 3 * pw) / 2, ph = pictureHeight(s.pages[0].pic, pw), rowH = ph + 34;
        TextPaint p = tp(Ui.title, 13, Ui.NAVY);
        for (int i = 0; i < n; i++) {
            int col = i % 3;
            if (col == 0) need(rowH + 4);
            float x = M + col * (pw + gap);
            Data.Page pg = s.pages[shuffled[i]];
            float rowTop = y;
            picture(pg.pic, pg.art, x, pw);
            cv.drawText(letter(i) + ")", x, rowTop + ph + 20, p);
            frame(x + 40, rowTop + ph + 6, 26, 20, 3, Ui.NAVY, 1.2f);
            y = rowTop;
            if (col == 2 || i == n - 1) y = rowTop + rowH;
        }
        y += 6;
    }

    // ---------- coloring and tracing ----------
    /** The coloring picture and the tracing shape of a story, both drawn as in the app. */
    private void coloring(Data.Story s) {
        newPage();
        heading("Color it and trace it", 24, Layout.Alignment.ALIGN_CENTER, 0);
        para(s.title, tp(Ui.body, 12, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 8);
        int best = 0;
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
        safe(() -> trace(s));
    }

    private void trace(Data.Story s) {
        float side = 190;
        need(side + 30);
        float top = y;
        float[][] shape = Games.traceShape(s.trace);
        box(M, top, side, side, 8, Ui.WHITE);
        frame(M, top, side, side, 8, Ui.NAVY, 1.2f);
        float k = side / 100;
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeCap(Paint.Cap.ROUND);
        fill.setStrokeJoin(Paint.Join.ROUND);
        fill.setStrokeWidth(1.6f * k);
        fill.setColor(0xFF7A83AD);
        fill.setPathEffect(new DashPathEffect(new float[]{2 * k, 2.6f * k}, 0));
        Path path = new Path();
        for (float[] line : shape) {
            path.reset();
            path.moveTo(M + line[0] * k, top + line[1] * k);
            for (int i = 2; i + 1 < line.length; i += 2) path.lineTo(M + line[i] * k, top + line[i + 1] * k);
            cv.drawPath(path, fill);
        }
        fill.setPathEffect(null);
        fill.setStrokeCap(Paint.Cap.BUTT);
        fill.setStyle(Paint.Style.FILL);
        float tx = M + side + 26;
        TextPaint head = tp(Ui.title, 15, Ui.NAVY), small = tp(Ui.body, 12.5f, Ui.NAVY);
        cv.drawText("Trace it", tx, top + 14, head);
        cv.drawText("Trace the dotted " + s.trace + " with a pencil.", tx, top + 34, small);
        cv.drawText("Then write your name:", tx, top + 74, small);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(1);
        fill.setColor(Ui.NAVY);
        cv.drawLine(tx, top + 112, W - M, top + 112, fill);
        cv.drawText("Draw your own " + s.trace + " here:", tx, top + 142, small);
        frame(tx, top + 150, W - M - tx, 36, 4, 0xFFC9C2B0, 1);
        fill.setStyle(Paint.Style.FILL);
        y = top + side + 10;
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

    private void game(Data.Lesson l, Data.Story[] st) {
        newPage();
        heading("The Treasure Road Game", 26, Layout.Alignment.ALIGN_CENTER, 2);
        para("Walk the road to " + place(st) + ".", tp(Ui.body, 13, Ui.SOFT), M, BODY, Layout.Alignment.ALIGN_CENTER, 12);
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
                centred("FINISH", name, x + cw / 2, yy + ch / 2 - 2);
                String where = TextUtils.ellipsize(placeShort(st), tiny, cw - 12, TextUtils.TruncateAt.END).toString();
                centred(where, tiny, x + cw / 2, yy + ch / 2 + 14);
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
        sub("How to play");
        String[] rules = {"Each player puts a button on START. Take turns to roll a die and move that many squares.",
                "On a ? square the teacher reads that question. If you answer right, roll again.",
                "On a memory verse square, say the memory verse (the teacher may help). Then move ahead 1 square.",
                "On a Go ahead square, move forward 2 squares.",
                "The first player to reach FINISH wins. Cheer for each other!"};
        for (String r : rules) para("\u2022  " + r, tp(Ui.body, 12, Ui.NAVY), M + 4, BODY - 4, Layout.Alignment.ALIGN_NORMAL, 2);
        y += 6;
        sub("Question cards");
        for (int i = 0; i < qa.size() && i < 12; i++)
            para((i + 1) + ".  " + qa.get(i)[0], tp(Ui.body, 12, Ui.NAVY), M + 4, BODY - 4, Layout.Alignment.ALIGN_NORMAL, 2);
    }

    private static String placeShort(Data.Story[] st) {
        if (st.length == 0) return "the end";
        String p = st[st.length - 1].card.place;
        int cut = p.indexOf(',');
        return cut > 0 ? p.substring(0, cut) : p;
    }

    private static String place(Data.Story[] st) {
        return st.length == 0 ? "the finish" : placeShort(st);
    }

    // ---------- answer key ----------
    private void key(Data.Story[] st, boolean activities, boolean game) {
        newPage();
        heading("Answer key", 28, Layout.Alignment.ALIGN_CENTER, 8);
        if (activities)
            for (Data.Story s : st) {
                safe(() -> keyFor(s));
            }
        if (game) {
            sub("Treasure Road Game: question answers");
            for (int i = 0; i < qa.size() && i < 12; i++)
                para((i + 1) + ".  " + qa.get(i)[1], tp(Ui.body, 12, Ui.NAVY), M + 4, BODY - 4, Layout.Alignment.ALIGN_NORMAL, 2);
        }
    }

    private void keyFor(Data.Story s) {
        sub(s.title);
        Games.Grid g = Games.wordSearch(s.words, seed(s));
        int[] walls = Games.maze(MAZE, MAZE, seed(s) + 1);
        float cell = Math.min(19f, 230f / g.n), gw = cell * g.n, mc = 22;
        need(Math.max(gw, mc * MAZE) + 30);
        float top = y;
        // word search with every word marked
        boolean[] on = new boolean[g.n * g.n];
        for (String w : s.words) markWord(g, w, on);
        for (int r = 0; r < g.n; r++)
            for (int k = 0; k < g.n; k++)
                if (on[r * g.n + k]) box(M + k * cell, top + r * cell, cell, cell, 3, 0xFFFFE08A);
        frame(M, top, gw, gw, 3, Ui.NAVY, 1);
        TextPaint letters = tp(Ui.title, cell * .62f, Ui.NAVY);
        float base = middle(letters);
        for (int r = 0; r < g.n; r++)
            for (int k = 0; k < g.n; k++)
                centred(String.valueOf(g.cells[r * g.n + k]), letters, M + (k + .5f) * cell, top + (r + .5f) * cell + base);
        float mx = M + gw + 30;
        drawMaze(mx, top, mc, walls, s.maze[0], s.maze[1], solve(walls));
        cv.drawText("Word search", M, top + Math.max(gw, mc * MAZE) + 14, tp(Ui.body, 10, Ui.SOFT));
        cv.drawText("Maze", mx, top + Math.max(gw, mc * MAZE) + 14, tp(Ui.body, 10, Ui.SOFT));
        y = top + Math.max(gw, mc * MAZE) + 26;

        StringBuilder q = new StringBuilder("Quiz:  ");
        for (int k = 0; k < s.quiz.length; k++)
            q.append(k == 0 ? "" : "   ").append(k + 1).append(". ").append(s.quiz[k].answers[0]).append(" (").append(s.quiz[k].where).append(")");
        body(q, 12, 3);
        body("Fill in the verse:  " + s.blank + "   (" + s.vref + ")", 12, 3);
        int n = s.match.length;
        int[] left = order(n, seed(s) + 2, null), right = order(n, seed(s) + 3, left);
        StringBuilder m = new StringBuilder("Match it:  ");
        for (int i = 0; i < n; i++) m.append(i == 0 ? "" : ";  ").append(s.match[i][0]).append(" = ").append(s.match[i][1]);
        body(m, 12, 3);
        String[] parts = Games.chunks(s.kjv, 8);
        int[] shuffled = order(parts.length, seed(s) + 4, null);
        StringBuilder v = new StringBuilder("Verse scramble, in order:  ");
        for (int i = 0; i < parts.length; i++)
            for (int k = 0; k < shuffled.length; k++)
                if (shuffled[k] == i) v.append(letter(k)).append(i + 1 < parts.length ? ", " : "");
        body(v, 12, 3);
        if (s.pages.length > 1) {
            int[] pic = order(s.pages.length, seed(s) + 5, null);
            StringBuilder o = new StringBuilder("Story order:  ");
            for (int k = 0; k < pic.length; k++) o.append(letter(k)).append(" = ").append(pic[k] + 1).append(k + 1 < pic.length ? ",  " : "");
            body(o, 12, 3);
        }
        rule();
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
