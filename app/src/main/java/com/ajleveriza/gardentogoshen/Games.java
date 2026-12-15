package com.ajleveriza.gardentogoshen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Game logic with no Android imports, so it can be tested on a PC. */
public final class Games {
    private Games() {}

    // ---------- maze ----------
    public static final int N = 1, E = 2, S = 4, WEST = 8;
    public static final int[][] STEPS = {{0, -1, N, S}, {1, 0, E, WEST}, {0, 1, S, N}, {-1, 0, WEST, E}};

    /** walls[y * w + x] is a bit set of the walls still standing around that cell. */
    public static int[] maze(int w, int h, long seed) {
        int[] walls = new int[w * h];
        for (int i = 0; i < walls.length; i++) walls[i] = N | E | S | WEST;
        boolean[] seen = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        Random r = new Random(seed);
        seen[0] = true;
        stack[top++] = 0;
        while (top > 0) {
            int cell = stack[top - 1], x = cell % w, y = cell / w;
            int[] open = new int[4];
            int count = 0;
            for (int d = 0; d < 4; d++) {
                int nx = x + STEPS[d][0], ny = y + STEPS[d][1];
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && !seen[ny * w + nx]) open[count++] = d;
            }
            if (count == 0) { top--; continue; }
            int d = open[r.nextInt(count)];
            int next = (y + STEPS[d][1]) * w + x + STEPS[d][0];
            walls[cell] &= ~STEPS[d][2];
            walls[next] &= ~STEPS[d][3];
            seen[next] = true;
            stack[top++] = next;
        }
        return walls;
    }

    public static boolean canMove(int[] walls, int w, int h, int from, int to) {
        if (from < 0 || to < 0 || from >= w * h || to >= w * h) return false;
        int dx = to % w - from % w, dy = to / w - from / w;
        for (int[] s : STEPS) if (s[0] == dx && s[1] == dy) return (walls[from] & s[2]) == 0;
        return false;
    }

    // ---------- word search ----------
    public static final class Grid {
        public final int n;
        public final char[] cells;
        Grid(int n) { this.n = n; this.cells = new char[n * n]; }

        /** The word on the straight line between two cells (either direction), or -1. */
        public int find(int r1, int c1, int r2, int c2, String[] words) {
            int dr = r2 - r1, dc = c2 - c1;
            if (dr != 0 && dc != 0 && Math.abs(dr) != Math.abs(dc)) return -1;
            int len = Math.max(Math.abs(dr), Math.abs(dc)) + 1;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < len; i++) b.append(cells[(r1 + i * Integer.signum(dr)) * n + c1 + i * Integer.signum(dc)]);
            String forward = b.toString(), back = b.reverse().toString();
            for (int i = 0; i < words.length; i++) if (words[i].equals(forward) || words[i].equals(back)) return i;
            return -1;
        }
    }

    /** Words read across, down, or diagonally downward. */
    public static Grid wordSearch(String[] words, long seed) {
        int longest = 0;
        for (String w : words) longest = Math.max(longest, w.length());
        int n = Math.max(words.length > 10 ? 12 : 10, longest);
        int[][] dirs = {{0, 1}, {1, 0}, {1, 1}};
        List<String> order = new ArrayList<>();
        for (String w : words) {
            int i = 0;
            while (i < order.size() && order.get(i).length() >= w.length()) i++;
            order.add(i, w);
        }
        Random r = new Random(seed);
        for (int attempt = 0; attempt < 500; attempt++) {
            Grid g = new Grid(n);
            boolean ok = true;
            for (String word : order) {
                boolean placed = false;
                for (int t = 0; t < 300 && !placed; t++) {
                    int[] d = dirs[r.nextInt(3)];
                    int row = r.nextInt(n - d[0] * (word.length() - 1)), col = r.nextInt(n - d[1] * (word.length() - 1));
                    boolean fits = true;
                    for (int i = 0; i < word.length() && fits; i++) {
                        char at = g.cells[(row + i * d[0]) * n + col + i * d[1]];
                        fits = at == 0 || at == word.charAt(i);
                    }
                    if (!fits) continue;
                    for (int i = 0; i < word.length(); i++) g.cells[(row + i * d[0]) * n + col + i * d[1]] = word.charAt(i);
                    placed = true;
                }
                if (!placed) { ok = false; break; }
            }
            if (!ok) continue;
            for (int i = 0; i < n * n; i++) if (g.cells[i] == 0) g.cells[i] = "ABCDEFGHILMNOPRSTUVWY".charAt(r.nextInt(21));
            return g;
        }
        throw new IllegalStateException("Words do not fit");
    }

    // ---------- colouring ----------
    private static int light(int c) { return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10; }

    private static boolean near(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) < 70;
    }

    /** Fills the area around (x, y) that is enclosed by dark lines. Returns false if a line was tapped. */
    public static boolean floodFill(int[] px, int w, int h, int x, int y, int color) {
        if (x < 0 || y < 0 || x >= w || y >= h) return false;
        int start = px[y * w + x];
        if (light(start) < 110 && near(start, 0xFF33333F) || start == color) return false;
        boolean[] done = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        stack[top++] = y * w + x;
        done[y * w + x] = true;
        while (top > 0) {
            int i = stack[--top], cx = i % w, cy = i / w;
            px[i] = color;
            if (cx > 0 && !done[i - 1] && near(px[i - 1], start)) { done[i - 1] = true; stack[top++] = i - 1; }
            if (cx < w - 1 && !done[i + 1] && near(px[i + 1], start)) { done[i + 1] = true; stack[top++] = i + 1; }
            if (cy > 0 && !done[i - w] && near(px[i - w], start)) { done[i - w] = true; stack[top++] = i - w; }
            if (cy < h - 1 && !done[i + w] && near(px[i + w], start)) { done[i + w] = true; stack[top++] = i + w; }
        }
        // Widen by one pixel into the soft edge of the lines, so no pale fringe is left.
        for (int i = 0; i < w * h; i++) {
            if (done[i]) continue;
            int cx = i % w;
            boolean touches = cx > 0 && done[i - 1] || cx < w - 1 && done[i + 1] || i >= w && done[i - w] || i < w * (h - 1) && done[i + w];
            if (touches && light(px[i]) > 150 && light(start) > 150 && near(start, 0xFFFFFFFF)) px[i] = color;
        }
        return true;
    }

    // ---------- tracing ----------
    private static float[] circle(float cx, float cy, float rx, float ry, int from, int to) {
        int n = Math.max(2, Math.abs(to - from) / 10 + 1);
        float[] p = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(from + (to - from) * i / (double) (n - 1));
            p[i * 2] = cx + (float) Math.cos(a) * rx;
            p[i * 2 + 1] = cy + (float) Math.sin(a) * ry;
        }
        return p;
    }

    private static float[] path(float... p) { return p; }

    /** The dotted outline to trace, as separate strokes in a 100 x 100 box. */
    public static float[][] traceShape(String name) {
        switch (name) {
            case "lion": {
                float[] mane = new float[2 * 25];
                for (int i = 0; i < 25; i++) {
                    double a = Math.PI * 2 * i / 24;
                    float r = i % 2 == 0 ? 42 : 34;
                    mane[i * 2] = 50 + (float) Math.cos(a) * r;
                    mane[i * 2 + 1] = 50 + (float) Math.sin(a) * r;
                }
                return new float[][]{mane, circle(50, 52, 22, 23, 0, 360), path(44, 54, 56, 54, 50, 61, 44, 54), path(40, 68, 50, 61, 60, 68), circle(41, 45, 3, 3, 0, 360), circle(59, 45, 3, 3, 0, 360)};
            }
            case "tree": return new float[][]{circle(50, 38, 32, 30, 0, 360), path(43, 68, 43, 94, 57, 94, 57, 68)};
            case "brick": return new float[][]{path(10, 54, 50, 54, 50, 80, 10, 80, 10, 54), path(50, 54, 90, 54, 90, 80, 50, 80, 50, 54),
                    path(30, 28, 70, 28, 70, 54, 30, 54, 30, 28)};
            case "bush": return new float[][]{circle(30, 64, 20, 20, 0, 360), circle(70, 64, 20, 20, 0, 360), circle(50, 40, 25, 25, 0, 360)};
            case "donkey": return new float[][]{circle(42, 58, 28, 16, 0, 360), circle(76, 38, 12, 14, 0, 360), path(70, 26, 68, 6, 76, 24),
                    path(80, 25, 88, 8, 85, 29), path(26, 70, 24, 92), path(56, 72, 58, 92), path(14, 56, 6, 76)};
            case "fire": return new float[][]{path(50, 8, 66, 30, 62, 46, 78, 38, 80, 66, 66, 88, 34, 88, 20, 66, 24, 44, 38, 56, 36, 32, 50, 8),
                    path(50, 52, 62, 70, 56, 82, 44, 82, 38, 70, 50, 52)};
            case "heart": return new float[][]{path(50, 90, 14, 55, 10, 36, 18, 20, 32, 16, 44, 22, 50, 34, 56, 22, 68, 16, 82, 20, 90, 36, 86, 55, 50, 90)};
            case "star": return new float[][]{path(50, 8, 61, 37, 92, 38, 68, 58, 76, 89, 50, 71, 24, 89, 32, 58, 8, 38, 39, 37, 50, 8)};
            case "snake": return new float[][]{path(8, 66, 16, 54, 26, 54, 38, 70, 50, 72, 62, 56, 70, 40, 76, 30), circle(82, 26, 10, 8, 0, 360), path(92, 26, 98, 24)};
            case "sword": return new float[][]{path(44, 66, 44, 22, 50, 8, 56, 22, 56, 66), path(30, 66, 70, 66, 70, 74, 30, 74, 30, 66), path(45, 74, 45, 92, 55, 92, 55, 74)};
            case "sheep": return new float[][]{circle(46, 50, 30, 22, 0, 360), circle(78, 40, 12, 14, 0, 360), path(30, 70, 30, 88), path(42, 72, 42, 88), path(54, 72, 54, 88), path(66, 68, 66, 88)};
            case "harp": return new float[][]{path(22, 14, 24, 92), path(22, 14, 40, 24, 60, 24, 82, 12), path(82, 12, 54, 72, 24, 92), path(38, 25, 38, 74), path(52, 26, 52, 64)};
            case "scroll": return new float[][]{path(20, 24, 80, 24, 80, 76, 20, 76, 20, 24), circle(15, 50, 7, 30, 0, 360), circle(85, 50, 7, 30, 0, 360), path(32, 40, 68, 40), path(32, 52, 68, 52), path(32, 64, 68, 64)};
            case "baby": return new float[][]{circle(50, 28, 18, 18, 0, 360), circle(50, 64, 26, 28, 0, 360), path(28, 54, 50, 72, 72, 54)};
            case "ark": return new float[][]{path(6, 56, 94, 56, 80, 80, 20, 80, 6, 56), path(24, 56, 24, 38, 76, 38, 76, 56), path(18, 40, 32, 24, 68, 24, 82, 40), path(44, 56, 44, 44, 56, 44, 56, 56)};
            case "dove": return new float[][]{circle(46, 58, 28, 17, 0, 360), circle(74, 40, 12, 12, 0, 360), path(85, 37, 96, 41, 85, 45), path(32, 52, 40, 20, 62, 46), path(20, 55, 6, 46, 8, 70, 20, 62)};
            case "altar": return new float[][]{path(12, 90, 88, 90, 80, 70, 20, 70, 12, 90), path(24, 70, 30, 54, 70, 54, 76, 70), path(36, 54, 34, 34, 44, 42, 50, 14, 58, 36, 66, 30, 64, 54)};
            case "rainbow": return new float[][]{circle(50, 72, 44, 44, 180, 360), circle(50, 72, 34, 34, 180, 360), circle(50, 72, 24, 24, 180, 360)};
            case "grapes": return new float[][]{circle(34, 40, 12, 12, 0, 360), circle(56, 40, 12, 12, 0, 360), circle(45, 60, 12, 12, 0, 360), circle(67, 58, 10, 10, 0, 360), circle(55, 80, 11, 11, 0, 360), path(48, 28, 50, 8), path(50, 16, 66, 8, 74, 18, 60, 24, 50, 16)};
            case "house": return new float[][]{path(18, 46, 18, 90, 82, 90, 82, 46), path(8, 50, 50, 12, 92, 50), path(42, 90, 42, 64, 58, 64, 58, 90)};
            case "camel": return new float[][]{path(16, 60, 22, 46, 32, 42, 42, 26, 52, 42, 64, 46, 68, 40, 70, 20, 78, 16, 92, 20, 90, 28, 80, 30, 78, 52, 68, 62, 16, 60), path(24, 62, 24, 90), path(34, 62, 34, 90), path(56, 62, 56, 90), path(66, 62, 66, 90)};
            case "tower": return new float[][]{path(10, 92, 90, 92, 90, 74, 10, 74, 10, 92), path(20, 74, 20, 56, 80, 56, 80, 74), path(30, 56, 30, 38, 70, 38, 70, 56), path(40, 38, 40, 20, 60, 20, 60, 38)};
            case "ladder": return new float[][]{path(20, 92, 36, 8), path(80, 92, 64, 8), path(23, 76, 77, 76), path(26, 60, 74, 60), path(29, 44, 71, 44), path(32, 28, 68, 28)};
            case "well": return new float[][]{path(20, 52, 80, 52, 76, 90, 24, 90, 20, 52), path(28, 52, 28, 26), path(72, 52, 72, 26), path(14, 30, 50, 10, 86, 30, 14, 30)};
            case "cup": return new float[][]{path(20, 16, 80, 16, 70, 50, 50, 60, 30, 50, 20, 16), path(50, 60, 50, 82), path(28, 90, 72, 90, 50, 82, 28, 90)};
            case "crown": return new float[][]{path(14, 74, 14, 28, 34, 48, 50, 18, 66, 48, 86, 28, 86, 74, 14, 74), circle(50, 60, 6, 6, 0, 360)};
            case "bread": return new float[][]{circle(50, 54, 40, 24, 0, 360), path(28, 60, 38, 42), path(46, 60, 56, 42), path(64, 60, 74, 42)};
            case "sack": return new float[][]{circle(50, 64, 30, 26, 0, 360), path(40, 40, 32, 16, 50, 24, 68, 16, 60, 40), path(38, 40, 62, 40)};
            case "coin": return new float[][]{circle(50, 50, 40, 40, 0, 360), circle(50, 50, 26, 26, 0, 360)};
            case "fish": return new float[][]{circle(56, 50, 34, 22, 0, 360), path(22, 50, 6, 32, 6, 68, 22, 50), circle(72, 43, 4, 4, 0, 360)};
            case "lamp": return new float[][]{circle(42, 64, 30, 16, 0, 360), path(68, 56, 90, 54, 90, 66, 68, 72), path(84, 46, 80, 34, 88, 18, 94, 36, 84, 46), path(14, 58, 6, 66, 10, 76, 20, 74)};
            default: throw new IllegalArgumentException("No trace shape for " + name);
        }
    }

    /** Evenly spaced points along every stroke, as x,y pairs. */
    public static float[] samples(float[][] shape, float step) {
        List<float[]> out = new ArrayList<>();
        for (float[] s : shape) {
            out.add(new float[]{s[0], s[1]});
            for (int i = 0; i + 3 < s.length; i += 2) {
                float dx = s[i + 2] - s[i], dy = s[i + 3] - s[i + 1];
                int n = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy) / step));
                for (int k = 1; k <= n; k++) out.add(new float[]{s[i] + dx * k / n, s[i + 1] + dy * k / n});
            }
        }
        float[] p = new float[out.size() * 2];
        for (int i = 0; i < out.size(); i++) { p[i * 2] = out.get(i)[0]; p[i * 2 + 1] = out.get(i)[1]; }
        return p;
    }

    /** Marks samples within reach of the line from a to b, and returns how many are marked in total. */
    public static int cover(float[] samples, boolean[] hit, float ax, float ay, float bx, float by, float reach) {
        float dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy;
        int total = 0;
        for (int i = 0; i < hit.length; i++) {
            if (!hit[i]) {
                float px = samples[i * 2], py = samples[i * 2 + 1];
                float t = len == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / len));
                float ex = px - ax - t * dx, ey = py - ay - t * dy;
                hit[i] = ex * ex + ey * ey <= reach * reach;
            }
            if (hit[i]) total++;
        }
        return total;
    }

    // ---------- jigsaw, verse scramble and story order ----------
    /** The numbers 0..n-1 mixed up, never left already solved. */
    public static int[] mixed(int n, java.util.Random random) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        while (n > 1 && inOrder(a)) {
            for (int i = n - 1; i > 0; i--) {
                int j = random.nextInt(i + 1), t = a[i];
                a[i] = a[j];
                a[j] = t;
            }
        }
        return a;
    }

    public static boolean inOrder(int[] a) {
        for (int i = 0; i < a.length; i++) if (a[i] != i) return false;
        return true;
    }

    /** A verse cut into at most {@code max} word groups, so long verses stay manageable. */
    public static String[] chunks(String verse, int max) {
        String[] words = verse.trim().split("\\s+");
        int each = (words.length + max - 1) / max;
        String[] out = new String[(words.length + each - 1) / each];
        for (int i = 0; i < words.length; i++) out[i / each] = i % each == 0 ? words[i] : out[i / each] + " " + words[i];
        return out;
    }

    /** Sentences of a story page. A quotation is never cut in the middle. */
    public static java.util.List<String> sentences(String text) {
        java.util.List<String> out = new java.util.ArrayList<>();
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '“') quoted = true;
            else if (c == '”') quoted = false;
            boolean stop = !quoted && (".!?".indexOf(c) >= 0 || c == '”' && i > 0 && ".!?".indexOf(text.charAt(i - 1)) >= 0);
            if (stop && (i + 1 == text.length() || text.charAt(i + 1) == ' ')) {
                out.add(text.substring(start, i + 1).trim());
                start = i + 1;
            }
        }
        if (start < text.length() && !text.substring(start).trim().isEmpty()) out.add(text.substring(start).trim());
        return out;
    }

    /** {@code count} positions spread evenly over {@code total}, first and last included. */
    public static int[] spread(int total, int count) {
        int n = Math.min(total, count);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = n == 1 ? 0 : Math.round(i * (total - 1) / (float) (n - 1));
        return out;
    }
}
