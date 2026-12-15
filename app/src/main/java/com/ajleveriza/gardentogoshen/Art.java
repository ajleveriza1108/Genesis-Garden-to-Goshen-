package com.ajleveriza.gardentogoshen;

/**
 * Original storybook artwork built from simple shapes. A scene is a text such as
 * "day; ground; tree 14 46 12": kind, x, y, size on a 100 x 75 page. The same scene
 * can be painted in colour or as an outline for colouring.
 * God is never drawn; His presence is shown only as rays of light.
 */
public final class Art {
    public static final float W = 100, H = 75;
    private static final int LINE = 0xFF33333F;

    private final Pen pen;
    private final boolean outline;
    private String bg = "day";

    private Art(Pen pen, boolean outline) {
        this.pen = pen;
        this.outline = outline;
    }

    public static void scene(Pen pen, String spec, boolean outline) {
        Art a = new Art(pen, outline);
        for (String part : spec.split(";")) {
            String[] t = part.trim().split("\\s+");
            if (t.length == 0 || t[0].length() == 0) continue;
            float[] n = {50, 50, 10};
            int used = 0;
            StringBuilder words = new StringBuilder();
            for (int i = 1; i < t.length; i++) {
                if (used < 3 && t[i].matches("-?\\d+(\\.\\d+)?")) n[used++] = Float.parseFloat(t[i]);
                else words.append(t[i]).append(' ');
            }
            a.draw(t[0], n[0], n[1], n[2], words.toString().trim());
        }
    }

    /** A single picture in a 100 x 100 box, used by the games, stickers and journal. */
    public static void icon(Pen pen, String name, boolean outline) {
        Art a = new Art(pen, outline);
        switch (name) {
            case "rays": a.rays(50, 6, 88); a.sun(50, 12, 8); break;
            case "cloud": a.cloud(50, 52, 40); break;
            case "tree": a.tree(50, 38, 32, 90); break;
            case "star": a.star(50, 52, 42); break;
            case "fish": a.fish(48, 50, 36); break;
            case "lion": a.lion(50, 48, 36); break;
            case "sun": a.sun(50, 50, 26); break;
            case "fruit": a.fruit(50, 55, 30); break;
            case "river": a.ribbon(0xFF4FB3E8, new float[]{66, 8, 38, 30, 62, 52, 36, 72, 46, 94}, 10, 34); break;
            case "moon": a.moon(50, 50, 36); break;
            case "heart": a.heart(50, 50, 40); break;
            case "bird": a.bird(48, 52, 34, 0xFF3E8FD8); break;
            case "snake": a.snake(50, 55, 42); break;
            case "leaf": a.leaf(50, 50, 40, 0xFF4FA64F); break;
            case "thorn": a.thorn(50, 52, 42); break;
            case "wheat": a.wheat(50, 52, 40); break;
            case "coat": a.coat(50, 50, 38); break;
            case "sword": a.sword(50, 50, 42); break;
            case "woman": a.person("woman", 50, 50, 44, "rose"); break;
            case "man": a.person("man", 50, 50, 44, "blue"); break;
            case "oldman": a.person("oldman", 50, 50, 44, "brown"); break;
            case "angry": a.face(50, 50, 40, true); break;
            case "altar": a.altar(50, 56, 40); break;
            case "house": a.house(50, 55, 36); break;
            case "harp": a.harp(50, 52, 38); break;
            case "tent": a.tent(50, 55, 44); break;
            case "baby": a.baby(50, 52, 38); break;
            case "scroll": a.scroll(50, 50, 72); break;
            case "path": a.ribbon(0xFFE3C48C, new float[]{70, 10, 54, 28, 40, 48, 58, 68, 44, 94}, 8, 40); break;
            case "hoe": a.hoe(50, 50, 40); break;
            case "ark": a.ark(50, 52, 92); break;
            case "hammer": a.hammer(50, 50, 40); break;
            case "sheep": a.sheep(50, 48, 34); break;
            case "log": a.log(50, 52, 70); break;
            case "door": a.door(50, 50, 40); break;
            case "rain": a.cloud(50, 28, 34); a.drops(16, 46, 84, 92, 12); break;
            case "sea": a.sea(48); break;
            case "raven": a.bird(48, 52, 34, 0xFF2E2E38); break;
            case "dove": a.bird(48, 52, 34, 0xFFFFFFFF); a.leaf(84, 40, 10, 0xFF4FA64F); break;
            case "mountain": a.mountain(50, 62, 88); break;
            case "rainbow": a.rainbow(50, 72, 46); break;
            case "grapes": a.grapes(50, 46, 34); break;
            case "cloth": a.cloth(50, 50, 40); break;
            case "blade": a.blade(50, 50, 42); break;
            case "manycoat": a.manycoat(50, 50, 38); break;
            case "bow": a.bow(50, 50, 40); break;
            case "brick": a.brick(30, 66, 38); a.brick(70, 66, 38); a.brick(50, 46, 38); break;
            case "tower": a.tower(50, 50, 72); break;
            case "camel": a.camel(50, 50, 34); break;
            case "ladder": a.ladder(50, 52, 40); break;
            case "well": a.well(50, 52, 40); break;
            case "cup": a.cup(50, 52, 40); break;
            case "crown": a.crown(50, 52, 40); break;
            case "bread": a.bread(50, 52, 40); break;
            case "sack": a.sack(50, 52, 40); break;
            case "barn": a.barn(50, 52, 40); break;
            case "bars": a.bars(50, 50, 36); break;
            case "bed": a.bed(50, 56, 44); break;
            case "block": a.block(48, 56, 36); break;
            case "boat": a.boat(50, 70, 42); break;
            case "bowl": a.bowl(50, 52, 56); break;
            case "broom": a.broom(44, 50, 44); break;
            case "chest": a.chest(50, 52, 42, true); break;
            case "coin": a.coin(50, 50, 36); break;
            case "cow": a.cow(42, 48, 40, .52f); break;
            case "donkey": a.donkey(44, 50, 36); break;
            case "fallen": a.fallen(50, 62, 36); break;
            case "figtree": a.figTree(50, 38, 32); break;
            case "fire": a.fire(50, 52, 44); break;
            case "gate": a.gate(50, 48, 46); break;
            case "goat": a.goat(44, 50, 36); break;
            case "grass": a.grass(50, 50, 40); break;
            case "jar": a.jar(50, 52, 48); break;
            case "lamp": a.lamp(44, 56, 40, true); break;
            case "net": a.net(50, 52, 44); break;
            case "pearl": a.pearl(50, 54, 44); break;
            case "pig": a.pig(42, 48, 38); break;
            case "rock": a.rock(50, 56, 44); break;
            case "seeds": a.seeds(50, 50, 44); break;
            case "table": a.table(50, 52, 86, 30); a.bread(36, 42, 20); a.cup(68, 36, 16); break;
            case "tare": a.tare(50, 56, 40); break;
            case "temple": a.temple(50, 50, 46); break;
            case "vine": a.vine(50, 48, 48); break;
            case "wall": a.wall(50, 56, 84); break;
            case "bush": a.bush(50, 56, 44); break;
            case "sceptre": a.sceptre(50, 50, 40); break;
            default: throw new IllegalArgumentException("No picture for " + name);
        }
    }

    private void draw(String k, float x, float y, float s, String words) {
        switch (k) {
            case "day": case "dawn": case "dusk": case "dark": case "split": case "desert": background(k); break;
            case "ground": ground(); break;
            case "hill": hill(x, y, s); break;
            case "sea": sea(y); break;
            case "river": river(); break;
            case "path": path(); break;
            case "rays": rays(x, y, s); break;
            case "cloud": cloud(x, y, s); break;
            case "tree": tree(x, y, s, Math.max(y + s * 1.25f, 63)); break;
            case "fruittree": fruitTree(x, y, s); break;
            case "bush": bush(x, y, s); break;
            case "flower": flower(x, y, s); break;
            case "grass": grass(x, y, s); break;
            case "sun": sun(x, y, s); break;
            case "moon": moon(x, y, s); break;
            case "star": star(x, y, s); break;
            case "bird": bird(x, y, s, 0xFF3E8FD8); break;
            case "dove": bird(x, y, s, 0xFFFFFFFF); break;
            case "raven": bird(x, y, s, 0xFF2E2E38); break;
            case "fish": fish(x, y, s); break;
            case "giraffe": giraffe(x, y, s); break;
            case "lion": lion(x, y, s); break;
            case "sheep": sheep(x, y, s); break;
            case "camel": camel(x, y, s); break;
            case "man": case "woman": case "oldman": person(k, x, y, s, words); break;
            case "sleeper": sleeper(x, y, s, 0xFF4A3426, true); break;
            case "oldsleeper": sleeper(x, y, s, 0xFFDADADA, true); break;
            case "oldrest": sleeper(x, y, s, 0xFFDADADA, false); break;
            case "blade": blade(x, y, s); break;
            case "manycoat": manycoat(x, y, s); break;
            case "bars": bars(x, y, s); break;
            case "heart": heart(x, y, s); break;
            case "snake": snake(x, y, s); break;
            case "fruit": fruit(x, y, s); break;
            case "leaf": leaf(x, y, s, 0xFF4FA64F); break;
            case "rock": rock(x, y, s); break;
            case "ladder": ladder(x, y, s); break;
            case "well": well(x, y, s); break;
            case "cup": cup(x, y, s); break;
            case "crown": crown(x, y, s); break;
            case "bread": bread(x, y, s); break;
            case "sack": sack(x, y, s); break;
            case "cow": cow(x, y, s, .52f); break;
            case "thincow": cow(x, y, s, .28f); break;
            case "hoe": hoe(x, y, s); break;
            case "thorn": thorn(x, y, s); break;
            case "wheat": wheat(x, y, s); break;
            case "sword": sword(x, y, s); break;
            case "altar": altar(x, y, s); break;
            case "fire": fire(x, y, s); break;
            case "house": house(x, y, s); break;
            case "sign": sign(x, y, words); break;
            case "tent": tent(x, y, s); break;
            case "harp": harp(x, y, s); break;
            case "hammer": hammer(x, y, s); break;
            case "baby": baby(x, y, s); break;
            case "scroll": scroll(x, y, s); break;
            case "log": log(x, y, s); break;
            case "ark": ark(x, y, s); break;
            case "arkframe": arkFrame(x, y, s); break;
            case "mountain": mountain(x, y, s); break;
            case "rain": drops(4, 16, 96, 56, 34); break;
            case "rainbow": rainbow(x, y, s); break;
            case "grapes": grapes(x, y, s); break;
            case "cloth": cloth(x, y, s); break;
            case "brick": brick(x, y, s); break;
            case "tower": tower(x, y, s); break;
            case "room": room(); break;
            case "wall": wall(x, y, s); break;
            case "barn": barn(x, y, s); break;
            case "temple": temple(x, y, s); break;
            case "gate": gate(x, y, s); break;
            case "table": table(x, y, s, Math.min(s * .3f, 8)); break;
            case "bed": bed(x, y, s); break;
            case "lying": lying(x, y, s, words.contains("hurt")); break;
            case "coin": coin(x, y, s); break;
            case "lamp": lamp(x, y, s, !words.contains("out")); break;
            case "pearl": pearl(x, y, s); break;
            case "chest": chest(x, y, s, words.contains("open")); break;
            case "jar": jar(x, y, s); break;
            case "bowl": bowl(x, y, s, words.contains("red") ? 0xFFC0492F : 0xFFF6E2BC); break;
            case "broom": broom(x, y, s); break;
            case "net": net(x, y, s); break;
            case "boat": boat(x, y, s); break;
            case "block": block(x, y, s); break;
            case "fallen": fallen(x, y, s); break;
            case "vine": vine(x, y, s); break;
            case "figtree": figTree(x, y, s); break;
            case "seeds": seeds(x, y, s); break;
            case "tare": tare(x, y, s); break;
            case "pig": pig(x, y, s); break;
            case "goat": goat(x, y, s); break;
            case "donkey": donkey(x, y, s); break;
            case "horse": horse(x, y, s); break;
            case "wagon": wagon(x, y, s); break;
            case "chariot": chariot(x, y, s); break;
            case "pillar": pillar(x, y, s); break;
            case "sceptre": sceptre(x, y, s); break;
            case "sevenears": sevenEars(x, y, s, false); break;
            case "seventhin": sevenEars(x, y, s, true); break;
            default: throw new IllegalArgumentException("Unknown art: " + k);
        }
    }

