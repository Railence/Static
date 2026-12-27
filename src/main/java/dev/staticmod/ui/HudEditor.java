package dev.staticmod.ui;

/** Drag boxes to choose where HUD items sit. */
public final class HudEditor {
    public interface Store {
        double get(String key, double fallback);

        void set(String key, double value);

        void save();
    }

    private final Store store;
    private final Runnable done;
    private final int[][] boxes = new int[Hud.KEYS.length][4];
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
        Shapes.rect(c, 0, 0, width, height, 0x80000308);

        int style = (int) store.get("hud.style", 0);
        for (int i = 0; i < Hud.KEYS.length; i++) {
            boxes[i] = Hud.box(c, store, i, Hud.SAMPLES[i], width, height);
            int[] b = boxes[i];
            Hud.item(c, style, i, Hud.SAMPLES[i], b);
            Shapes.cutEdge(c, b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, 6, Shapes.LEAN, held == i ? Theme.ACCENT : Theme.EDGE);
        }

        int w = 210;
        int x = (width - w) / 2;
        int y = height / 2 - 33;
        Shapes.cut(c, x, y, w, 66, 10, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x, y, w, 66, 10, Shapes.TR | Shapes.BL, Theme.EDGE);
        c.title("Edit HUD Layout", width / 2 - c.titleWidth("Edit HUD Layout") / 2, y + 8, Theme.TEXT);
        Shapes.centered(c, "Drag the boxes where you want.", width / 2, y + 23, Theme.MUTED);
        Shapes.cut(c, width / 2 - 72, y + 39, 66, 18, 7, Shapes.LEAN, Theme.TRACK);
        Shapes.centered(c, "Reset", width / 2 - 39, y + 44, Theme.TEXT);
        Shapes.cutAcross(c, width / 2 + 6, y + 39, 66, 18, 7, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        Shapes.centered(c, "Done", width / 2 + 39, y + 44, Theme.ON_ACCENT);
    }

    public void down(double x, double y) {
        held = -1;
        button = buttonAt(x, y);
        for (int i = 0; i < Hud.KEYS.length && button < 0; i++) {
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
        double shareY = (y - grabY - 4) / Math.max(1, screenH - boxes[held][3] - 8);
        store.set("hud." + Hud.KEYS[held] + ".x", Math.max(0, Math.min(1, shareX)));
        store.set("hud." + Hud.KEYS[held] + ".y", Math.max(0, Math.min(1, shareY)));
    }

    /** Returns the button that was pressed (0 Reset, 1 Done), or -1. */
    public int up(double x, double y) {
        int pressed = -1;
        if (held >= 0) {
            store.save();
        } else if (button >= 0 && button == buttonAt(x, y)) {
            pressed = button;
            if (button == 0) {
                for (int i = 0; i < Hud.KEYS.length; i++) {
                    store.set("hud." + Hud.KEYS[i] + ".x", Hud.START[i][0]);
                    store.set("hud." + Hud.KEYS[i] + ".y", Hud.START[i][1]);
                }
                store.save();
            } else {
                done.run();
            }
        }
        held = -1;
        button = -1;
        return pressed;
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
