package com.ajleveriza.gardentogoshen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Clean outlines from an icon picture, for tracing and coloring.
 * Plain Java with no Android classes, so it can be tested on a computer.
 * All results are polylines in a 100 x 100 box; a closed line repeats its first point at the end.
 */
final class Outline {
    private Outline() { }

    /** The outer shape of the picture (where it is not see-through). */
    static float[][] outer(int[] argb, int w, int h) {
        float[] a = new float[w * h];
        for (int i = 0; i < a.length; i++) a[i] = (argb[i] >>> 24) / 255f;
        a = blur(blur(a, w, h), w, h);
        return lines(a, w, h, .5f, area(w, 5), w * .006f);
    }

    /** The outer shape plus the lines between the main colours inside it. */
    static float[][] drawing(int[] argb, int w, int h, int colours) {
        int n = w * h;
        boolean[] solid = new boolean[n];
        for (int i = 0; i < n; i++) solid[i] = (argb[i] >>> 24) >= 128;
        // The thin shaded rim of a picture is not a colour of its own: colours are taken from inside it
        // and then spread out to the edge, so the outer edge is drawn once.
        int rim = Math.max(2, w / 32);
        boolean[] inner = solid.clone();
        for (int r = 0; r < rim; r++) inner = erode(inner, w, h);
        float[][] px = new float[n][];
        int count = 0;
        for (int i = 0; i < n; i++) if (inner[i]) { px[i] = lab(argb[i]); count++; }
        if (count < 50) return outer(argb, w, h);
        int[] label = cluster(px, inner, colours);
        label = mode(label, w, h);
        label = mode(label, w, h);
        for (int r = 0; r < w + h; r++) {                // until every connected part has a colour
            int[] next = spread(label, solid, w, h);
            if (java.util.Arrays.equals(next, label)) break;
            label = next;
        }
        for (int i = 0; i < n; i++) if (solid[i] && label[i] < 0) label[i] = colours;   // thin loose parts
        float min = area(w, 3.2f);
        List<float[]> out = new ArrayList<>();
        for (int k = 0; k <= colours; k++) {
            float[] f = new float[n];
            boolean any = false;
            for (int i = 0; i < n; i++) if (label[i] == k) { f[i] = 1; any = true; }
            if (!any) continue;
            f = blur(f, w, h);
            for (float[] l : lines(f, w, h, .5f, min, w * .006f)) out.add(l);
        }
        if (out.isEmpty()) return outer(argb, w, h);
        // Biggest first: drawn filled white and then outlined in this order, each shape covers the edge
        // of the one under it, so two colours that meet give one line, not two.
        java.util.Collections.sort(out, (x, y) -> Float.compare(Math.abs(shoelace(y)), Math.abs(shoelace(x))));
        return out.toArray(new float[0][]);
    }

    private static boolean[] erode(boolean[] m, int w, int h) {
        boolean[] o = new boolean[m.length];
        for (int y = 1; y + 1 < h; y++)
            for (int x = 1; x + 1 < w; x++) {
                int i = y * w + x;
                o[i] = m[i] && m[i - 1] && m[i + 1] && m[i - w] && m[i + w];
            }
        return o;
    }

