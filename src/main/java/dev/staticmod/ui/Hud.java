package dev.staticmod.ui;

/** The info boxes shown while playing. The editor and the game draw them the same way. */
public final class Hud {
    public static final String[] KEYS = {"fps", "coords", "direction", "clock", "ping", "armor", "held"};

    /**
     * One worn item. stack is the game's item (null in the editor), left is how much of it
     * remains from 0 to 1, label is the text beside it or "".
     */
    public record Gear(Object stack, double left, String label) {
    }

    /** What one box shows: either text, or a list of items with what is left of each. warn turns the icon orange. */
    public record Info(String text, Gear[] gear, boolean warn) {
        public static Info text(String text) {
            return new Info(text, null, false);
        }

        public static Info gear(Gear... gear) {
            return new Info("", gear, false);
        }
    }

    static final Info[] SAMPLES = {
        Info.text("60 FPS"), Info.text("120  64  -30"), Info.text("North"), Info.text("12:30"), Info.text("42 ms"),
        Info.gear(new Gear(null, 1, "363"), new Gear(null, 0.7, "370"), new Gear(null, 0.4, "198"), new Gear(null, 0.12, "23")),
        Info.gear(new Gear(null, 0.6, "937"))};
    static final double[][] START =
            {{0, 0.02}, {0, 0.11}, {0, 0.20}, {1, 0.02}, {1, 0.11}, {1, 0.48}, {1, 0.82}};

    private static final String[][] ICONS = {
        {".........", ".......##", ".......##", "....##.##", "....##.##", ".##.##.##", ".##.##.##", ".##.##.##"},
        {"..####...", ".######..", "###..###.", "##....##.", ".##..##..", "..####...", "...##....", "........."},
        {"....#....", "...###...", "..#####..", "....#....", "....#....", "....#....", "....#....", "........."},
        {"..#####..", ".#..#..#.", "#...#...#", "#...###.#", "#.......#", ".#.....#.", "..#####..", "........."},
        {".#######.", "#.......#", "..#####..", ".#.....#.", "...###...", "..#...#..", "....#....", "........."},
        {"##.....##", "#########", "#########", ".#######.", ".#######.", ".#######.", ".#######.", "........."},
        {".#####...", "...####..", "....###..", "...#.##..", "..#...#..", ".#.....#.", "#........", "........."}};

    private static final String[] X_KEYS = new String[KEYS.length];
    private static final String[] Y_KEYS = new String[KEYS.length];

    static {
        for (int i = 0; i < KEYS.length; i++) {
            X_KEYS[i] = "hud." + KEYS[i] + ".x";
            Y_KEYS[i] = "hud." + KEYS[i] + ".y";
        }
    }

    private Hud() {
    }

    /** Height of one row in an item list. */
    private static final int ROW = 18;

    /**
     * A text box is drawn as pieces: the value stands out, names and units are quieter.
     * Returns each piece's words; quiet() says which ones are names or units.
     */
    private static String[] parts(int i, String text) {
        if (KEYS[i].equals("coords")) {
            String[] at = text.trim().split("\\s+");
            if (at.length == 3) {
                return new String[] {"X", at[0], "Y", at[1], "Z", at[2]};
            }
        }
        int space = text.lastIndexOf(' ');
        if (space > 0 && (KEYS[i].equals("fps") || KEYS[i].equals("ping"))) {
            return new String[] {text.substring(0, space), text.substring(space + 1)};
        }
        return new String[] {text};
    }

    private static boolean quiet(int i, int part) {
        return KEYS[i].equals("coords") ? part % 2 == 0 : part == 1;
    }

    /** Space after a piece: wider between the three coordinates. */
    private static int gap(int i, int part) {
        return KEYS[i].equals("coords") && part % 2 == 1 ? 8 : 3;
    }

