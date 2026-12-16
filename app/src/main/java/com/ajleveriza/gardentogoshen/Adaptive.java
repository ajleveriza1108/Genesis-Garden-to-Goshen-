package com.ajleveriza.gardentogoshen;

/** Pure window-size policy. All inputs are available dp, not device model or pixels. */
final class Adaptive {
    private Adaptive() {}
    static boolean rail(int w, int h) { return w >= 840 || (w >= 600 && h < 480); }
    static int columns(int w, int max) { return Math.max(1, Math.min(max, (w < 300 ? 1 : Math.max(2, w / 180)))); }
    static boolean twoPane(int w, int h) { return w >= 840 || (w >= 480 && w > h); }
    static int sideWidth(int w) { return Math.min(560, Math.max(Math.min(280, w / 2), w * 42 / 100)); }
    static int contentWidth(int w) { return Math.min(w, 1200); }
    static int sideHeight(int h, int desired, boolean reading) {
        // Always leave room for the picture or game, even with long controls.
        return Math.min(Math.max(0, desired), Math.max(0, h * (reading ? 64 : 48) / 100));
    }
}
