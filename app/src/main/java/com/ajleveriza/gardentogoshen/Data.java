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
    static final class Page { String text, art; }
    static final class Question { String q, ref; String[] answers; }
    static final class Story {
        String no, title, ref, lesson, age, vref, kjv, blank, trace;
        String[] choices, words, learned, maze;
        String[][] match, passage;
        Page[] pages;
        Question[] quiz;
        int stop() { return Integer.parseInt(no.substring(0, no.indexOf('.'))) - 1; }
    }

    Story[] stories;
    final Map<String, String[]> glossary = new HashMap<>();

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
                }
                JSONArray q = o.getJSONArray("quiz");
                s.quiz = new Question[q.length()];
                for (int k = 0; k < q.length(); k++) {
                    JSONObject qo = q.getJSONObject(k);
                    s.quiz[k] = new Question();
                    s.quiz[k].q = qo.getString("q");
                    s.quiz[k].ref = qo.getString("ref");
                    s.quiz[k].answers = strings(qo.getJSONArray("a"));
                }
                d.stories[i] = s;
            }
            JSONObject g = root.getJSONObject("glossary");
            for (Iterator<String> it = g.keys(); it.hasNext(); ) {
                String key = it.next();
                d.glossary.put(key, strings(g.getJSONArray(key)));
            }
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
