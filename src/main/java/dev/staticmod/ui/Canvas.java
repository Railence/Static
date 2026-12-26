package dev.staticmod.ui;

/** The few drawing steps the menu needs, so the same layout code can run in game and in tests. */
public interface Canvas {
    /** Screen pixels per menu unit (Minecraft's GUI scale). */
    int scale();

    /** Fills a box given in screen pixels. */
    void pixels(int x1, int y1, int x2, int y2, int argb);

    /** Text in menu units, without a shadow. */
    void text(String text, int x, int y, int argb);

    int textWidth(String text);

    void clip(int x1, int y1, int x2, int y2);

    void unclip();
}