    /** Unlabelled picture pixels take the colour group of a labelled neighbour. */
    private static int[] spread(int[] label, boolean[] solid, int w, int h) {
        int[] o = label.clone();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (!solid[i] || label[i] >= 0) continue;
                if (x > 0 && label[i - 1] >= 0) o[i] = label[i - 1];
                else if (x + 1 < w && label[i + 1] >= 0) o[i] = label[i + 1];
                else if (y > 0 && label[i - w] >= 0) o[i] = label[i - w];
                else if (y + 1 < h && label[i + w] >= 0) o[i] = label[i + w];
            }
        return o;
    }

    /** Smallest area kept, as a share of the picture: percent of the 100 x 100 box. */
    private static float area(int w, float percentSide) { return percentSide * percentSide; }

    // ---------- marching squares ----------
    /** Closed outlines where the value is at least level, simplified and scaled to 100 x 100. */
    static float[][] lines(float[] v, int w, int h, float level, float minArea, float tolerance) {
        int W = w + 2, H = h + 2;                       // a border of zero closes every outline
        float[] g = new float[W * H];
        for (int y = 0; y < h; y++) System.arraycopy(v, y * w, g, (y + 1) * W + 1, w);
        HashMap<Integer, int[]> link = new HashMap<>();
        for (int y = 0; y + 1 < H; y++)
            for (int x = 0; x + 1 < W; x++) {
                int a = g[y * W + x] >= level ? 1 : 0, b = g[y * W + x + 1] >= level ? 2 : 0;
                int c = g[(y + 1) * W + x + 1] >= level ? 4 : 0, d = g[(y + 1) * W + x] >= level ? 8 : 0;
                int code = a | b | c | d;
                if (code == 0 || code == 15) continue;
                int top = (y * W + x) * 2, bottom = ((y + 1) * W + x) * 2, left = (y * W + x) * 2 + 1, right = (y * W + x + 1) * 2 + 1;
                switch (code) {
                    case 1: case 14: join(link, left, top); break;
                    case 2: case 13: join(link, top, right); break;
                    case 3: case 12: join(link, left, right); break;
                    case 4: case 11: join(link, right, bottom); break;
                    case 6: case 9: join(link, top, bottom); break;
                    case 7: case 8: join(link, left, bottom); break;
                    case 5: join(link, left, top); join(link, right, bottom); break;
                    default: join(link, top, right); join(link, left, bottom); break;   // 10
                }
            }
        List<float[]> out = new ArrayList<>();
        HashMap<Integer, Boolean> used = new HashMap<>();
        for (Integer start : link.keySet()) {
            if (used.containsKey(start)) continue;
            List<Integer> chain = new ArrayList<>();
            int prev = -1, cur = start;
            while (cur >= 0 && !used.containsKey(cur)) {
                used.put(cur, true);
                chain.add(cur);
                int[] nb = link.get(cur);
                int next = nb[0] != prev ? nb[0] : nb[1];
                if (next == prev && nb[1] == prev) next = -1;
                prev = cur;
                cur = next;
            }
            if (chain.size() < 4) continue;
            float[] p = new float[chain.size() * 2 + 2];
            for (int i = 0; i < chain.size(); i++) point(g, W, chain.get(i), level, p, i * 2);
            p[p.length - 2] = p[0];
            p[p.length - 1] = p[1];
            float s = 100f / Math.max(w, h);
            for (int i = 0; i < p.length; i++) p[i] = (p[i] - 1) * s;
            if (Math.abs(shoelace(p)) < minArea) continue;
            out.add(smooth(simplify(p, tolerance * s), 2));
        }
        return out.toArray(new float[0][]);
    }

    /** Rounds the corners of a closed line (Chaikin), so outlines look drawn, not jagged. */
    static float[] smooth(float[] p, int times) {
        for (int t = 0; t < times; t++) {
            int n = p.length / 2 - 1;                       // the last point repeats the first
            if (n < 3) return p;
            float[] q = new float[n * 4 + 2];
            for (int i = 0; i < n; i++) {
                float ax = p[i * 2], ay = p[i * 2 + 1], bx = p[(i + 1) * 2], by = p[(i + 1) * 2 + 1];
                q[i * 4] = .75f * ax + .25f * bx;
                q[i * 4 + 1] = .75f * ay + .25f * by;
                q[i * 4 + 2] = .25f * ax + .75f * bx;
                q[i * 4 + 3] = .25f * ay + .75f * by;
            }
            q[n * 4] = q[0];
            q[n * 4 + 1] = q[1];
            p = q;
        }
        return p;
    }

    private static void join(HashMap<Integer, int[]> link, int a, int b) {
        add(link, a, b);
        add(link, b, a);
    }

    private static void add(HashMap<Integer, int[]> link, int a, int b) {
        int[] e = link.get(a);
        if (e == null) link.put(a, new int[]{b, -1});
        else if (e[1] == -1) e[1] = b;
    }

    /** Where the outline crosses this cell edge. */
    private static void point(float[] g, int W, int edge, float level, float[] p, int at) {
        int cell = edge / 2, x = cell % W, y = cell / W;
        boolean vertical = (edge & 1) == 1;
        float v0 = g[cell], v1 = vertical ? g[cell + W] : g[cell + 1];
        float t = v1 == v0 ? .5f : Math.max(0, Math.min(1, (level - v0) / (v1 - v0)));
        p[at] = vertical ? x : x + t;
        p[at + 1] = vertical ? y + t : y;
    }

    static float shoelace(float[] p) {
        float s = 0;
        for (int i = 0; i + 3 < p.length; i += 2) s += p[i] * p[i + 3] - p[i + 2] * p[i + 1];
        return s / 2;
    }

    /** Fewer points, same shape (Douglas-Peucker). */
    static float[] simplify(float[] p, float tol) {
        int n = p.length / 2;
        if (n < 4) return p;
        boolean[] keep = new boolean[n];
        keep[0] = keep[n - 1] = true;
        int far = 0;                                     // split a closed line at its farthest point first
        float best = -1;
        for (int i = 1; i < n - 1; i++) {
            float dx = p[i * 2] - p[0], dy = p[i * 2 + 1] - p[1], d = dx * dx + dy * dy;
            if (d > best) { best = d; far = i; }
        }
        keep[far] = true;
        dp(p, 0, far, tol, keep);
        dp(p, far, n - 1, tol, keep);
        int m = 0;
        for (boolean k : keep) if (k) m++;
        float[] out = new float[m * 2];
        for (int i = 0, j = 0; i < n; i++) if (keep[i]) { out[j++] = p[i * 2]; out[j++] = p[i * 2 + 1]; }
        return out;
    }

    private static void dp(float[] p, int a, int b, float tol, boolean[] keep) {
        if (b <= a + 1) return;
        float ax = p[a * 2], ay = p[a * 2 + 1], bx = p[b * 2], by = p[b * 2 + 1];
        float dx = bx - ax, dy = by - ay, len = (float) Math.sqrt(dx * dx + dy * dy);
        int far = -1;
        float best = tol;
        for (int i = a + 1; i < b; i++) {
            float px = p[i * 2] - ax, py = p[i * 2 + 1] - ay;
            float d = len < 1e-6f ? (float) Math.sqrt(px * px + py * py) : Math.abs(px * dy - py * dx) / len;
            if (d > best) { best = d; far = i; }
        }
        if (far < 0) return;
        keep[far] = true;
        dp(p, a, far, tol, keep);
        dp(p, far, b, tol, keep);
    }

    // ---------- picture helpers ----------
    /** A light 5 x 5 blur, done as two box passes. */
    static float[] blur(float[] v, int w, int h) {
        float[] t = new float[v.length], o = new float[v.length];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                float s = 0;
                int n = 0;
                for (int k = -2; k <= 2; k++) { int xx = x + k; if (xx >= 0 && xx < w) { s += v[y * w + xx]; n++; } }
                t[y * w + x] = s / n;
            }
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                float s = 0;
                int n = 0;
                for (int k = -2; k <= 2; k++) { int yy = y + k; if (yy >= 0 && yy < h) { s += t[yy * w + x]; n++; } }
                o[y * w + x] = s / n;
            }
        return o;
    }

    private static float[] lab(int c) {
        float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        float l = .299f * r + .587f * g + .114f * b;
        return new float[]{l * 100, (r - g) * 60, (r + g - 2 * b) * 30};
    }

    /** Groups the pixels into a few colours (k-means with a fixed start, so the result never changes). */
    static int[] cluster(float[][] px, boolean[] solid, int k) {
        int n = px.length;
        int[] label = new int[n];
        java.util.Arrays.fill(label, -1);
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) if (solid[i]) idx.add(i);
        float[][] centre = new float[k][];
        centre[0] = px[idx.get(idx.size() / 2)].clone();
        for (int c = 1; c < k; c++) {                     // farthest-point start
            int far = idx.get(0);
            float best = -1;
            for (int i : idx) {
                float d = Float.MAX_VALUE;
                for (int j = 0; j < c; j++) d = Math.min(d, dist(px[i], centre[j]));
                if (d > best) { best = d; far = i; }
            }
            centre[c] = px[far].clone();
        }
        for (int it = 0; it < 12; it++) {
            float[][] sum = new float[k][3];
            int[] num = new int[k];
            for (int i : idx) {
                int b = 0;
                float best = Float.MAX_VALUE;
                for (int j = 0; j < k; j++) { float d = dist(px[i], centre[j]); if (d < best) { best = d; b = j; } }
                label[i] = b;
                num[b]++;
                for (int q = 0; q < 3; q++) sum[b][q] += px[i][q];
            }
            for (int j = 0; j < k; j++) if (num[j] > 0) for (int q = 0; q < 3; q++) centre[j][q] = sum[j][q] / num[j];
        }
        return label;
    }

    private static float dist(float[] a, float[] b) {
        float s = 0;
        for (int q = 0; q < 3; q++) s += (a[q] - b[q]) * (a[q] - b[q]);
        return s;
    }

    /** Each pixel takes the most common colour group around it, which removes specks. */
    static int[] mode(int[] label, int w, int h) {
        int[] out = label.clone();
        int[] count = new int[64];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                if (label[y * w + x] < 0) continue;
                java.util.Arrays.fill(count, 0);
                int best = label[y * w + x], most = 0;
                for (int dy = -2; dy <= 2; dy++)
                    for (int dx = -2; dx <= 2; dx++) {
                        int xx = x + dx, yy = y + dy;
                        if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                        int l = label[yy * w + xx];
                        if (l < 0 || l >= 64) continue;
                        if (++count[l] > most) { most = count[l]; best = l; }
                    }
                out[y * w + x] = best;
            }
        return out;
    }
}