    // ---------- basic shapes ----------
    private static int darker(int c) {
        int r = (c >> 16 & 255) * 7 / 10, g = (c >> 8 & 255) * 7 / 10, b = (c & 255) * 7 / 10;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private void poly(int color, float... p) {
        if (outline) pen.poly(p, 0xFFFFFFFF, LINE, 0.55f);
        else pen.poly(p, color, darker(color), 0.3f);
    }

    /** A colour patch with no edge in colour mode. */
    private void flat(int color, float... p) {
        if (outline) pen.poly(p, 0xFFFFFFFF, LINE, 0.55f);
        else pen.poly(p, color, 0, 0);
    }

    private void line(int color, float w, float... p) {
        pen.line(p, outline ? LINE : color, outline ? Math.min(w, 0.8f) : w);
    }

    private static float[] oval(float cx, float cy, float rx, float ry) {
        float[] p = new float[72];
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            p[i * 2] = cx + (float) (Math.cos(a) * rx);
            p[i * 2 + 1] = cy + (float) (Math.sin(a) * ry);
        }
        return p;
    }

    private void dot(int color, float cx, float cy, float rx, float ry) { poly(color, oval(cx, cy, rx, ry)); }

    private void ink(float cx, float cy, float r) { pen.poly(oval(cx, cy, r, r), LINE, 0, 0); }

    private void box(int color, float x1, float y1, float x2, float y2) { poly(color, x1, y1, x2, y1, x2, y2, x1, y2); }

