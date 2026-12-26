package dev.staticmod.ui;

/** Drag boxes to choose where HUD items will sit. The items themselves come later. */
public final class HudEditor {
    public interface Store {
        double get(String key, double fallback);

        void set(String key, double value);

        void save();
    }

    private static final String[] KEYS = {"fps", "coords", "clock", "armor", "potions"};
    private static final String[] NAMES = {"FPS", "Coordinates", "Clock", "Armor", "Potions"};
    private static final String[] SAMPLES = {"60 FPS", "X 120  Y 64  Z -30", "12:30", "Armor 87%", "Speed 1:20"};
    private static final double[][] START = {{0, 0.02}, {0, 0.14}, {1, 0.02}, {1, 0.55}, {1, 0.14}};
    private static final int HEIGHT = 18;

    private final Store store;
    private final Runnable done;
    private final int[][] boxes = new int[KEYS.length][4];
    private int held = -1;
    private int button = -1;
    private double grabX;
    private double grabY;
    private int screenW;
    private int screenH;

    public HudEditor(Store store, Runnable done) {
        this.store = store;
        this.done = done;
    }

    public void draw(Canvas c, int width, int height) {
        screenW = width;
        screenH = height;
        Shapes.rect(c, 0, 0, width, height, 0x40102B55);

        for (int i = 0; i < KEYS.length; i++) {
            int w = c.textWidth(SAMPLES[i]) + 14;
            int x = 4 + (int) Math.round(store.get("hud." + KEYS[i] + ".x", START[i][0]) * (width - w - 8));
            int y = 4 + (int) Math.round(store.get("hud." + KEYS[i] + ".y", START[i][1]) * (height - HEIGHT - 8));
            boxes[i] = new int[] {x, y, w, HEIGHT};
            Shapes.round(c, x, y, w, HEIGHT, 6, held == i ? 0xF2FFFFFF : 0xC8FFFFFF);
            Shapes.outline(c, x, y, w, HEIGHT, 6, held == i ? Theme.ACCENT : Theme.ACCENT_LIGHT);
            c.text(SAMPLES[i], x + 7, y + 5, Theme.TEXT);
        }

        int w = 210;
        int x = (width - w) / 2;
        int y = height / 2 - 33;
        Shapes.shadow(c, x, y, w, 66, 12);
        Shapes.round(c, x, y, w, 66, 12, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.centered(c, "Edit HUD layout", width / 2, y + 8, Theme.TEXT);
        Shapes.centered(c, "Drag the boxes. Info comes later.", width / 2, y + 21, Theme.MUTED);
        Shapes.round(c, width / 2 - 72, y + 39, 66, 18, 9, Theme.CARD);
        Shapes.centered(c, "Reset", width / 2 - 39, y + 44, Theme.ACCENT);
        Shapes.round(c, width / 2 + 6, y + 39, 66, 18, 9, Theme.ACCENT_LIGHT, Theme.ACCENT);
        Shapes.centered(c, "Done", width / 2 + 39, y + 44, Theme.ON_ACCENT);
    }

    public void down(double x, double y) {
        held = -1;
        button = buttonAt(x, y);
        for (int i = 0; i < KEYS.length && button < 0; i++) {
            int[] b = boxes[i];
            // a little extra room, because a drag starts after the finger has moved a bit
            if (x >= b[0] - 6 && x < b[0] + b[2] + 6 && y >= b[1] - 6 && y < b[1] + b[3] + 6) {
                held = i;
                grabX = x - b[0];
                grabY = y - b[1];
            }
        }
    }

    public void move(double x, double y) {
        if (held < 0) {
            return;
        }
        int w = boxes[held][2];
        double shareX = (x - grabX - 4) / Math.max(1, screenW - w - 8);
        double shareY = (y - grabY - 4) / Math.max(1, screenH - HEIGHT - 8);
        store.set("hud." + KEYS[held] + ".x", Math.max(0, Math.min(1, shareX)));
        store.set("hud." + KEYS[held] + ".y", Math.max(0, Math.min(1, shareY)));
    }

    public void up(double x, double y) {
        if (held >= 0) {
            store.save();
        } else if (button >= 0 && button == buttonAt(x, y)) {
            if (button == 0) {
                for (int i = 0; i < KEYS.length; i++) {
                    store.set("hud." + KEYS[i] + ".x", START[i][0]);
                    store.set("hud." + KEYS[i] + ".y", START[i][1]);
                }
                store.save();
            } else {
                done.run();
            }
        }
        held = -1;
        button = -1;
    }

    private int buttonAt(double x, double y) {
        double top = screenH / 2 - 33 + 36;
        if (y < top || y >= top + 26) {
            return -1;
        }
        if (x >= screenW / 2 - 76 && x < screenW / 2 - 2) {
            return 0;
        }
        return x >= screenW / 2 + 2 && x < screenW / 2 + 76 ? 1 : -1;
    }
}
