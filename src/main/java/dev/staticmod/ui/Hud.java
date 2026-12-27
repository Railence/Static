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

    /** What one box shows: either text, or items with a bar under each. warn turns the icon orange. */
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
        Info.gear(new Gear(null, 1, ""), new Gear(null, 0.7, ""), new Gear(null, 0.4, ""), new Gear(null, 0.15, "")),
        Info.gear(new Gear(null, 0.6, "120"))};
    static final double[][] START =
            {{0, 0.02}, {0, 0.11}, {0, 0.20}, {1, 0.02}, {1, 0.11}, {1, 0.52}, {1, 0.66}};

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

    /** x, y, width, height of item i. */
    static int[] box(Canvas c, HudEditor.Store store, int i, Info info, int screenW, int screenH) {
        int w;
        int h;
        if (info.gear() == null) {
            w = c.textWidth(info.text()) + 24;
            h = 16;
        } else {
            w = 6;
            for (Gear gear : info.gear()) {
                w += 18 + (gear.label().isEmpty() ? 0 : c.textWidth(gear.label()) + 4);
            }
            h = 26;
        }
        int x = 4 + (int) Math.round(store.get(X_KEYS[i], START[i][0]) * (screenW - w - 8));
        int y = 4 + (int) Math.round(store.get(Y_KEYS[i], START[i][1]) * (screenH - h - 8));
        return new int[] {x, y, w, h};
    }

    /** style: 0 glass, 1 solid colour, 2 no box. */
    static void item(Canvas c, int style, int i, Info info, int[] b) {
        int x = b[0];
        int y = b[1];
        int text = style == 1 ? Theme.ON_ACCENT : style == 2 ? Theme.WHITE : Theme.TEXT;
        int icon = info.warn() ? Theme.WARN : style == 0 ? Theme.ACCENT : text;
        if (style == 0) {
            Shapes.cutAcross(c, x, y, b[2], b[3], 5, Shapes.LEAN, Theme.CARD, Theme.CARD & 0x70FFFFFF);
            // a short blade on the left edge marks Static's boxes
            Shapes.rect(c, x, y + 5, 2, b[3] - 5, Theme.ACCENT);
        } else if (style == 1) {
            Shapes.cutAcross(c, x, y, b[2], b[3], 5, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        }
        if (info.gear() == null) {
            if (style == 2) {
                Shapes.icon(c, ICONS[i], x + 7, y + 5, 0xFF000000);
                c.text(info.text(), x + 20, y + 5, 0xFF000000);
            }
            Shapes.icon(c, ICONS[i], x + 6, y + 4, icon);
            c.text(info.text(), x + 19, y + 4, text);
            return;
        }
        int at = x + 4;
        for (Gear gear : info.gear()) {
            if (gear.stack() == null) {
                Shapes.icon(c, ICONS[i], at + 4, y + 6, icon);
            } else {
                c.item(gear.stack(), at, y + 2);
            }
            double left = Math.max(0, Math.min(1, gear.left()));
            int color = left > 0.5 ? Theme.GOOD : left > 0.2 ? Theme.WARN : Theme.DANGER;
            Shapes.rect(c, at + 1, y + 21, 14, 2, 0x80000000);
            Shapes.rect(c, at + 1, y + 21, Math.max(1, (int) Math.round(14 * left)), 2, color);
            at += 18;
            if (!gear.label().isEmpty()) {
                if (style == 2) {
                    c.text(gear.label(), at + 2, y + 10, 0xFF000000);
                }
                c.text(gear.label(), at + 1, y + 9, text);
                at += c.textWidth(gear.label()) + 4;
            }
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
