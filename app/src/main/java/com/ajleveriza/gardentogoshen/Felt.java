package com.ajleveriza.gardentogoshen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Splits a story picture into its felt backdrop and the figures a child can move. */
final class Felt {
    private static final Set<String> BACKDROP = new HashSet<>(Arrays.asList(
            "day", "dawn", "dusk", "dark", "split", "desert", "ground", "hill", "sea", "river", "path", "rays", "cloud",
            "room", "wall", "vine", "temple", "sun", "moon", "star", "rain", "rainbow", "mountain", "tree", "fruittree", "bush", "flower", "grass", "rock"));

    static String backdrop(String art) {
        StringBuilder out = new StringBuilder();
        for (String part : art.split(";")) {
            String p = part.trim();
            if (!p.isEmpty() && BACKDROP.contains(p.split("\\s+")[0])) out.append(out.length() == 0 ? "" : "; ").append(p);
        }
        return out.toString();
    }

    /** One of each different figure in these pictures. The same person in the same colour counts once. */
    static List<String> figures(String[] arts) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String art : arts)
            for (String part : art.split(";")) {
                String[] t = part.trim().split("\\s+");
                if (t[0].isEmpty() || BACKDROP.contains(t[0])) continue;
                StringBuilder key = new StringBuilder(t[0]);
                for (int i = 1; i < t.length; i++) if (!t[i].matches("-?\\d+(\\.\\d+)?")) key.append(' ').append(t[i]);
                if (seen.add(key.toString())) out.add(part.trim());
            }
        return out;
    }

    /** The smallest box around one figure, as left, top, right, bottom in picture units. */
    static float[] bounds(String figure) {
        final float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        Art.scene(new Pen() {
            private void add(float x, float y) {
                b[0] = Math.min(b[0], x);
                b[1] = Math.min(b[1], y);
                b[2] = Math.max(b[2], x);
                b[3] = Math.max(b[3], y);
            }
            @Override public void poly(float[] xy, int fill, int stroke, float width) {
                for (int i = 0; i + 1 < xy.length; i += 2) add(xy[i], xy[i + 1]);
            }
            @Override public void line(float[] xy, int color, float width) { poly(xy, 0, color, width); }
            @Override public void text(String s, float x, float y, float size, int color) {
                add(x - size * s.length() * .3f, y - size / 2);
                add(x + size * s.length() * .3f, y + size / 2);
            }
        }, figure, false);
        return b;
    }
}