    /** x, y, width, height of item i. */
    static int[] box(Canvas c, HudEditor.Store store, int i, Info info, int screenW, int screenH) {
        int w;
        int h;
        if (info.gear() == null) {
            String[] parts = parts(i, info.text());
            w = 24;
            for (int p = 0; p < parts.length; p++) {
                w += c.textWidth(parts[p]) + (p + 1 < parts.length ? gap(i, p) : 0);
            }
            h = 16;
        } else {
            int widest = 14;
            for (Gear gear : info.gear()) {
                widest = Math.max(widest, c.textWidth(gear.label()));
            }
            w = 30 + widest;
            h = 4 + ROW * info.gear().length;
        }
        int x = 4 + (int) Math.round(store.get(X_KEYS[i], START[i][0]) * (screenW - w - 8));
        int y = 4 + (int) Math.round(store.get(Y_KEYS[i], START[i][1]) * (screenH - h - 8));
        return new int[] {x, y, w, h};
    }

    /** Text with a drop shadow when there is no box behind it. */
    private static void words(Canvas c, int style, String text, int x, int y, int color) {
        if (style == 2) {
            c.text(text, x + 1, y + 1, 0xFF000000);
        }
        c.text(text, x, y, color);
    }

    /** style: 0 glass, 1 solid colour, 2 no box. */
    static void item(Canvas c, int style, int i, Info info, int[] b) {
        int x = b[0];
        int y = b[1];
        int text = style == 1 ? Theme.ON_ACCENT : style == 2 ? Theme.WHITE : Theme.TEXT;
        int name = style == 0 ? Theme.ACCENT_LIGHT : style == 1 ? Theme.ON_ACCENT & 0xB0FFFFFF : 0xFFAFC4E8;
        int icon = info.warn() ? Theme.WARN : style == 0 ? Theme.ACCENT : text;
        if (style == 0) {
            Shapes.cutAcross(c, x, y, b[2], b[3], 5, Shapes.LEAN, Theme.CARD & 0xD8FFFFFF, Theme.CARD & 0xA8FFFFFF);
            // a blade on the left edge marks Static's boxes
            Shapes.rect(c, x, y + 5, 2, b[3] - 5, Theme.ACCENT);
        } else if (style == 1) {
            Shapes.cutAcross(c, x, y, b[2], b[3], 5, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        }
        if (info.gear() == null) {
            if (style == 2) {
                Shapes.icon(c, ICONS[i], x + 7, y + 5, 0xFF000000);
            }
            Shapes.icon(c, ICONS[i], x + 6, y + 4, icon);
            String[] parts = parts(i, info.text());
            int at = x + 19;
            for (int p = 0; p < parts.length; p++) {
                int color = quiet(i, p) ? name : info.warn() ? Theme.WARN : text;
                words(c, style, parts[p], at, y + 4, color);
                at += c.textWidth(parts[p]) + gap(i, p);
            }
            return;
        }
        if (style == 1) {
            // a dark plate keeps the warning colours readable on the bright box
            Shapes.rect(c, x + 23, y + 3, b[2] - 26, b[3] - 6, 0x90000818);
        }
        int top = y + 2;
        for (Gear gear : info.gear()) {
            if (gear.stack() == null) {
                Shapes.icon(c, ICONS[i], x + 9, top + 4, icon);
            } else {
                c.item(gear.stack(), x + 5, top + 1);
            }
            double left = Math.max(0, Math.min(1, gear.left()));
            int color = left > 0.5 ? Theme.GOOD : left > 0.2 ? Theme.WARN : Theme.DANGER;
            // healthy gear keeps the plain text colour, so only worn pieces catch the eye
            words(c, style, gear.label(), x + 25, top + 3, left > 0.5 ? style == 1 ? Theme.WHITE : text : color);
            int bar = b[2] - 30;
            Shapes.rect(c, x + 25, top + 13, bar, 2, 0x80000000);
            Shapes.rect(c, x + 25, top + 13, Math.max(1, (int) Math.round(bar * left)), 2, color);
            top += ROW;
        }
    }

    /** infos follows KEYS; null means that item is not shown right now. */
    public static void draw(Canvas c, HudEditor.Store store, Info[] infos, int screenW, int screenH) {
        int style = (int) store.get("hud.style", 0);
        for (int i = 0; i < KEYS.length; i++) {
            if (infos[i] != null) {
                item(c, style, i, infos[i], box(c, store, i, infos[i], screenW, screenH));
            }
        }
    }
}
