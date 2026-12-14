package com.ajleveriza.gardentogoshen;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Stories from assets/stories.json and the painted pictures in assets/art. */
final class Data {
    static final class Page {
        public String pic; String text, art; }
    static final class Question { String q, ref, where; String[] answers; }
    static final class Story {
        String no, title, ref, where, lesson, age, vref, kjv, blank, trace;
        /** True when the key verse is spoken by Jesus, so it is shown in red. */
        boolean red;
        String[] choices, words, learned, maze;
        String[][] match, passage;
        Page[] pages;
        Question[] quiz;
        int stop() { return Integer.parseInt(no.substring(0, no.indexOf('.'))) - 1; }
        /** 0 is Genesis, 1 is the parables. */
        int book() { return stop() < GENESIS_STOPS ? 0 : 1; }
    }

    static final class Lesson {
        String title, aim, game, little, older, prayer, craft, verseRef, verse, jesusRef, jesusText, note;
        boolean verseRed, jesusRed;
        String[] stories;
    }
    /** A DVBS day, listed in the order days are added when the school is longer. */
    static final class Day { int lesson; String[] stories; }

    static final int GENESIS_STOPS = 24;
    /** Teacher plans and DVBS days, by book. */
    final Lesson[][] lessons = new Lesson[2][];
    final Day[][] dvbs = new Day[2][];
    Story[] stories;
    /** Hard words by book: the same word can mean something else in Genesis and in a parable. */
    final Map<String, String[]> glossary = new HashMap<>(), parableGlossary = new HashMap<>();
    /** Passages kept out of the children's stories, shown only to grown-ups. */
    final Map<String, String[][]> teacher = new HashMap<>();

    private static byte[] read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private static String[] strings(JSONArray a) throws JSONException {
        String[] s = new String[a.length()];
        for (int i = 0; i < s.length; i++) s[i] = a.getString(i);
        return s;
    }

    private static String[][] pairs(JSONArray a) throws JSONException {
        String[][] s = new String[a.length()][];
        for (int i = 0; i < s.length; i++) s[i] = strings(a.getJSONArray(i));
        return s;
    }

    private static void glossary(JSONObject g, Map<String, String[]> into) throws JSONException {
        for (Iterator<String> it = g.keys(); it.hasNext(); ) {
            String key = it.next();
            into.put(key, strings(g.getJSONArray(key)));
        }
    }

    private static Lesson[] lessons(JSONArray plan) throws JSONException {
        Lesson[] all = new Lesson[plan.length()];
        for (int i = 0; i < plan.length(); i++) {
            JSONObject o = plan.getJSONObject(i);
            Lesson l = all[i] = new Lesson();
            l.title = o.getString("t");
            l.stories = strings(o.getJSONArray("s"));
            l.aim = o.getString("aim");
            l.game = o.getString("game");
            l.little = o.getString("q1");
            l.older = o.getString("q2");
            l.prayer = o.getString("pray");
            l.craft = o.getString("craft");
            l.note = o.optString("n", null);
            l.verseRef = o.getJSONArray("v").getString(0);
            l.verse = o.getJSONArray("v").getString(1);
            l.verseRed = o.optBoolean("vred");
            if (o.has("j")) {
                l.jesusRef = o.getJSONArray("j").getString(0);
                l.jesusText = o.getJSONArray("j").getString(1);
                l.jesusRed = o.optBoolean("jred");
            }
        }
        return all;
    }

    private static Day[] days(JSONArray days) throws JSONException {
        Day[] all = new Day[days.length()];
        for (int i = 0; i < days.length(); i++) {
            all[i] = new Day();
            all[i].lesson = days.getJSONObject(i).getInt("l");
            all[i].stories = strings(days.getJSONObject(i).getJSONArray("s"));
        }
        return all;
    }

    static Data load(Context c) {
        try {
            JSONObject root = new JSONObject(new String(read(c.getAssets().open("stories.json")), "UTF-8"));
            Data d = new Data();
            JSONArray list = root.getJSONArray("stories");
            d.stories = new Story[list.length()];
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                Story s = new Story();
                s.no = o.getString("no");
                s.title = o.getString("title");
                s.ref = o.getString("ref");
                s.where = o.getString("where");
                s.red = o.optBoolean("red");
                s.lesson = o.getString("lesson");
                s.age = o.getString("age");
                s.vref = o.getString("vref");
                s.kjv = o.getString("kjv");
                s.blank = o.getString("blank");
                s.trace = o.getString("trace");
                s.choices = strings(o.getJSONArray("blankChoices"));
                s.words = strings(o.getJSONArray("words"));
                s.learned = strings(o.getJSONArray("learned"));
                s.maze = strings(o.getJSONArray("maze"));
                s.match = pairs(o.getJSONArray("match"));
                s.passage = pairs(o.getJSONArray("passage"));
                JSONArray p = o.getJSONArray("pages");
                s.pages = new Page[p.length()];
                for (int k = 0; k < p.length(); k++) {
                    s.pages[k] = new Page();
                    s.pages[k].text = p.getJSONObject(k).getString("t");
                    s.pages[k].art = p.getJSONObject(k).getString("art");
                    s.pages[k].pic = s.no + "-" + p.getJSONObject(k).optInt("pic", k + 1);
                }
                JSONArray q = o.getJSONArray("quiz");
                s.quiz = new Question[q.length()];
                for (int k = 0; k < q.length(); k++) {
                    JSONObject qo = q.getJSONObject(k);
                    s.quiz[k] = new Question();
                    s.quiz[k].q = qo.getString("q");
                    s.quiz[k].ref = qo.getString("ref");
                    s.quiz[k].where = qo.getString("where");
                    s.quiz[k].answers = strings(qo.getJSONArray("a"));
                }
                d.stories[i] = s;
            }
            glossary(root.getJSONObject("glossary"), d.glossary);
            glossary(root.getJSONObject("pglossary"), d.parableGlossary);
            JSONObject t = root.getJSONObject("teacher");
            for (Iterator<String> it = t.keys(); it.hasNext(); ) {
                String key = it.next();
                d.teacher.put(key, pairs(t.getJSONArray(key)));
            }
            d.lessons[0] = lessons(root.getJSONArray("lessons"));
            d.lessons[1] = lessons(root.getJSONArray("plessons"));
            d.dvbs[0] = days(root.getJSONArray("dvbs"));
            d.dvbs[1] = days(root.getJSONArray("pdvbs"));
            return d;
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("stories.json could not be read", e);
        }
    }

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap b) { return b.getByteCount(); }
    };

    /** The painted picture with this name, or null if it has not been added yet. */
    static Bitmap picture(Context c, String name, int width) {
        String key = name + "@" + width;
        Bitmap hit = CACHE.get(key);
        if (hit != null) return hit;
        for (String end : new String[]{".jpg", ".webp", ".png"}) {
            try {
                byte[] raw = read(c.getAssets().open("art/" + name + end));
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                o.inSampleSize = 1;
                while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2;
                o.inJustDecodeBounds = false;
                Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                if (b != null) CACHE.put(key, b);
                return b;
            } catch (IOException missing) {
                // try the next file type
            }
        }
        return null;
    }
}
