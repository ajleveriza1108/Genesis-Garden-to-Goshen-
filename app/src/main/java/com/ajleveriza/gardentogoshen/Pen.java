package com.ajleveriza.gardentogoshen;

/** Minimal drawing surface, so the artwork code has no Android imports and can be tested on a PC. */
public interface Pen {
    /** Closed polygon. fill or stroke of 0 means "do not draw that part". xy holds x,y pairs. */
    void poly(float[] xy, int fill, int stroke, float width);
    /** Open line with round ends. */
    void line(float[] xy, int color, float width);
    /** Text centred on (x, y). */
    void text(String s, float x, float y, float size, int color);
}
