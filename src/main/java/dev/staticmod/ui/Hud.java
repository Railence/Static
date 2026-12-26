package dev.staticmod.ui;

/** The info boxes shown while playing. The editor and the game place them the same way. */
public final class Hud {
    public static final String[] KEYS = {"fps", "coords", "direction", "clock", "ping", "armor", "held"};
    static final String[] SAMPLES =
            {"60 FPS", "X 120  Y 64  Z -30", "North", "12:30", "42 ms", "Armor 87%", "Tool 120"};
    static final double[][] START =
            {{0, 0.02}, {0, 0.11}, {0, 0.20}, {1, 0.02}, {1, 0.11}, {1, 0.55}, {1, 0.66}};
    static final int HEIGHT = 16;

    private Hud() {
    }

    /** x, y, width, height of item i. */
    static int[] box(Canvas c, HudEditor.Store store, int i, String text, int screenW, int screenH) {
        int w = c.textWidth(text) + 12;
        int x = 4 + (int) Math.round(store.get("hud." + KEYS[i] + ".x", START[i][0]) * (screenW - w - 8));
        int y = 4 + (int) Math.round(store.get("hud." + KEYS[i] + ".y", START[i][1]) * (screenH - HEIGHT - 8));
        return new int[] {x, y, w, HEIGHT};
    }

    /** texts follows KEYS; null means that item is not shown right now. */
    public static void draw(Canvas c, HudEditor.Store store, String[] texts, int screenW, int screenH) {
        boolean background = store.get("hud.background", 1) > 0;
        for (int i = 0; i < KEYS.length; i++) {
            if (texts[i] == null) {
                continue;
            }
            int[] b = box(c, store, i, texts[i], screenW, screenH);
            if (background) {
                Shapes.round(c, b[0], b[1], b[2], b[3], 5, Theme.CARD);
                c.text(texts[i], b[0] + 6, b[1] + 4, Theme.TEXT);
            } else {
                c.text(texts[i], b[0] + 7, b[1] + 5, 0xFF000000);
                c.text(texts[i], b[0] + 6, b[1] + 4, Theme.WHITE);
            }
        }
    }
}
