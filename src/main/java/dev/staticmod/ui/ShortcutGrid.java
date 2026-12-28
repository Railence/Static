package dev.staticmod.ui;

/** The list of all shortcuts, two beside each other. */
public record ShortcutGrid(int x, int y, int w, int h) {
    public static final int EDIT = Shortcuts.COUNT;
    public static final int CLOSE = Shortcuts.COUNT + 1;
    /** Inside the panel but not on a button. */
    public static final int NOTHING = -2;
    public static final int OUTSIDE = -1;
    private static final int HEADER = 30;
    private static final int ROW = 26;
    private static final int FOOTER = 28;

    public static ShortcutGrid centred(int width, int height) {
        int w = Math.min(width - 12, 290);
        int h = HEADER + ROW * (Shortcuts.COUNT / 2) + FOOTER;
        return new ShortcutGrid((width - w) / 2, (height - h) / 2, w, h);
    }

    private int tileWidth() {
        return (w - 24) / 2;
    }

    private int tileX(int slot) {
        return x + 8 + (slot % 2) * (tileWidth() + 8);
    }

    private int tileY(int slot) {
        return y + HEADER + (slot / 2) * ROW;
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
            if (px >= tileX(i) && px < tileX(i) + tileWidth() && py >= tileY(i) && py < tileY(i) + ROW - 3) {
                return i;
            }
        }
        if (py >= y + h - FOOTER && px < x + 110) {
            return EDIT;
        }
        return NOTHING;
    }

    public void draw(Canvas c, HudEditor.Store store, boolean editing, int pressed) {
        Shapes.cut(c, x, y, w, h, 12, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x, y, w, h, 12, Shapes.TR | Shapes.BL, Theme.EDGE);
        c.title(editing ? "Edit Shortcuts" : "Shortcuts", x + 10, y + 10, Theme.TEXT);
        Shapes.cut(c, x + w - 26, y + 6, 20, 18, 6, Shapes.LEAN, Theme.TRACK);
        Shapes.centered(c, "X", x + w - 16, y + 11, Theme.TEXT);
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            int left = tileX(i);
            int top = tileY(i);
            int wide = tileWidth();
            boolean set = Shortcuts.type(store, i) != Shortcuts.EMPTY;
            boolean on = pressed == i;
            int accent = Hud.accent(store, Hud.FIRST_SHORTCUT + i);
            Shapes.cut(c, left, top, wide, ROW - 3, 7, Shapes.LEAN, on ? Theme.ACCENT_PALE : Theme.TRACK);
            if (set) {
                Shapes.rect(c, left, top + 7, 3, ROW - 10, accent);
                Shapes.icon(c, Hud.icon(store, Hud.FIRST_SHORTCUT + i), left + 8, top + 7, accent);
                c.text(Shapes.fit(c, Shortcuts.name(store, i), wide - 26), left + 21, top + 8, Theme.TEXT);
            } else {
                Shapes.centered(c, "+ Add", left + wide / 2, top + 8, Theme.FAINT);
            }
            if (editing) {
                Shapes.cutEdge(c, left, top, wide, ROW - 3, 7, Shapes.LEAN, Theme.ACCENT);
            }
        }
        int top = y + h - FOOTER + 4;
        if (editing) {
            Shapes.cutAcross(c, x + 8, top, 96, 18, 6, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        } else {
            Shapes.cut(c, x + 8, top, 96, 18, 6, Shapes.LEAN, Theme.TRACK);
        }
        Shapes.centered(c, editing ? "Finish" : "Edit", x + 56, top + 5, editing ? Theme.ON_ACCENT : Theme.TEXT);
        c.text(Shapes.fit(c, editing ? "Tap one to change it" : "Tap one to use it", w - 122), x + 114, top + 5,
                Theme.MUTED);
    }
}
