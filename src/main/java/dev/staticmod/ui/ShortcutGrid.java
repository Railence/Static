package dev.staticmod.ui;

/** The list of all shortcuts as big square buttons, four beside each other. */
public record ShortcutGrid(int x, int y, int w, int h) {
    public static final int EDIT = Shortcuts.COUNT;
    public static final int CLOSE = Shortcuts.COUNT + 1;
    /** Inside the panel but not on a button. */
    public static final int NOTHING = -2;
    public static final int OUTSIDE = -1;
    private static final int COLUMNS = 4;
    private static final int HEADER = 28;
    private static final int TILE = 52;
    private static final int GAP = 6;
    private static final int FOOTER = 28;

    public static ShortcutGrid centred(int width, int height) {
        int w = Math.min(width - 12, 280);
        int h = HEADER + 2 * (TILE + GAP) + FOOTER;
        return new ShortcutGrid((width - w) / 2, (height - h) / 2, w, h);
    }

    private int tileWidth() {
        return (w - 16 - (COLUMNS - 1) * GAP) / COLUMNS;
    }

    private int tileX(int slot) {
        return x + 8 + (slot % COLUMNS) * (tileWidth() + GAP);
    }

    private int tileY(int slot) {
        return y + HEADER + (slot / COLUMNS) * (TILE + GAP);
    }

    /** A shortcut's number, EDIT, CLOSE, NOTHING or OUTSIDE. */
    public int hit(double px, double py) {
        if (px < x || px >= x + w || py < y || py >= y + h) {
            return OUTSIDE;
        }
        if (px >= x + w - 30 && py < y + HEADER - 2) {
            return CLOSE;
        }
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            if (px >= tileX(i) && px < tileX(i) + tileWidth() && py >= tileY(i) && py < tileY(i) + TILE) {
                return i;
            }
        }
        if (py >= y + h - FOOTER && px < x + 110) {
            return EDIT;
        }
        return NOTHING;
    }

    public void draw(Canvas c, HudEditor.Store store, int pressed) {
        Shapes.cut(c, x, y, w, h, 12, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x, y, w, h, 12, Shapes.TR | Shapes.BL, Theme.EDGE);
        c.title("Shortcuts", x + 10, y + 9, Theme.TEXT);
        Shapes.cut(c, x + w - 26, y + 5, 20, 18, 6, Shapes.LEAN, Theme.TRACK);
        Shapes.centered(c, "X", x + w - 16, y + 10, Theme.TEXT);
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            int left = tileX(i);
            int top = tileY(i);
            int wide = tileWidth();
            if (Shortcuts.type(store, i) != Shortcuts.EMPTY) {
                Hud.tile(c, store, i, left, top, wide, TILE);
            } else {
                Shapes.cut(c, left, top, wide, TILE, 9, Shapes.TL | Shapes.BR, Theme.RAISED);
                Shapes.centered(c, "+", left + wide / 2, top + 16, Theme.FAINT);
                Shapes.centered(c, "New", left + wide / 2, top + 29, Theme.FAINT);
            }
            if (pressed == i) {
                Shapes.cutEdge(c, left - 2, top - 2, wide + 4, TILE + 4, 10, Shapes.TL | Shapes.BR, Theme.WHITE);
            }
        }
        int top = y + h - FOOTER + 4;
        Shapes.cut(c, x + 8, top, 96, 18, 6, Shapes.LEAN, Theme.TRACK);
        Shapes.centered(c, "Edit", x + 56, top + 5, Theme.TEXT);
        c.text(Shapes.fit(c, "Tap one to use it", w - 122), x + 114, top + 5, Theme.MUTED);
    }
}