    /** A band that follows a centre line, tapering from w0 to w1. Used for snakes, rivers and tails. */
    private void ribbon(int color, float[] c, float w0, float w1) {
        int n = c.length / 2;
        float[] p = new float[n * 4];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float dx = c[b * 2] - c[a * 2], dy = c[b * 2 + 1] - c[a * 2 + 1];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len == 0) len = 1;
            float w = (w0 + (w1 - w0) * i / Math.max(1, n - 1)) / 2;
            float ox = -dy / len * w, oy = dx / len * w;
            p[i * 2] = c[i * 2] + ox;
            p[i * 2 + 1] = c[i * 2 + 1] + oy;
            int j = n * 2 - 1 - i;
            p[j * 2] = c[i * 2] - ox;
            p[j * 2 + 1] = c[i * 2 + 1] - oy;
        }
        poly(color, p);
    }

    // ---------- backgrounds and land ----------
    private void background(String k) {
        bg = k;
        if (outline) { pen.poly(new float[]{0, 0, W, 0, W, H, 0, H}, 0xFFFFFFFF, 0, 0); if (k.equals("split")) line(LINE, 0.6f, 50, 0, 50, 75); return; }
        switch (k) {
            case "day": flat(0xFFBFE6FF, 0, 0, W, 0, W, H, 0, H); break;
            case "dawn": flat(0xFFFFD9A8, 0, 0, W, 0, W, H, 0, H); flat(0xFFFFEBC6, 0, 26, W, 26, W, H, 0, H); break;
            case "dusk": flat(0xFF9C8FD0, 0, 0, W, 0, W, H, 0, H); flat(0xFFC9A9D6, 0, 34, W, 34, W, H, 0, H); break;
            case "dark": flat(0xFF2B3566, 0, 0, W, 0, W, H, 0, H); break;
            case "split": flat(0xFF1F2A56, 0, 0, 50, 0, 50, H, 0, H); flat(0xFFBFE6FF, 50, 0, W, 0, W, H, 50, H); break;
            default: flat(0xFFFFE6B5, 0, 0, W, 0, W, H, 0, H);
        }
    }

    private void ground() {
        int c = bg.equals("desert") ? 0xFFE8C27A : bg.equals("dark") || bg.equals("dusk") ? 0xFF5E9460 : 0xFF86CC6A;
        poly(c, -1, 62, 15, 59.5f, 35, 61.5f, 55, 59.5f, 78, 62, 101, 60, 101, 76, -1, 76);
    }

    private void hill(float x, float y, float w) {
        float[] p = new float[2 * 22];
        for (int i = 0; i <= 19; i++) {
            double a = Math.PI + Math.PI * i / 19;
            p[i * 2] = x + (float) Math.cos(a) * w / 2;
            p[i * 2 + 1] = y + 12 + (float) Math.sin(a) * 14;
        }
        p[40] = x + w / 2; p[41] = 76; p[42] = x - w / 2; p[43] = 76;
        poly(0xFF75BF62, p);
    }

    private void sea(float y) {
        float[] p = new float[2 * 23];
        for (int i = 0; i <= 20; i++) { p[i * 2] = -2 + i * 5.2f; p[i * 2 + 1] = y + (i % 2 == 0 ? 0 : 2.2f); }
        float bottom = y > 70 ? 100 : Math.max(76, y + 30);
        p[42] = 102; p[43] = bottom; p[44] = -2; p[45] = bottom;
        poly(0xFF3F9BE0, p);
    }

    private void river() { ribbon(0xFF4FB3E8, new float[]{58, 60, 50, 64, 46, 68, 50, 72, 46, 77}, 3, 14); }

    private void path() { ribbon(0xFFE3C48C, new float[]{64, 60, 58, 63, 48, 66, 42, 70, 36, 77}, 3, 16); }

    private void mountain(float x, float y, float w) {
        float top = y - w * 0.3f, base = 76;
        poly(0xFF9A8C7A, x - w / 2, base, x - w * 0.12f, top, x + w * 0.02f, top + w * 0.08f, x + w * 0.14f, top - 1, x + w / 2, base);
    }

    private void rock(float x, float y, float s) {
        poly(0xFFA7A3A0, x - s, y + s * .5f, x - s * .6f, y - s * .2f, x - s * .1f, y - s * .5f, x + s * .6f, y - s * .25f, x + s, y + s * .5f);
    }

    // ---------- sky ----------
    private void rays(float x, float y, float len) {
        for (int i = -3; i <= 3; i++) {
            float a = i * 0.27f, b = a + 0.11f;
            float[] p = {x, y, x + (float) Math.sin(a) * len, y + (float) Math.cos(a) * len, x + (float) Math.sin(b) * len, y + (float) Math.cos(b) * len};
            if (outline) pen.poly(p, 0xFFFFFFFF, LINE, 0.35f);
            else pen.poly(p, 0x88FFF2A6, 0, 0);
        }
    }

    private void cloud(float x, float y, float s) {
        int c = bg.equals("dark") ? 0xFF8D93B3 : 0xFFFFFFFF;
        float[] p = new float[80];
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            double bump = 1 + 0.16 * Math.abs(Math.sin(a * 3.5));
            p[i * 2] = x + (float) (Math.cos(a) * s * bump * 0.9);
            p[i * 2 + 1] = y + (float) (Math.sin(a) * s * 0.42 * bump * (Math.sin(a) > 0 ? 0.6 : 1));
        }
        poly(c, p);
    }

    private void sun(float x, float y, float r) {
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            poly(0xFFFFB92E, x + (float) Math.cos(a - .17) * r * 1.15f, y + (float) Math.sin(a - .17) * r * 1.15f,
                    x + (float) Math.cos(a) * r * 1.65f, y + (float) Math.sin(a) * r * 1.65f,
                    x + (float) Math.cos(a + .17) * r * 1.15f, y + (float) Math.sin(a + .17) * r * 1.15f);
        }
        dot(0xFFFFD43B, x, y, r, r);
    }

    private void moon(float x, float y, float r) {
        float[] p = new float[44 * 2];
        for (int i = 0; i < 22; i++) {
            double a = Math.PI * (0.5 + i / 21.0);
            p[i * 2] = x + (float) Math.cos(a) * r;
            p[i * 2 + 1] = y + (float) Math.sin(a) * r;
        }
        for (int i = 0; i < 22; i++) {
            double a = Math.PI * (1.5 - i / 21.0);
            p[44 + i * 2] = x + (float) Math.cos(a) * r * 0.45f;
            p[45 + i * 2] = y + (float) Math.sin(a) * r;
        }
        poly(0xFFFFF1B0, p);
    }

    private void star(float x, float y, float r) {
        float[] p = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + Math.PI * i / 5;
            float q = i % 2 == 0 ? r : r * 0.45f;
            p[i * 2] = x + (float) Math.cos(a) * q;
            p[i * 2 + 1] = y + (float) Math.sin(a) * q;
        }
        poly(0xFFFFD84D, p);
    }

    private void drops(float x1, float y1, float x2, float y2, int n) {
        for (int i = 0; i < n; i++) {
            float x = x1 + (x2 - x1) * ((i * 37) % n) / n, y = y1 + (y2 - y1) * ((i * 11) % n) / n;
            line(0xFF4FA8E8, 1.3f, x, y, x - 1.8f, y + 5f);
        }
    }

    private void rainbow(float x, float y, float r) {
        int[] c = {0xFFE5484D, 0xFFFF9D42, 0xFFFFD84D, 0xFF5BBF6A, 0xFF4FB3E8, 0xFF8B6FD6};
        float w = r * 0.065f;
        for (int k = 0; k < 6; k++) {
            float out = r - k * w, in = out - w;
            float[] p = new float[4 * 31];
            for (int i = 0; i <= 30; i++) {
                double a = Math.PI + Math.PI * i / 30;
                p[i * 2] = x + (float) Math.cos(a) * out;
                p[i * 2 + 1] = y + (float) Math.sin(a) * out;
                p[(61 - i) * 2] = x + (float) Math.cos(a) * in;
                p[(61 - i) * 2 + 1] = y + (float) Math.sin(a) * in;
            }
            poly(c[k], p);
        }
    }

    // ---------- plants ----------
    private void tree(float x, float y, float s, float base) {
        box(0xFF96633A, x - s * .13f, y, x + s * .13f, base);
        dot(0xFF4CA85A, x - s * .45f, y + s * .15f, s * .55f, s * .5f);
        dot(0xFF4CA85A, x + s * .45f, y + s * .15f, s * .55f, s * .5f);
        dot(0xFF5DBA66, x, y - s * .25f, s * .68f, s * .62f);
    }

    private void fruitTree(float x, float y, float s) {
        tree(x, y, s, Math.max(y + s * 1.25f, 63));
        float[] f = {-.55f, .2f, -.15f, -.5f, .35f, -.3f, .55f, .25f, .05f, .08f};
        for (int i = 0; i < f.length; i += 2) dot(0xFFF29A38, x + f[i] * s, y + f[i + 1] * s, s * .11f, s * .11f);
    }

    private void bush(float x, float y, float s) {
        dot(0xFF3F9E52, x - s * .45f, y, s * .45f, s * .45f);
        dot(0xFF3F9E52, x + s * .45f, y, s * .45f, s * .45f);
        dot(0xFF4BB05E, x, y - s * .35f, s * .55f, s * .55f);
        dot(0xFF45A757, x, y + s * .12f, s * .72f, s * .36f);
    }

    private void flower(float x, float y, float s) {
        line(0xFF3F9E52, s * .16f, x, y, x, y + s);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5 - Math.PI / 2;
            dot(0xFFFF86A8, x + (float) Math.cos(a) * s * .42f, y + (float) Math.sin(a) * s * .42f, s * .3f, s * .3f);
        }
        dot(0xFFFFD43B, x, y, s * .26f, s * .26f);
    }

    private void grass(float x, float y, float s) {
        for (int i = -2; i <= 2; i++) line(0xFF3F9E52, Math.max(.7f, s * .06f), x + i * s * .2f, y + s * .5f, x + i * s * .42f, y - s * .5f);
    }

    private void leaf(float x, float y, float s, int color) {
        float[] p = new float[2 * 30];
        for (int i = 0; i < 30; i++) {
            double a = Math.PI * 2 * i / 30;
            float u = (float) Math.cos(a) * s, v = (float) (Math.sin(a) * Math.abs(Math.sin(a)) * s * .62);
            p[i * 2] = x + u * .83f + v * .55f;
            p[i * 2 + 1] = y - u * .55f + v * .83f;
        }
        poly(color, p);
        line(darker(color), s * .07f, x - s * .75f, y + s * .5f, x + s * .7f, y - s * .46f);
    }

    private void fruit(float x, float y, float s) {
        line(0xFF7A5230, s * .1f, x, y - s * .7f, x + s * .1f, y - s * 1.15f);
        dot(0xFFF29A38, x, y, s, s * .92f);
        leaf(x + s * .55f, y - s * .98f, s * .42f, 0xFF4FA64F);
    }

    private void wheat(float x, float y, float s) {
        for (int k = -1; k <= 1; k++) {
            float tx = x + k * s * .55f;
            line(0xFFC9972E, s * .09f, x + k * s * .12f, y + s, tx, y - s * .4f);
            for (int i = 0; i < 4; i++) {
                float yy = y - s * .4f - i * s * .16f;
                dot(0xFFF1C453, tx - s * .1f, yy, s * .09f, s * .13f);
                dot(0xFFF1C453, tx + s * .1f, yy, s * .09f, s * .13f);
            }
        }
    }

    private void thorn(float x, float y, float s) {
        float[][] stems = {{x - s, y + s * .7f, x - s * .2f, y - s * .5f, x + s * .5f, y + s * .1f},
                {x - s * .6f, y - s * .2f, x + s * .2f, y + s * .2f, x + s, y - s * .6f},
                {x - s * .1f, y + s * .8f, x + s * .3f, y - s * .1f, x + s * .9f, y + s * .7f}};
        for (float[] c : stems) {
            ribbon(0xFF7C6A46, c, s * .13f, s * .08f);
            for (int i = 0; i < 4; i += 2) {
                float mx = (c[i] + c[i + 2]) / 2, my = (c[i + 1] + c[i + 3]) / 2;
                poly(0xFF5F5034, mx - s * .09f, my, mx, my - s * .28f, mx + s * .09f, my);
            }
        }
    }

    private void grapes(float x, float y, float s) {
        line(0xFF7A5230, s * .14f, x, y - s * 1.1f, x, y - s * .55f);
        leaf(x + s * .55f, y - s * .75f, s * .45f, 0xFF4FA64F);
        float[] g = {-.55f, -.4f, 0, -.45f, .55f, -.4f, -.3f, .05f, .3f, .05f, -.55f, .0f, .55f, .0f, 0, .45f, -.3f, .5f, .3f, .5f, 0, .9f};
        for (int i = 0; i < g.length; i += 2) dot(0xFF8B5BB5, x + g[i] * s, y + g[i + 1] * s, s * .27f, s * .27f);
    }

    // ---------- animals ----------
    private void fish(float x, float y, float s) {
        poly(0xFFFF9D42, x - s * .7f, y, x - s * 1.3f, y - s * .55f, x - s * 1.3f, y + s * .55f);
        dot(0xFFFFB35C, x, y, s * .85f, s * .55f);
        line(0xFFC96A1E, s * .08f, x + s * .2f, y - s * .42f, x + s * .05f, y, x + s * .2f, y + s * .42f);
        ink(x + s * .48f, y - s * .12f, s * .09f);
    }

    private void bird(float x, float y, float s, int color) {
        poly(color, x - s * .7f, y - s * .1f, x - s * 1.4f, y - s * .35f, x - s * 1.3f, y + s * .25f);
        dot(color, x, y, s * .85f, s * .5f);
        dot(color, x + s * .72f, y - s * .38f, s * .38f, s * .36f);
        poly(0xFFFF9D42, x + s * 1.05f, y - s * .48f, x + s * 1.45f, y - s * .34f, x + s * 1.05f, y - s * .22f);
        poly(color, x - s * .45f, y - s * .15f, x - s * .2f, y - s * 1.05f, x + s * .35f, y - s * .1f);
        ink(x + s * .8f, y - s * .44f, Math.max(.35f, s * .07f));
    }

    private void legs(int color, float x, float y, float s, float spread, float len, float w) {
        for (int i = 0; i < 4; i++) {
            float lx = x + (i < 2 ? -spread : spread * .45f) + (i % 2) * spread * .5f;
            box(color, lx - w / 2, y, lx + w / 2, y + len);
        }
    }

    private void giraffe(float x, float y, float s) {
        int c = 0xFFF2B844;
        legs(c, x - s * .1f, y + s * .35f, s, s * .45f, s * .65f, s * .14f);
        poly(c, x + s * .08f, y + s * .2f, x + s * .32f, y - s * .75f, x + s * .56f, y - s * .72f, x + s * .42f, y + s * .25f);
        dot(c, x - s * .05f, y + s * .28f, s * .52f, s * .3f);
        dot(c, x + s * .52f, y - s * .8f, s * .28f, s * .18f);
        line(0xFF8A5A2B, s * .07f, x + s * .38f, y - s * .95f, x + s * .36f, y - s * 1.12f);
        line(0xFF8A5A2B, s * .07f, x + s * .52f, y - s * .96f, x + s * .54f, y - s * 1.13f);
        ink(x + s * .58f, y - s * .84f, s * .04f);
        float[] sp = {-.3f, .22f, 0, .36f, .22f, .18f, .27f, -.1f, .34f, -.42f};
        for (int i = 0; i < sp.length; i += 2) dot(0xFFB5722B, x + sp[i] * s, y + sp[i + 1] * s, s * .085f, s * .085f);
    }

    private void lion(float x, float y, float s) {
        int c = 0xFFF5BE4F;
        ribbon(c, new float[]{x - s * .7f, y + s * .15f, x - s * 1.05f, y, x - s * 1.1f, y - s * .4f}, s * .14f, s * .1f);
        dot(0xFFB5722B, x - s * 1.1f, y - s * .48f, s * .13f, s * .16f);
        legs(c, x - s * .15f, y + s * .35f, s, s * .5f, s * .5f, s * .2f);
        dot(c, x - s * .15f, y + s * .25f, s * .68f, s * .36f);
        float hx = x + s * .48f, hy = y - s * .18f;
        float[] p = new float[64];
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            float q = s * (i % 2 == 0 ? .66f : .54f);
            p[i * 2] = hx + (float) Math.cos(a) * q;
            p[i * 2 + 1] = hy + (float) Math.sin(a) * q;
        }
        poly(0xFFC9761F, p);
        dot(c, hx - s * .26f, hy - s * .34f, s * .12f, s * .12f);
        dot(c, hx + s * .26f, hy - s * .34f, s * .12f, s * .12f);
        dot(c, hx, hy, s * .38f, s * .4f);
        ink(hx - s * .14f, hy - s * .09f, s * .048f);
        ink(hx + s * .14f, hy - s * .09f, s * .048f);
        poly(0xFF7A4A2A, hx - s * .09f, hy + s * .05f, hx + s * .09f, hy + s * .05f, hx, hy + s * .15f);
        line(0xFF7A4A2A, s * .04f, hx - s * .14f, hy + s * .23f, hx, hy + s * .15f, hx + s * .14f, hy + s * .23f);
    }

    private void sheep(float x, float y, float s) {
        legs(0xFF55504E, x - s * .1f, y + s * .35f, s, s * .5f, s * .55f, s * .16f);
        float[] p = new float[72];
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            double b = 1 + .13 * Math.abs(Math.sin(a * 4.5));
            p[i * 2] = x - s * .1f + (float) (Math.cos(a) * s * .8 * b);
            p[i * 2 + 1] = y + s * .1f + (float) (Math.sin(a) * s * .52 * b);
        }
        poly(0xFFFFFDF6, p);
        dot(0xFF6B6260, x + s * .72f, y - s * .22f, s * .3f, s * .34f);
        dot(0xFF6B6260, x + s * .46f, y - s * .34f, s * .2f, s * .1f);
        ink(x + s * .8f, y - s * .3f, s * .055f);
    }

    private void camel(float x, float y, float s) {
        int c = 0xFFD39A55;
        legs(c, x - s * .1f, y + s * .2f, s, s * .5f, s * .75f, s * .13f);
        dot(c, x - s * .15f, y - s * .08f, s * .38f, s * .34f);
        dot(c, x - s * .12f, y + s * .18f, s * .7f, s * .33f);
        ribbon(c, new float[]{x + s * .42f, y + s * .15f, x + s * .72f, y - s * .05f, x + s * .72f, y - s * .5f}, s * .28f, s * .2f);
        dot(c, x + s * .86f, y - s * .56f, s * .27f, s * .17f);
        ink(x + s * .88f, y - s * .62f, s * .045f);
    }

    private void snake(float x, float y, float s) {
        float[] c = new float[2 * 20];
        for (int i = 0; i < 20; i++) {
            float t = i / 19f;
            c[i * 2] = x - s + t * s * 1.7f;
            c[i * 2 + 1] = y + (float) Math.sin(t * Math.PI * 3) * s * .22f - (t > .75f ? (t - .75f) * s * 1.6f : 0);
        }
        ribbon(0xFF7FA83B, c, s * .08f, s * .24f);
        float hx = c[38] + s * .08f, hy = c[39] - s * .03f;
        line(0xFFD9483B, s * .045f, hx + s * .15f, hy, hx + s * .34f, hy - s * .02f);
        dot(0xFF8FBB45, hx, hy, s * .2f, s * .15f);
        ink(hx + s * .04f, hy - s * .05f, s * .035f);
    }

    // ---------- people ----------
    private void face(float x, float y, float r, boolean angry) { face(x, y, r, angry, false); }

    private void face(float x, float y, float r, boolean angry, boolean sad) {
        dot(0xFFF0C091, x, y, r, r);
        ink(x - r * .34f, y - r * .08f, r * .1f);
        ink(x + r * .34f, y - r * .08f, r * .1f);
        float w = Math.max(.3f, r * .09f);
        if (angry) {
            line(LINE, w, x - r * .58f, y - r * .46f, x - r * .14f, y - r * .24f);
            line(LINE, w, x + r * .58f, y - r * .46f, x + r * .14f, y - r * .24f);
            line(0xFF9A4A3A, w, x - r * .34f, y + r * .54f, x, y + r * .36f, x + r * .34f, y + r * .54f);
        } else if (sad) {
            line(LINE, w, x - r * .56f, y - r * .26f, x - r * .16f, y - r * .44f);
            line(LINE, w, x + r * .56f, y - r * .26f, x + r * .16f, y - r * .44f);
            line(0xFF9A4A3A, w, x - r * .32f, y + r * .52f, x, y + r * .38f, x + r * .32f, y + r * .52f);
        } else {
            line(0xFF9A4A3A, w, x - r * .34f, y + r * .34f, x - r * .14f, y + r * .5f, x + r * .14f, y + r * .5f, x + r * .34f, y + r * .34f);
        }
    }

    private void person(String kind, float x, float y, float s, String mods) {
        boolean woman = kind.equals("woman"), old = kind.equals("oldman"), angry = mods.contains("angry");
        boolean leaves = mods.contains("leaves"), skins = mods.contains("skins");
        int hair = old ? 0xFFDADADA : woman ? 0xFF5B3A26 : 0xFF4A3426;
        int skin = 0xFFF0C091;
        float hr = s * .24f, hy = y - s * .66f;
        if (woman) poly(hair, x - hr * 1.25f, hy - hr * .3f, x - hr * .7f, hy - hr * 1.2f, x + hr * .7f, hy - hr * 1.2f, x + hr * 1.25f, hy - hr * .3f,
                x + hr * 1.45f, hy + hr * 2.1f, x - hr * 1.45f, hy + hr * 2.1f);
        boolean egypt = mods.contains("egypt");
        if (egypt) {
            poly(0xFFF2C14E, x - hr * 1.15f, hy - hr * .7f, x + hr * 1.15f, hy - hr * .7f, x + hr * 1.6f, hy + hr * 1.5f, x - hr * 1.6f, hy + hr * 1.5f);
            for (int i = -1; i <= 1; i += 2) for (int k = 0; k < 2; k++)
                line(0xFF3D6FB4, s * .035f, x + i * hr * (1.12f + k * .1f), hy + hr * (.2f + k * .6f), x + i * hr * (1.4f + k * .1f), hy + hr * (.2f + k * .6f));
        }
        int robe = mods.contains("blue") ? 0xFF4F8FD8 : mods.contains("green") ? 0xFF4DA66A : mods.contains("rose") ? 0xFFE06B87
                : mods.contains("brown") ? 0xFFA8703F : mods.contains("white") ? 0xFFF4F1E8 : mods.contains("striped") ? 0xFFE5484D : mods.contains("purple") ? 0xFF8B5BB5 : 0;
        if (skins) robe = 0xFFB98552;
        if (leaves) robe = 0xFF4FA64F;
        if (old && robe == 0) robe = 0xFFB0764A;
        boolean bare = robe == 0;
        if (bare) {
            dot(skin, x, y - s * .3f, s * .3f, s * .2f);
        } else {
            float low = leaves || skins ? y + s * .55f : y + s * .84f;
            line(skin, s * .11f, x - s * .2f, y - s * .3f, x - s * .48f, y + s * .14f);
            line(skin, s * .11f, x + s * .2f, y - s * .3f, x + s * .48f, y + s * .14f);
            line(skin, s * .13f, x - s * .14f, y + s * .4f, x - s * .14f, y + s * .94f);
            line(skin, s * .13f, x + s * .14f, y + s * .4f, x + s * .14f, y + s * .94f);
            dot(0xFF7A5230, x - s * .17f, y + s * .96f, s * .13f, s * .06f);
            dot(0xFF7A5230, x + s * .17f, y + s * .96f, s * .13f, s * .06f);
            poly(robe, x - s * .22f, y - s * .43f, x + s * .22f, y - s * .43f, x + s * .4f, low, x - s * .4f, low);
            if (leaves) for (int i = -2; i <= 2; i++) {
                leaf(x + i * s * .15f, y + s * .52f, s * .14f, 0xFF5DBA66);
                if (i % 2 == 0) leaf(x + i * s * .09f, y - s * .08f, s * .14f, 0xFF45974A);
            } else if (skins) {
                for (int i = 0; i < 6; i++) dot(0xFF8A5A34, x + (i % 3 - 1) * s * .18f, y - s * .2f + (i / 3) * s * .42f, s * .055f, s * .045f);
            } else if (mods.contains("striped")) {
                for (int i = 0; i < 5; i++) {
                    float ly = y - s * .28f + i * s * .23f, half = s * (.235f + i * .033f);
                    line(STRIPES[i], s * .1f, x - half, ly, x + half, ly);
                }
            } else {
                line(darker(robe), s * .09f, x - s * .29f, y + s * .12f, x + s * .29f, y + s * .12f);
            }
        }
        face(x, hy, hr, angry, mods.contains("sad"));
        if (old) poly(hair, x - hr * .85f, hy + hr * .25f, x - hr * .3f, hy + hr * .62f, x + hr * .3f, hy + hr * .62f, x + hr * .85f, hy + hr * .25f,
                x + hr * .45f, hy + hr * 1.75f, x, hy + hr * 2.1f, x - hr * .45f, hy + hr * 1.75f);
        float[] cap = new float[2 * 16];
        for (int i = 0; i < 13; i++) {
            double a = Math.PI + Math.PI * i / 12;
            cap[i * 2] = x + (float) Math.cos(a) * hr * 1.08f;
            cap[i * 2 + 1] = hy - hr * .18f + (float) Math.sin(a) * hr * .98f;
        }
        cap[26] = x + hr * .55f; cap[27] = hy - hr * .55f; cap[28] = x; cap[29] = hy - hr * .42f; cap[30] = x - hr * .55f; cap[31] = hy - hr * .55f;
        poly(hair, cap);
        if (egypt) {
            box(0xFFF2C14E, x - hr * 1.05f, hy - hr * .86f, x + hr * 1.05f, hy - hr * .52f);
            line(0xFF3D6FB4, s * .035f, x - hr * 1.05f, hy - hr * .69f, x + hr * 1.05f, hy - hr * .69f);
        }
        if (mods.contains("chain")) {
            line(0xFFE0A21B, s * .055f, x - s * .2f, y - s * .4f, x - s * .1f, y - s * .22f, x, y - s * .16f, x + s * .1f, y - s * .22f, x + s * .2f, y - s * .4f);
            dot(0xFFFFC94A, x, y - s * .13f, s * .065f, s * .065f);
        }
        if (mods.contains("crown")) crown(x, hy - hr * 1.2f, hr * .95f);
        // Before the fall nothing is shown below the shoulders: leafy bushes stand in front.
        if (bare) bush(x, y + s * .5f, s * .86f);
    }

    private void sleeper(float x, float y, float s, int hair, boolean asleep) {
        dot(0xFFF0C091, x - s * .72f, y, s * .2f, s * .2f);
        if (hair == 0xFFDADADA) poly(hair, x - s * .82f, y + s * .08f, x - s * .62f, y + s * .08f, x - s * .66f, y + s * .34f);
        poly(hair, x - s * .92f, y - s * .04f, x - s * .86f, y - s * .2f, x - s * .68f, y - s * .24f, x - s * .54f, y - s * .12f);
        line(LINE, .5f, x - s * .8f, y + s * .02f, x - s * .73f, y + s * .02f);
        line(LINE, .5f, x - s * .68f, y + s * .02f, x - s * .61f, y + s * .02f);
        dot(0xFF4BB05E, x - s * .2f, y + s * .08f, s * .4f, s * .26f);
        dot(0xFF3F9E52, x + s * .25f, y + s * .1f, s * .42f, s * .22f);
        dot(0xFF45A757, x + s * .66f, y + s * .14f, s * .32f, s * .17f);
        if (asleep) pen.text("z z", x - s * .35f, y - s * .32f, 5, LINE);
    }

    private void baby(float x, float y, float s) {
        dot(0xFFBFE0FF, x, y + s * .28f, s * .62f, s * .72f);
        line(0xFF6FA8DC, s * .08f, x - s * .5f, y + s * .15f, x, y + s * .45f, x + s * .5f, y + s * .15f);
        face(x, y - s * .38f, s * .42f, false);
    }

    // ---------- things ----------
    private void heart(float x, float y, float s) {
        float[] p = new float[2 * 36];
        for (int i = 0; i < 36; i++) {
            double t = Math.PI * 2 * i / 36;
            double hx = 16 * Math.pow(Math.sin(t), 3);
            double hy = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
            p[i * 2] = x + (float) (hx / 17 * s);
            p[i * 2 + 1] = y - (float) (hy / 17 * s);
        }
        poly(0xFFF0617A, p);
    }

    private void ladder(float x, float y, float s) {
        line(0xFFB07A45, s * .1f, x - s * .5f, y + s, x - s * .2f, y - s);
        line(0xFFB07A45, s * .1f, x + s * .5f, y + s, x + s * .2f, y - s);
        for (int i = 0; i < 6; i++) {
            float ry = y + s * .78f - i * s * .32f, half = s * (.45f - i * .048f);
            line(0xFFD9A868, s * .09f, x - half, ry, x + half, ry);
        }
    }

    private void well(float x, float y, float s) {   // a stone well with no roof, as in Genesis
        dot(0xFFBDB8B2, x, y + s * .02f, s * .68f, s * .2f);
        poly(0xFFA7A3A0, x - s * .66f, y + s * .04f, x + s * .66f, y + s * .04f, x + s * .58f, y + s * .62f, x - s * .58f, y + s * .62f);
        dot(0xFF4FB3E8, x, y + s * .02f, s * .48f, s * .12f);
        line(0xFF7E7A77, s * .04f, x - s * .62f, y + s * .32f, x + s * .62f, y + s * .32f);
        for (int i = -1; i <= 1; i++) line(0xFF7E7A77, s * .04f, x + i * s * .34f, y + s * .18f, x + i * s * .34f, y + s * .32f);
        for (int i = 0; i < 2; i++) line(0xFF7E7A77, s * .04f, x - s * .17f + i * s * .34f, y + s * .34f, x - s * .17f + i * s * .34f, y + s * .6f);
    }

    private void cup(float x, float y, float s) {
        poly(0xFFC3C9D6, x - s * .55f, y - s * .7f, x + s * .55f, y - s * .7f, x + s * .38f, y, x, y + s * .18f, x - s * .38f, y);
        line(0xFFC3C9D6, s * .16f, x, y + s * .1f, x, y + s * .6f);
        dot(0xFFAEB4C4, x, y + s * .68f, s * .42f, s * .12f);
        dot(0xFFE4E8F0, x, y - s * .7f, s * .55f, s * .1f);
    }

    private void crown(float x, float y, float s) {
        poly(0xFFFFC94A, x - s * .75f, y + s * .4f, x - s * .75f, y - s * .5f, x - s * .36f, y - s * .06f, x, y - s * .7f,
                x + s * .36f, y - s * .06f, x + s * .75f, y - s * .5f, x + s * .75f, y + s * .4f);
        dot(0xFFE5484D, x, y + s * .12f, s * .13f, s * .13f);
        dot(0xFF4FB3E8, x - s * .42f, y + s * .14f, s * .09f, s * .09f);
        dot(0xFF4FB3E8, x + s * .42f, y + s * .14f, s * .09f, s * .09f);
    }

    private void bread(float x, float y, float s) {
        dot(0xFFC98A45, x, y, s * .8f, s * .46f);
        dot(0xFFE0A862, x, y - s * .08f, s * .7f, s * .34f);
        for (int i = -1; i <= 1; i++) line(0xFFA96C30, s * .08f, x + i * s * .34f - s * .1f, y + s * .08f, x + i * s * .34f + s * .1f, y - s * .26f);
    }

    private void sack(float x, float y, float s) {
        dot(0xFFD2B07A, x, y + s * .2f, s * .6f, s * .55f);
        poly(0xFFD2B07A, x - s * .2f, y - s * .25f, x - s * .34f, y - s * .7f, x, y - s * .55f, x + s * .34f, y - s * .7f, x + s * .2f, y - s * .25f);
        line(0xFF7A5230, s * .09f, x - s * .25f, y - s * .3f, x + s * .25f, y - s * .3f);
        dot(0xFFB8955E, x + s * .2f, y + s * .34f, s * .16f, s * .12f);
    }

    private void cow(float x, float y, float s, float fat) {
        for (int i = -1; i <= 1; i += 2) {
            line(0xFF8A5A34, s * .13f, x + i * s * .5f, y, x + i * s * .5f, y + s * .8f);
            line(0xFF8A5A34, s * .13f, x + i * s * .25f, y, x + i * s * .25f, y + s * .8f);
        }
        line(0xFF8A5A34, s * .08f, x - s * .66f, y - s * .15f, x - s * .92f, y + s * .35f);
        dot(0xFFB9804F, x, y, s * .72f, s * fat);
        dot(0xFFF7EBD9, x - s * .12f, y - s * fat * .2f, s * .26f, s * fat * .5f);
        line(0xFFE9DFC8, s * .09f, x + s * .62f, y - s * .62f, x + s * .54f, y - s * .86f);
        line(0xFFE9DFC8, s * .09f, x + s * .98f, y - s * .62f, x + s * 1.06f, y - s * .86f);
        dot(0xFFB9804F, x + s * .8f, y - s * .42f, s * .28f, s * .3f);
        dot(0xFFEBC0A0, x + s * .86f, y - s * .24f, s * .18f, s * .13f);
        dot(0xFF33333F, x + s * .74f, y - s * .5f, s * .04f, s * .04f);
        dot(0xFF33333F, x + s * .93f, y - s * .5f, s * .04f, s * .04f);
    }

    private void altar(float x, float y, float s) {
        float h = s * .26f;
        for (int row = 0; row < 3; row++) {
            int n = 4 - row;
            float w = s * .46f;
            float left = x - n * w / 2;
            for (int i = 0; i < n; i++)
                dot(row % 2 == 0 ? 0xFFA7A3A0 : 0xFFBDB8B2, left + w * i + w / 2, y + s * .45f - row * h, w * .52f, h * .6f);
        }
    }

    private void fire(float x, float y, float s) {
        poly(0xFFFF8A2A, x - s * .6f, y + s * .5f, x - s * .5f, y - s * .2f, x - s * .2f, y + s * .05f, x, y - s * .8f,
                x + s * .25f, y - s * .05f, x + s * .5f, y - s * .35f, x + s * .6f, y + s * .5f);
        poly(0xFFFFD43B, x - s * .28f, y + s * .5f, x - s * .1f, y - s * .05f, x + s * .03f, y + s * .12f, x + s * .14f, y - s * .2f, x + s * .3f, y + s * .5f);
    }

    private void house(float x, float y, float s) {   // flat roof and mud brick, as in Bible lands
        box(0xFFD9A96C, x - s * .7f, y - s * .45f, x + s * .7f, y + s * .7f);
        box(0xFFB9854E, x - s * .8f, y - s * .62f, x + s * .8f, y - s * .43f);
        line(0xFFC49058, s * .03f, x - s * .7f, y - s * .02f, x + s * .7f, y - s * .02f);
        line(0xFFC49058, s * .03f, x - s * .7f, y + s * .34f, x + s * .7f, y + s * .34f);
        box(0xFF5E3A1E, x - s * .18f, y + s * .15f, x + s * .18f, y + s * .7f);
        box(0xFF5E3A1E, x - s * .5f, y - s * .26f, x - s * .3f, y - s * .08f);
        box(0xFF5E3A1E, x + s * .3f, y - s * .26f, x + s * .5f, y - s * .08f);
    }

    private void tent(float x, float y, float s) {
        poly(0xFFC98E5A, x - s, y + s * .5f, x, y - s * .6f, x + s, y + s * .5f);
        poly(0xFF6E4A30, x - s * .28f, y + s * .5f, x, y - s * .25f, x + s * .28f, y + s * .5f);
        line(0xFF6E4A30, s * .05f, x, y - s * .6f, x, y - s * .8f);
    }

    private void harp(float x, float y, float s) {
        for (int i = 0; i < 5; i++) {
            float px = x - s * .38f + i * s * .19f;
            line(0xFF8C8C99, s * .04f, px, y - s * .55f + i * s * .06f, px, y + s * .7f - i * s * .2f);
        }
        ribbon(0xFFC9872E, new float[]{x - s * .6f, y - s * .7f, x - s * .2f, y - s * .5f, x + s * .25f, y - s * .5f, x + s * .65f, y - s * .72f}, s * .16f, s * .16f);
        ribbon(0xFFC9872E, new float[]{x - s * .56f, y - s * .7f, x - s * .52f, y + s * .85f}, s * .18f, s * .18f);
        ribbon(0xFFC9872E, new float[]{x - s * .52f, y + s * .83f, x + s * .05f, y + s * .5f, x + s * .62f, y - s * .7f}, s * .17f, s * .13f);
    }

    private void hammer(float x, float y, float s) {
        ribbon(0xFF96633A, new float[]{x - s * .6f, y + s * .8f, x + s * .25f, y - s * .25f}, s * .22f, s * .2f);
        poly(0xFF8C93A6, x - s * .2f, y - s * .65f, x + s * .2f, y - s * .95f, x + s * .85f, y - s * .15f, x + s * .45f, y + s * .15f);
    }

    private void hoe(float x, float y, float s) {
        ribbon(0xFF96633A, new float[]{x - s * .5f, y + s, x + s * .35f, y - s * .7f}, s * .16f, s * .16f);
        poly(0xFF8C93A6, x + s * .2f, y - s * .82f, x + s * .48f, y - s * .7f, x + s * .85f, y - s * .2f, x + s * .5f, y - s * .15f);
    }

    private void sword(float x, float y, float s) {
        for (int i = -1; i <= 1; i += 2)
            poly(0xFFFF9D2E, x + i * s * .1f, y + s * .3f, x + i * s * .52f, y + s * .02f, x + i * s * .3f, y - s * .1f,
                    x + i * s * .5f, y - s * .5f, x + i * s * .2f, y - s * .38f, x + i * s * .24f, y - s * .8f, x + i * s * .08f, y - s * .6f);
        blade(x, y, s);
    }

    private void blade(float x, float y, float s) {
        poly(0xFFE9EEF6, x - s * .1f, y + s * .5f, x - s * .1f, y - s * .72f, x, y - s, x + s * .1f, y - s * .72f, x + s * .1f, y + s * .5f);
        box(0xFFC9972E, x - s * .34f, y + s * .48f, x + s * .34f, y + s * .62f);
        box(0xFF7A5230, x - s * .08f, y + s * .62f, x + s * .08f, y + s * .92f);
        dot(0xFFC9972E, x, y + s * .98f, s * .11f, s * .09f);
    }

    private void sign(float x, float y, String t) {
        float w = Math.max(8, t.length() * 2.9f + 4) / 2;
        box(0xFFFFF3D6, x - w, y - 3.6f, x + w, y + 3.6f);
        pen.text(t, x, y, 4, LINE);
    }

    private void scroll(float x, float y, float w) {
        float h = w * .62f;
        box(0xFFFFF1CC, x - w * .4f, y - h / 2, x + w * .4f, y + h / 2);
        for (int i = 0; i < 4; i++) line(0xFFA98A55, w * .022f, x - w * .28f, y - h * .28f + i * h * .19f, x + w * .28f, y - h * .28f + i * h * .19f);
        dot(0xFFE3BE7A, x - w * .42f, y, w * .07f, h * .6f);
        dot(0xFFE3BE7A, x + w * .42f, y, w * .07f, h * .6f);
    }

    private void log(float x, float y, float w) {
        float h = w * .17f;
        box(0xFFA8703F, x - w / 2, y - h, x + w * .42f, y + h);
        dot(0xFFE3BE7A, x + w * .42f, y, h * .6f, h);
        dot(0xFFC99A5C, x + w * .42f, y, h * .3f, h * .5f);
        line(0xFF7A5230, w * .014f, x - w * .36f, y - h * .3f, x + w * .1f, y - h * .3f);
        line(0xFF7A5230, w * .014f, x - w * .2f, y + h * .4f, x + w * .24f, y + h * .4f);
    }

    private void door(float x, float y, float s) {
        box(0xFF96633A, x - s * .6f, y - s, x + s * .6f, y + s);
        for (int i = -1; i <= 1; i++) line(0xFF6E4A30, s * .05f, x + i * s * .3f, y - s * .95f, x + i * s * .3f, y + s * .95f);
        dot(0xFFFFD43B, x + s * .42f, y, s * .09f, s * .09f);
    }

    private void coat(float x, float y, float s) {
        poly(0xFFB98552, x - s * .3f, y - s, x + s * .3f, y - s, x + s, y - s * .45f, x + s * .72f, y - s * .05f, x + s * .48f, y - s * .25f,
                x + s * .62f, y + s, x - s * .62f, y + s, x - s * .48f, y - s * .25f, x - s * .72f, y - s * .05f, x - s, y - s * .45f);
        for (int i = 0; i < 6; i++) dot(0xFF8A5A34, x + (i % 3 - 1) * s * .28f, y - s * .25f + (i / 3) * s * .7f, s * .08f, s * .06f);
    }

    private static final int[] STRIPES = {0xFFFF9D2E, 0xFFFFD84D, 0xFF4DA66A, 0xFF4F8FD8, 0xFF9B6BD3};

    /** Joseph's coat of many colours. */
    private void manycoat(float x, float y, float s) {
        poly(0xFFE5484D, x - s * .3f, y - s, x + s * .3f, y - s, x + s, y - s * .45f, x + s * .72f, y - s * .05f, x + s * .48f, y - s * .25f,
                x + s * .62f, y + s, x - s * .62f, y + s, x - s * .48f, y - s * .25f, x - s * .72f, y - s * .05f, x - s, y - s * .45f);
        for (int i = 0; i < 5; i++) {
            float ly = y - s * .42f + i * s * .3f, half = s * (.47f + i * .026f);
            line(STRIPES[i], s * .14f, x - half, ly, x + half, ly);
        }
    }

    private void bars(float x, float y, float s) {
        for (int i = -2; i <= 2; i++) line(0xFF5C6072, s * .09f, x + i * s * .4f, y - s, x + i * s * .4f, y + s);
        line(0xFF44485A, s * .11f, x - s * .95f, y - s, x + s * .95f, y - s);
        line(0xFF44485A, s * .11f, x - s * .95f, y + s, x + s * .95f, y + s);
    }

    private void cloth(float x, float y, float s) {
        poly(0xFFE06B87, x - s, y - s * .55f, x - s * .5f, y - s * .7f, x, y - s * .55f, x + s * .5f, y - s * .7f, x + s, y - s * .55f,
                x + s * .85f, y + s * .65f, x + s * .4f, y + s * .5f, x, y + s * .7f, x - s * .4f, y + s * .5f, x - s * .85f, y + s * .65f);
        line(0xFFFFD84D, s * .08f, x - s * .88f, y - s * .2f, x + s * .88f, y - s * .2f);
    }

    private void bow(float x, float y, float s) {
        float[] c = new float[2 * 15];
        for (int i = 0; i < 15; i++) {
            double a = -Math.PI / 2.3 + i * (2 * Math.PI / 2.3) / 14;
            c[i * 2] = x + (float) Math.cos(a) * s * .8f - s * .2f;
            c[i * 2 + 1] = y + (float) Math.sin(a) * s;
        }
        ribbon(0xFF96633A, c, s * .13f, s * .13f);
        line(0xFF8C8C99, s * .03f, c[0], c[1], c[28], c[29]);
        line(0xFF7A5230, s * .07f, x - s * .8f, y, x + s * .75f, y);
        poly(0xFF8C93A6, x + s * .72f, y - s * .14f, x + s, y, x + s * .72f, y + s * .14f);
    }

    private void brick(float x, float y, float w) {
        box(0xFFC96F4A, x - w / 2, y - w * .23f, x + w / 2, y + w * .23f);
        line(0xFF9C4F33, w * .03f, x - w * .3f, y, x + w * .3f, y);
    }

    private void tower(float x, float y, float s) {
        float h = s * .24f, base = y + s * .6f;
        for (int i = 0; i < 5; i++) {
            float w = s * (.82f - i * .13f), top = base - (i + 1) * h;
            box(i % 2 == 0 ? 0xFFD08A57 : 0xFFDD9C66, x - w / 2, top, x + w / 2, top + h);
            for (int k = -1; k <= 1; k++) box(0xFF8A5230, x + k * w * .26f - w * .05f, top + h * .3f, x + k * w * .26f + w * .05f, top + h);
        }
    }

    private void ark(float x, float y, float w) {
        // Genesis 6:15-16: long and box-like, three stories, a window above and one door in the side.
        poly(0xFF8A5230, x - w * .5f, y - w * .12f, x - w * .43f, y - w * .2f, x + w * .43f, y - w * .2f, x + w * .5f, y - w * .12f);
        box(0xFFC08A52, x - w * .47f, y - w * .12f, x + w * .47f, y + w * .18f);
        box(0xFF8A5230, x - w * .09f, y - w * .25f, x + w * .09f, y - w * .2f);
        box(0xFFFFE9A8, x - w * .06f, y - w * .24f, x + w * .06f, y - w * .212f);
        line(0xFF7A5230, w * .014f, x - w * .47f, y - w * .02f, x + w * .47f, y - w * .02f);
        line(0xFF7A5230, w * .014f, x - w * .47f, y + w * .08f, x + w * .47f, y + w * .08f);
        for (int i = -3; i <= 3; i++) if (i != 0) line(0xFFA8703F, w * .007f, x + i * w * .13f, y - w * .11f, x + i * w * .13f, y + w * .17f);
        box(0xFF5E3A22, x - w * .07f, y + w * .01f, x + w * .07f, y + w * .18f);
    }

    private void arkFrame(float x, float y, float w) {
        for (int i = -3; i <= 3; i++)
            box(0xFFC08A52, x + i * w * .14f - w * .016f, y - w * .18f, x + i * w * .14f + w * .016f, y + w * .1f);
        box(0xFFA8703F, x - w * .47f, y - w * .2f, x + w * .47f, y - w * .165f);
        box(0xFFA8703F, x - w * .47f, y + w * .05f, x + w * .47f, y + w * .18f);
        line(0xFF7A5230, w * .012f, x - w * .47f, y + w * .115f, x + w * .47f, y + w * .115f);
    }

    // ---------- things in the parables ----------
    private void room() {
        boolean night = bg.equals("dark") || bg.equals("dusk");
        flat(night ? 0xFF8E7A68 : 0xFFF3DDB5, 0, 0, W, 0, W, 60, 0, 60);
        flat(night ? 0xFF6E5238 : 0xFFC9A06E, 0, 60, W, 60, W, H, 0, H);
        for (int i = 0; i < 6; i++) line(night ? 0xFF7C6858 : 0xFFE0C593, .5f, 4 + i * 17, 9 + i % 2 * 9, 14 + i * 17, 9 + i % 2 * 9);
        // A small open window with a wooden lattice. Houses then had no window glass.
        box(0xFF8A5A34, 79, 7.5f, 93, 21.5f);
        box(bg.equals("dark") ? 0xFF2B3566 : bg.equals("dusk") ? 0xFF9C8FD0 : 0xFFBFE6FF, 80.5f, 9, 91.5f, 20);
        float[][] bars = {{80.5f, 14.5f, 86, 9}, {80.5f, 20, 91.5f, 9}, {86, 20, 91.5f, 14.5f}, {80.5f, 14.5f, 86, 20}, {80.5f, 9, 91.5f, 20}, {86, 9, 91.5f, 14.5f}};
        for (float[] b : bars) line(0xFF8A5A34, .7f, b);
    }

    private void wall(float x, float y, float w) {
        float h = Math.max(3.2f, w * .07f);
        int n = Math.max(3, Math.round(w / (h * 2)));
        float each = w / n;
        for (int row = 2; row >= 0; row--)
            for (int i = 0; i < n - row % 2; i++)
                dot(row == 1 ? 0xFFA7A3A0 : 0xFFBDB8B2, x - w / 2 + each * i + each / 2 + row % 2 * each / 2, y + h - row * h, each * .52f, h * .6f);
    }

    private void barn(float x, float y, float s) {
        box(0xFFD1995A, x - s, y - s * .5f, x + s, y + s * .7f);
        box(0xFFA9713D, x - s * 1.1f, y - s * .72f, x + s * 1.1f, y - s * .48f);
        box(0xFF6E4422, x - s * .38f, y - s * .05f, x + s * .38f, y + s * .7f);
        line(0xFF4F3018, s * .04f, x, y - s * .05f, x, y + s * .7f);
        for (int i = -1; i <= 1; i += 2) {
            box(0xFF5E3A1E, x + i * s * .68f - s * .16f, y - s * .24f, x + i * s * .68f + s * .16f, y + s * .02f);
            dot(0xFFF1C453, x + i * s * .68f, y - s * .04f, s * .13f, s * .07f);
        }
    }

    private void temple(float x, float y, float s) {
        box(0xFFD8CCAE, x - s * .82f, y - s * .36f, x + s * .82f, y + s * .64f);
        box(0xFF5E4A36, x - s * .17f, y, x + s * .17f, y + s * .64f);
        for (int i = -2; i <= 2; i++) if (i != 0) box(0xFFF6F1E2, x + i * s * .33f - s * .08f, y - s * .36f, x + i * s * .33f + s * .08f, y + s * .64f);
        box(0xFFF6F1E2, x - s * .95f, y - s * .54f, x + s * .95f, y - s * .36f);
        box(0xFFF2C14E, x - s * .95f, y - s * .64f, x + s * .95f, y - s * .54f);
        box(0xFFE9E2CF, x - s * .95f, y + s * .64f, x + s * .95f, y + s * .77f);
        box(0xFFD8D0BC, x - s * 1.08f, y + s * .77f, x + s * 1.08f, y + s * .9f);
    }

    private void gate(float x, float y, float s) {
        box(0xFFB8AD9E, x - s * .62f, y - s * .78f, x + s * .62f, y + s * .9f);
        box(0xFF8A5230, x - s * .44f, y - s * .6f, x + s * .44f, y + s * .9f);
        for (int i = -1; i <= 1; i += 2) line(0xFF6E4A30, s * .05f, x + i * s * .15f, y - s * .58f, x + i * s * .15f, y + s * .88f);
        dot(0xFFF2C14E, x + s * .28f, y + s * .18f, s * .08f, s * .08f);
    }

    private void table(float x, float y, float w, float legs) {
        float t = Math.max(1.2f, w * .035f);
        for (int i = -1; i <= 1; i += 2) box(0xFF8A5A34, x + i * w * .4f - t * .6f, y, x + i * w * .4f + t * .6f, y + legs);
        box(0xFFA8703F, x - w / 2, y - t, x + w / 2, y + t);
    }

    private void bed(float x, float y, float s) {   // a thick sleeping mat laid on the floor
        box(0xFFC9A45C, x - s, y + s * .14f, x + s, y + s * .46f);
        line(0xFFA9843F, s * .03f, x - s, y + s * .25f, x + s, y + s * .25f);
        line(0xFFA9843F, s * .03f, x - s, y + s * .36f, x + s, y + s * .36f);
        box(0xFFF6EEDC, x - s * .96f, y - s * .02f, x + s * .96f, y + s * .15f);
        dot(0xFFFFFFFF, x - s * .66f, y - s * .06f, s * .27f, s * .1f);
        dot(0xFFF0C091, x - s * .64f, y - s * .18f, s * .17f, s * .17f);
        poly(0xFF4A3426, x - s * .82f, y - s * .2f, x - s * .78f, y - s * .36f, x - s * .62f, y - s * .39f, x - s * .48f, y - s * .28f, x - s * .66f, y - s * .28f);
        line(LINE, Math.max(.4f, s * .022f), x - s * .74f, y - s * .17f, x - s * .67f, y - s * .17f);
        line(LINE, Math.max(.4f, s * .022f), x - s * .6f, y - s * .17f, x - s * .53f, y - s * .17f);
        poly(0xFF4F8FD8, x - s * .48f, y - s * .14f, x + s * .2f, y - s * .2f, x + s * .96f, y - s * .06f, x + s * .96f, y + s * .18f, x - s * .48f, y + s * .18f);
    }

    /** A hurt or poor man lying on the ground. */
    private void lying(float x, float y, float s, boolean hurt) {
        line(0xFFF0C091, s * .12f, x + s * .4f, y, x + s * .86f, y + s * .02f);
        line(0xFFF0C091, s * .12f, x + s * .4f, y + s * .1f, x + s * .84f, y + s * .14f);
        dot(0xFF7A5230, x + s * .9f, y + s * .03f, s * .07f, s * .1f);
        poly(0xFFB0764A, x - s * .55f, y - s * .17f, x + s * .48f, y - s * .08f, x + s * .48f, y + s * .18f, x - s * .55f, y + s * .2f);
        line(0xFFF0C091, s * .09f, x - s * .3f, y - s * .06f, x + s * .08f, y + s * .12f);
        dot(0xFFF0C091, x - s * .72f, y, s * .2f, s * .2f);
        poly(0xFF4A3426, x - s * .94f, y - s * .02f, x - s * .88f, y - s * .2f, x - s * .7f, y - s * .24f, x - s * .54f, y - s * .13f);
        if (hurt) line(0xFFFFFFFF, s * .08f, x - s * .9f, y - s * .11f, x - s * .55f, y - s * .11f);
        line(LINE, .5f, x - s * .82f, y + s * .02f, x - s * .75f, y + s * .02f);
        line(LINE, .5f, x - s * .68f, y + s * .02f, x - s * .61f, y + s * .02f);
    }

    private void coin(float x, float y, float s) {
        dot(0xFFB9C0CC, x, y, s, s);
        dot(0xFFE8ECF3, x, y, s * .74f, s * .74f);
        dot(0xFFB9C0CC, x, y, s * .3f, s * .3f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            dot(0xFF9AA3B2, x + (float) Math.cos(a) * s * .53f, y + (float) Math.sin(a) * s * .53f, s * .08f, s * .08f);
        }
    }

    private void lamp(float x, float y, float s, boolean lit) {
        if (lit && !outline) pen.poly(oval(x + s * .92f, y - s * .3f, s * .8f, s * .8f), 0x66FFE27A, 0, 0);
        line(0xFFA35E30, s * .14f, x - s * .75f, y + s * .08f, x - s * 1.05f, y + s * .22f, x - s * .75f, y + s * .42f);
        poly(0xFFC4753F, x + s * .3f, y + s * .02f, x + s * .98f, y - s * .04f, x + s * .98f, y + s * .2f, x + s * .36f, y + s * .5f);
        dot(0xFFA35E30, x - s * .15f, y + s * .6f, s * .42f, s * .1f);
        dot(0xFFC4753F, x - s * .15f, y + s * .26f, s * .7f, s * .38f);
        dot(0xFF6E3B1C, x - s * .15f, y + s * .06f, s * .24f, s * .08f);
        if (lit) fire(x + s * .92f, y - s * .4f, s * .5f);
    }

    private void pearl(float x, float y, float s) {
        float[] lid = new float[2 * 15];
        for (int i = 0; i <= 12; i++) {
            double a = Math.PI + Math.PI * i / 12;
            float q = i % 2 == 0 ? 1f : .9f;
            lid[i * 2] = x + (float) Math.cos(a) * s * q;
            lid[i * 2 + 1] = y + s * .15f + (float) Math.sin(a) * s * .9f * q;
        }
        lid[26] = x + s * .3f; lid[27] = y + s * .4f; lid[28] = x - s * .3f; lid[29] = y + s * .4f;
        poly(0xFFF4BFAE, lid);
        for (int i = -2; i <= 2; i++) line(0xFFD9917E, s * .04f, x + i * s * .08f, y + s * .3f, x + i * s * .34f, y - s * .5f + Math.abs(i) * s * .14f);
        poly(0xFFE7A08C, x - s, y + s * .15f, x + s, y + s * .15f, x + s * .5f, y + s * .6f, x - s * .5f, y + s * .6f);
        dot(0xFFF4F1EA, x, y + s * .02f, s * .4f, s * .4f);
        flat(0xFFFFFFFF, oval(x - s * .13f, y - s * .12f, s * .11f, s * .11f));
    }

    private void chest(float x, float y, float s, boolean open) {
        if (open) {
            poly(0xFF7A4720, x - s, y - s * .08f, x - s * .84f, y - s * .82f, x + s * .84f, y - s * .82f, x + s, y - s * .08f);
            for (int i = -3; i <= 3; i++) dot(0xFFFFD43B, x + i * s * .24f, y - s * .12f - (i % 2 == 0 ? s * .12f : 0), s * .17f, s * .14f);
        } else {
            poly(0xFFAE6C34, x - s, y - s * .08f, x - s * .9f, y - s * .48f, x - s * .5f, y - s * .62f, x + s * .5f, y - s * .62f, x + s * .9f, y - s * .48f, x + s, y - s * .08f);
        }
        box(0xFF9B5F2E, x - s, y - s * .1f, x + s, y + s * .68f);
        for (int i = -1; i <= 1; i += 2) box(0xFFF2C14E, x + i * s * .68f - s * .08f, y - s * .1f, x + i * s * .68f + s * .08f, y + s * .68f);
        box(0xFFF2C14E, x - s * .14f, y - s * .02f, x + s * .14f, y + s * .24f);
    }

    private void jar(float x, float y, float s) {
        for (int i = -1; i <= 1; i += 2) line(0xFFA35E30, s * .09f, x + i * s * .18f, y - s * .58f, x + i * s * .46f, y - s * .44f, x + i * s * .4f, y - s * .14f);
        dot(0xFFC4753F, x, y + s * .14f, s * .5f, s * .62f);
        box(0xFFC4753F, x - s * .2f, y - s * .72f, x + s * .2f, y - s * .38f);
        box(0xFFA35E30, x - s * .3f, y - s * .84f, x + s * .3f, y - s * .7f);
        line(0xFFF0C091, s * .05f, x - s * .44f, y + s * .06f, x + s * .44f, y + s * .06f);
    }

    private void bowl(float x, float y, float s) { bowl(x, y, s, 0xFFF6E2BC); }

    private void bowl(float x, float y, float s, int food) {
        dot(food, x, y - s * .1f, s * .55f, s * .34f);
        poly(0xFFB5652F, x - s * .72f, y - s * .06f, x + s * .72f, y - s * .06f, x + s * .58f, y + s * .28f, x + s * .34f, y + s * .55f,
                x - s * .34f, y + s * .55f, x - s * .58f, y + s * .28f);
        line(0xFFF0C091, s * .05f, x - s * .6f, y + s * .16f, x + s * .6f, y + s * .16f);
    }

    private void broom(float x, float y, float s) {
        line(0xFF96633A, s * .12f, x - s * .35f, y - s, x + s * .18f, y + s * .34f);
        poly(0xFFE0B454, x, y + s * .28f, x + s * .34f, y + s * .18f, x + s * .78f, y + s * .84f, x + s * .08f, y + s * .98f);
        line(0xFF7A5230, s * .09f, x + s * .03f, y + s * .34f, x + s * .34f, y + s * .24f);
        for (int i = 0; i < 3; i++) line(0xFFB78A2E, s * .035f, x + s * (.1f + i * .08f), y + s * .46f, x + s * (.2f + i * .2f), y + s * .88f);
    }

    private void net(float x, float y, float s) {
        for (int i = 0; i <= 6; i++) line(0xFF7A5A30, s * .045f, x - s * .7f + i * s * 1.4f / 6, y - s * .5f, x - s + i * s * 2 / 6, y + s * .42f);
        for (int k = 0; k <= 4; k++) {
            float yy = y - s * .5f + k * s * .23f, half = s * (.7f + .3f * k / 4);
            line(0xFF7A5A30, s * (k == 0 ? .08f : .045f), x - half, yy, x + half, yy);
        }
        for (int i = -1; i <= 1; i++) dot(0xFFC4753F, x + i * s * .5f, y - s * .5f, s * .09f, s * .09f);
    }

    private void boat(float x, float y, float s) {
        line(0xFF7A5230, s * .07f, x, y, x, y - s * 1.4f);
        poly(0xFFF6EEDC, x + s * .04f, y - s * 1.36f, x + s * .62f, y - s * .82f, x + s * .04f, y - s * .82f);
        poly(0xFF9B5F2E, x - s * 1.05f, y - s * .04f, x + s * 1.05f, y - s * .04f, x + s * .66f, y + s * .42f, x - s * .66f, y + s * .42f);
        line(0xFF6E4422, s * .045f, x - s * .86f, y + s * .16f, x + s * .86f, y + s * .16f);
    }

    private void block(float x, float y, float s) {
        poly(0xFFE4DDCB, x - s, y - s * .65f, x - s * .7f, y - s * .92f, x + s, y - s * .92f, x + s * .7f, y - s * .65f);
        poly(0xFFAFA592, x + s * .7f, y - s * .65f, x + s, y - s * .92f, x + s, y + s * .38f, x + s * .7f, y + s * .65f);
        box(0xFFCFC6B4, x - s, y - s * .65f, x + s * .7f, y + s * .65f);
        line(0xFF9A917F, s * .04f, x - s * .75f, y - s * .38f, x + s * .45f, y - s * .38f);
    }

    /** A house that has fallen down. */
    private void fallen(float x, float y, float s) {
        poly(0xFFD9A96C, x - s, y + s * .3f, x - s * .82f, y - s * .42f, x - s * .5f, y - s * .14f, x - s * .34f, y + s * .3f);
        poly(0xFFB9854E, x - s * .5f, y + s * .02f, x + s * .5f, y - s * .5f, x + s * .62f, y - s * .3f, x - s * .34f, y + s * .24f);
        poly(0xFFD9A96C, x + s * .28f, y + s * .3f, x + s * .5f, y - s * .2f, x + s * .66f, y - s * .04f, x + s * .9f, y - s * .24f, x + s, y + s * .3f);
        float[] bit = {-.6f, .3f, -.15f, .22f, .16f, .32f, .7f, .34f};
        for (int i = 0; i < bit.length; i += 2) box(0xFFC49058, x + bit[i] * s - s * .14f, y + bit[i + 1] * s - s * .08f, x + bit[i] * s + s * .14f, y + bit[i + 1] * s + s * .08f);
    }

    private void vine(float x, float y, float s) {
        box(0xFF8A5A34, x - s * .06f, y - s * .7f, x + s * .06f, y + s * .9f);
        line(0xFF6E4A30, s * .07f, x - s * .62f, y - s * .5f, x + s * .62f, y - s * .5f);
        float[] l = {-.5f, -.58f, -.16f, -.68f, .2f, -.6f, .52f, -.56f};
        for (int i = 0; i < l.length; i += 2) leaf(x + l[i] * s, y + l[i + 1] * s, s * .24f, 0xFF4FA64F);
        grapes(x - s * .36f, y - s * .08f, s * .2f);
        grapes(x + s * .36f, y - s * .14f, s * .2f);
    }

    private void figTree(float x, float y, float s) {
        tree(x, y, s, Math.max(y + s * 1.25f, 63));
        float[] f = {-.55f, .2f, -.15f, -.5f, .35f, -.3f, .55f, .25f, .05f, .08f};
        for (int i = 0; i < f.length; i += 2) dot(0xFF7B4F93, x + f[i] * s, y + f[i + 1] * s, s * .1f, s * .13f);
    }

    private void seeds(float x, float y, float s) {
        float[] p = {-.8f, .2f, -.45f, -.35f, -.1f, .3f, .22f, -.15f, .5f, .35f, .8f, -.25f, -.2f, -.7f, .45f, -.62f, -.62f, .62f};
        for (int i = 0; i < p.length; i += 2) dot(0xFFB08A45, x + p[i] * s, y + p[i + 1] * s, s * .12f, s * .16f);
    }

    private void tare(float x, float y, float s) {
        for (int k = -1; k <= 1; k++) {
            float tx = x + k * s * .6f;
            line(0xFF4E6B2F, s * .09f, x + k * s * .12f, y + s, tx, y - s * .42f);
            for (int i = 0; i < 4; i++) dot(0xFF6D5A7A, tx + (i % 2 == 0 ? -1 : 1) * s * .11f, y - s * .42f - i * s * .15f, s * .07f, s * .1f);
            line(0xFF4E6B2F, s * .07f, x + k * s * .3f, y + s * .4f, x + k * s * .8f + s * .16f, y + s * .02f);
        }
    }

    private void pig(float x, float y, float s) {
        legs(0xFFD98882, x - s * .1f, y + s * .3f, s, s * .5f, s * .48f, s * .18f);
        line(0xFFD98882, s * .08f, x - s * .84f, y + s * .02f, x - s * 1.02f, y - s * .14f, x - s * .9f, y - s * .3f);
        dot(0xFFF2A7A0, x - s * .1f, y + s * .12f, s * .8f, s * .48f);
        poly(0xFFE58A85, x + s * .46f, y - s * .28f, x + s * .5f, y - s * .66f, x + s * .76f, y - s * .36f);
        dot(0xFFF2A7A0, x + s * .68f, y - s * .04f, s * .38f, s * .36f);
        dot(0xFFE58A85, x + s * .98f, y + s * .05f, s * .17f, s * .14f);
        ink(x + s * .96f, y + s * .04f, s * .033f);
        ink(x + s * 1.05f, y + s * .04f, s * .033f);
        ink(x + s * .72f, y - s * .14f, s * .052f);
    }

    private void goat(float x, float y, float s) {
        legs(0xFF6E6259, x - s * .1f, y + s * .3f, s, s * .5f, s * .6f, s * .13f);
        poly(0xFF8D7F6D, x - s * .74f, y, x - s * .98f, y - s * .38f, x - s * .62f, y - s * .14f);
        dot(0xFFB9AA97, x - s * .12f, y + s * .1f, s * .68f, s * .38f);
        poly(0xFFB9AA97, x + s * .26f, y - s * .02f, x + s * .56f, y - s * .48f, x + s * .82f, y - s * .24f, x + s * .5f, y + s * .24f);
        line(0xFF5A4C3B, s * .08f, x + s * .66f, y - s * .58f, x + s * .5f, y - s * .92f, x + s * .28f, y - s * .94f);
        line(0xFF5A4C3B, s * .08f, x + s * .8f, y - s * .56f, x + s * .7f, y - s * .96f, x + s * .5f, y - s * 1.04f);
        dot(0xFFB9AA97, x + s * .8f, y - s * .38f, s * .3f, s * .23f);
        poly(0xFF8D7F6D, x + s * .9f, y - s * .2f, x + s * 1.02f, y + s * .14f, x + s * .74f, y - s * .18f);
        ink(x + s * .84f, y - s * .45f, s * .048f);
    }

    private void donkey(float x, float y, float s) {
        int c = 0xFF9B948C;
        legs(c, x - s * .1f, y + s * .25f, s, s * .52f, s * .7f, s * .14f);
        line(0xFF6E6862, s * .07f, x - s * .76f, y + s * .02f, x - s * .98f, y + s * .48f);
        dot(c, x - s * .12f, y + s * .14f, s * .72f, s * .36f);
        poly(c, x + s * .24f, y + s * .02f, x + s * .52f, y - s * .56f, x + s * .82f, y - s * .42f, x + s * .5f, y + s * .28f);
        line(0xFF55504A, s * .08f, x + s * .28f, y - s * .06f, x + s * .54f, y - s * .6f);
        poly(c, x + s * .58f, y - s * .6f, x + s * .5f, y - s * 1.12f, x + s * .72f, y - s * .66f);
        poly(c, x + s * .72f, y - s * .62f, x + s * .8f, y - s * 1.1f, x + s * .86f, y - s * .58f);
        dot(c, x + s * .82f, y - s * .44f, s * .3f, s * .2f);
        dot(0xFFD8D2CA, x + s * 1.02f, y - s * .4f, s * .13f, s * .13f);
        ink(x + s * .8f, y - s * .5f, s * .045f);
    }

    private void horse(float x, float y, float s) {
        int c = 0xFF8A5A34, mane = 0xFF4A2E1C;
        legs(c, x - s * .1f, y + s * .25f, s, s * .52f, s * .72f, s * .14f);
        ribbon(mane, new float[]{x - s * .74f, y, x - s * .98f, y + s * .14f, x - s * 1.02f, y + s * .55f}, s * .16f, s * .08f);
        dot(c, x - s * .12f, y + s * .14f, s * .72f, s * .36f);
        poly(c, x + s * .22f, y + s * .02f, x + s * .5f, y - s * .62f, x + s * .82f, y - s * .48f, x + s * .5f, y + s * .28f);
        line(mane, s * .11f, x + s * .22f, y - s * .06f, x + s * .5f, y - s * .66f);
        poly(c, x + s * .64f, y - s * .64f, x + s * .66f, y - s * .84f, x + s * .78f, y - s * .62f);
        dot(c, x + s * .84f, y - s * .48f, s * .3f, s * .19f);
        dot(0xFF6E4429, x + s * 1.04f, y - s * .44f, s * .12f, s * .12f);
        ink(x + s * .82f, y - s * .55f, s * .045f);
    }

    private void wheel(float x, float y, float r, boolean spoked) {
        dot(0xFF7A5230, x, y, r, r);
        dot(spoked ? 0xFFE9D3A6 : 0xFFA8703F, x, y, r * .74f, r * .74f);
        if (spoked) for (int i = 0; i < 3; i++) {
            float dx = (float) Math.cos(Math.PI * i / 3) * r * .76f, dy = (float) Math.sin(Math.PI * i / 3) * r * .76f;
            line(0xFF7A5230, r * .12f, x - dx, y - dy, x + dx, y + dy);
        }
        dot(0xFF5E3A1E, x, y, r * .18f, r * .18f);
    }

    /** A farm wagon with solid wheels (Genesis 45:19, 46:5). */
    private void wagon(float x, float y, float s) {
        line(0xFF7A5230, s * .09f, x + s * .8f, y + s * .15f, x + s * 1.45f, y + s * .3f);
        box(0xFFC08A52, x - s, y - s * .2f, x + s, y + s * .35f);
        line(0xFF8A5230, s * .05f, x - s, y + s * .07f, x + s, y + s * .07f);
        wheel(x - s * .56f, y + s * .45f, s * .34f, false);
        wheel(x + s * .56f, y + s * .45f, s * .34f, false);
    }

    /** An Egyptian chariot with a spoked wheel. */
    private void chariot(float x, float y, float s) {
        line(0xFF7A5230, s * .08f, x, y + s * .5f, x - s * 1.5f, y + s * .2f);
        poly(0xFFF2C14E, x - s * .5f, y - s * .55f, x - s * .2f, y - s * .2f, x + s * .5f, y - s * .25f, x + s * .5f, y + s * .42f, x - s * .5f, y + s * .42f);
        line(0xFFB9854E, s * .06f, x - s * .5f, y + s * .1f, x + s * .5f, y + s * .1f);
        wheel(x + s * .06f, y + s * .5f, s * .46f, true);
    }

    /** One standing stone set up as a pillar (Genesis 28:18; 35:14). */
    private void pillar(float x, float y, float s) {
        dot(0xFFBDB8B2, x, y + s * .66f, s * .52f, s * .14f);
        poly(0xFFA7A3A0, x - s * .27f, y + s * .66f, x - s * .3f, y - s * .5f, x - s * .12f, y - s * .72f,
                x + s * .17f, y - s * .68f, x + s * .3f, y - s * .42f, x + s * .27f, y + s * .66f);
        line(0xFFD9B44A, s * .07f, x - s * .02f, y - s * .7f, x + s * .04f, y - s * .36f, x, y - s * .02f);
    }

    private void sceptre(float x, float y, float s) {
        ribbon(0xFFF2C14E, new float[]{x - s * .35f, y + s, x + s * .25f, y - s * .7f}, s * .13f, s * .15f);
        dot(0xFFFFC94A, x + s * .3f, y - s * .84f, s * .22f, s * .22f);
        line(0xFFB9854E, s * .09f, x - s * .22f, y + s * .5f, x - s * .08f, y + s * .56f);
    }

    /** Seven ears on one stalk, full and good or thin and withered (Genesis 41:5-6). */
    private void sevenEars(float x, float y, float s, boolean thin) {
        int stalk = thin ? 0xFF9C8454 : 0xFFC9972E, grain = thin ? 0xFFB29A68 : 0xFFF1C453;
        line(stalk, s * (thin ? .06f : .1f), x, y + s, x, y - s * .2f);
        for (int i = 0; i < 7; i++) {
            float a = (i - 3) * .36f;
            float bx = x, by = y + s * .35f - (3 - Math.abs(i - 3)) * s * .12f;
            float tx = x + (float) Math.sin(a) * s * 1.15f, ty = y - (float) Math.cos(a) * s * .62f;
            line(stalk, s * .045f, bx, by, tx, ty);
            for (int k = 0; k < 4; k++) {
                float gx = tx + (float) Math.sin(a) * s * .13f * k, gy = ty - (float) Math.cos(a) * s * .13f * k;
                dot(grain, gx, gy, s * (thin ? .04f : .11f), s * (thin ? .08f : .11f));
            }
        }
    }
}
