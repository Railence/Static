package dev.staticmod.ui;

/** The few drawing steps the menu needs, so the same layout code can run in game and in tests. */
public interface Canvas {
    /** Screen pixels per menu unit (Minecraft's GUI scale). */
    int scale();

    /** Fills a box given in screen pixels. */
    void pixels(int x1, int y1, int x2, int y2, int argb);

    /** A box in screen pixels that fades from the top colour to the bottom colour. */
    void gradient(int x1, int y1, int x2, int y2, int top, int bottom);

    /**
     * One corner of a smooth circle (see Atlas), placed in screen pixels.
     * which: 0 top left, 1 top right, 2 bottom left, 3 bottom right.
     */
    void corner(int x, int y, int radius, int thickness, int which, int argb);

    /** A square picture ("ball" or "wheel"), in menu units. alpha is 0 to 255. */
    void image(String name, int x, int y, int size, int alpha);

    /** The game's 16 by 16 picture of an item, in menu units. */
    void item(Object stack, int x, int y);

    /** Text in menu units, without a shadow. */
    void text(String text, int x, int y, int argb);

    int textWidth(String text);

    /** Bigger heading text; y is the top of the capital letters. */
    void title(String text, int x, int y, int argb);

    int titleWidth(String text);

    /** Fades everything drawn from now on; 1 is solid. */
    void alpha(double factor);

    /** A thin leaning bar like the streaks in the logo, centred on (x, y). */
    void streak(double x, double y, double length, double thickness, int argb);

    void clip(int x1, int y1, int x2, int y2);

    void unclip();

    /** Draws everything until unzoom() bigger or smaller around the point (x, y). */
    void zoom(double factor, double x, double y);

    void unzoom();
}
