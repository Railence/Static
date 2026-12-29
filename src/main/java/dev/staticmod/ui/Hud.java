package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.List;

/** The info boxes shown while playing. The editor and the game draw them the same way. */
public final class Hud {
    public static final String[] KEYS = {"fps", "coords", "direction", "clock", "ping", "armor", "held",
            "s1", "s2", "s3", "s4", "s5", "s6", "s7", "s8"};
    /** From here on the boxes are the player's shortcut buttons. */
    public static final int FIRST_SHORTCUT = 7;
    public static final String[] COLOR_NAMES = {"Menu", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue",
            "Purple", "Pink", "White", "Rainbow"};
    static final String[] NAMES = {"FPS", "Coordinates", "Direction", "Clock", "Ping", "Armor", "Tool"};

    static final int GLASS = 0;
    static final int SOLID = 1;
    static final int CLEAR = 2;
    static final int TILE = 3;
    static final int NEON = 4;
    static final int ROUND = 5;
    static final String[] STYLES = {"Glass", "Solid", "Clear", "Tile", "Neon", "Round"};
    /** The style until the player picks one. */
    public static final int DEFAULT_STYLE = TILE;

    /** 0 follows the menu's colour, the last one cycles through every colour. */
    static final int[] COLORS = {0, 0xFFFF5563, 0xFFFF8C42, 0xFFFFD23F, 0xFF3DDC84, 0xFF2FD9E0,
            0xFF3B82FF, 0xFF9B6BFF, 0xFFFF6FB5, 0xFFF4F7FF, 0};
    static final int RAINBOW = COLORS.length - 1;

    static final int MIN_SIZE = 50;
    static final int MAX_SIZE = 200;

    /** Dark backing used by the styles that do not follow the menu's colour. */
    private static final int PLATE = 0xC4080B12;

    /**
     * One worn item. stack is the game's item (null in the editor), left is how much of it
     * remains from 0 to 1, label is the uses left or "".
     */
    public record Gear(Object stack, double left, String label) {
    }

    /** What one box shows: either text, or a list of items with what is left of each. warn turns it orange. */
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
    /** A shortcut button nobody has moved. */
    private static final double AUTO = -1;
    /** A shortcut button's width and height at normal size. */
    private static final int TILE_SIZE = 44;

    private static final String[][] ICONS = {
        {".........", ".......##", ".......##", "....##.##", "....##.##", ".##.##.##", ".##.##.##", ".##.##.##"},
        {"..####...", ".######..", "###..###.", "##....##.", ".##..##..", "..####...", "...##....", "........."},
        {"....#....", "...###...", "..#####..", "....#....", "....#....", "....#....", "....#....", "........."},
        {"..#####..", ".#..#..#.", "#...#...#", "#...###.#", "#.......#", ".#.....#.", "..#####..", "........."},
        {".#######.", "#.......#", "..#####..", ".#.....#.", "...###...", "..#...#..", "....#....", "........."},
        {"##.....##", "#########", "#########", ".#######.", ".#######.", ".#######.", ".#######.", "........."},
        {".#####...", "...####..", "....###..", "...#.##..", "..#...#..", ".#.....#.", "#........", "........."}};

    /** Shortcut pictures: send, type, key. */
    private static final String[][] ACTIONS = {
        {".#######.", "#########", "##.#.#.##", "#########", ".#######.", "..##.....", "..#......", "........."},
        {"......##.", ".....###.", "....###..", "...###...", "..###....", ".##......", ".........", "#########"},
        {".........", "#########", "#.#.#.#.#", "#########", "#.#####.#", "#########", ".........", "........."}};

    static String[] icon(HudEditor.Store store, int i) {
        if (i < FIRST_SHORTCUT) {
            return ICONS[i];
        }
        return ACTIONS[Math.max(0, Shortcuts.type(store, i - FIRST_SHORTCUT) - 1)];
    }

    /** A shortcut that does nothing yet has no button. */
    static boolean exists(HudEditor.Store store, int i) {
        return i < FIRST_SHORTCUT || Shortcuts.type(store, i - FIRST_SHORTCUT) != Shortcuts.EMPTY;
    }

    static String title(HudEditor.Store store, int i) {
        return i < FIRST_SHORTCUT ? NAMES[i] : Shortcuts.name(store, i - FIRST_SHORTCUT);
    }

    static Info sample(HudEditor.Store store, int i) {
        return i < FIRST_SHORTCUT ? SAMPLES[i] : Info.text(Shortcuts.name(store, i - FIRST_SHORTCUT));
    }

    // made once, because the HUD reads them every frame
    static final String[] X = keys("x", "x2");
    static final String[] Y = keys("y", "y2");
    static final String[] ON = keys("on");
    static final String[] SIZE = keys("size", "size2");
    /** -1 follows the style chosen for the whole HUD. */
    static final String[] LOOK = keys("look");
    static final String[] COLOR = keys("color");
    /** Items side by side instead of under each other. */
    static final String[] ROW = keys("row");
    /** 0 uses left, 1 percent, 2 bar only. */
    static final String[] NUMBERS = keys("numbers");

    /** Shortcut buttons changed shape in 1.7.0, so their place and size are saved under new names. */
    private static String[] keys(String end, String shortcutEnd) {
        String[] keys = keys(end);
        for (int i = FIRST_SHORTCUT; i < keys.length; i++) {
            keys[i] = "hud." + KEYS[i] + "." + shortcutEnd;
        }
        return keys;
    }

    private static String[] keys(String end) {
        String[] keys = new String[KEYS.length];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = "hud." + KEYS[i] + "." + end;
        }
        return keys;
    }

    private Hud() {
    }

    static boolean isGear(int i) {
        return i == 5 || i == 6;
    }

    static int style(HudEditor.Store store, int i) {
        int own = (int) store.get(LOOK[i], -1);
        int style = own >= 0 ? own : (int) store.get("hud.look", DEFAULT_STYLE);
        return style >= 0 && style < STYLES.length ? style : DEFAULT_STYLE;
    }

    static double size(HudEditor.Store store, int i) {
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, store.get(SIZE[i], 100))) / 100;
    }

    private static int colorIndex(HudEditor.Store store, int i) {
        int color = (int) store.get(COLOR[i], 0);
        return color >= 0 && color < COLORS.length ? color : 0;
    }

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

    private static int textLength(Canvas c, int i, String[] parts) {
        int length = 0;
        for (int p = 0; p < parts.length; p++) {
            length += c.textWidth(parts[p]) + (p + 1 < parts.length ? gap(i, p) : 0);
        }
        return length;
    }

    private static String label(Gear gear, int numbers) {
        return numbers == 0 ? gear.label() : numbers == 1 ? Math.round(gear.left() * 100) + "%" : "";
    }

    private static int widest(Canvas c, Info info, int numbers) {
        int widest = 0;
        for (Gear gear : info.gear()) {
            widest = Math.max(widest, c.textWidth(label(gear, numbers)));
        }
        return widest;
    }

    /** Width and height at normal size. */
    private static int[] natural(Canvas c, HudEditor.Store store, int i, Info info, int style) {
        if (i >= FIRST_SHORTCUT) {
            return new int[] {TILE_SIZE, TILE_SIZE};
        }
        if (info.gear() == null) {
            int text = textLength(c, i, parts(i, info.text()));
            return new int[] {text + (style == TILE ? 27 : style == ROUND ? 25 : 24), 16};
        }
        int n = info.gear().length;
        int numbers = (int) store.get(NUMBERS[i], 0);
        boolean plain = numbers == 2;
        if (store.get(ROW[i], 0) > 0) {
            int cell = plain ? 20 : Math.max(20, widest(c, info, numbers) + 6);
            int h = plain ? 23 : 33;
            return new int[] {style == TILE ? n * (cell + 1) - 1 : n * cell + 4, h};
        }
        if (style == TILE) {
            return new int[] {plain ? 20 : 29 + widest(c, info, numbers), n * 20 - 1};
        }
        return new int[] {plain ? 24 : 30 + widest(c, info, numbers), 4 + n * (plain ? 19 : 18)};
    }

    /** x, y, width, height of item i on the screen. */
    static int[] box(Canvas c, HudEditor.Store store, int i, Info info, int screenW, int screenH) {
        int[] natural = natural(c, store, i, info, style(store, i));
        double size = size(store, i);
        int w = (int) Math.round(natural[0] * size);
        int h = (int) Math.round(natural[1] * size);
        double shareX = store.get(X[i], i < FIRST_SHORTCUT ? START[i][0] : AUTO);
        double shareY = store.get(Y[i], i < FIRST_SHORTCUT ? START[i][1] : AUTO);
        if (shareX < 0 || shareY < 0) {
            int[] at = inRow(store, i, screenW);
            return new int[] {at[0], at[1], w, h};
        }
        int x = 4 + (int) Math.round(shareX * Math.max(0, screenW - w - 8));
        int y = 4 + (int) Math.round(shareY * Math.max(0, screenH - h - 8));
        return new int[] {x, y, w, h};
    }

    /**
     * The place of an unmoved button: centred rows along the top, the ones switched on first
     * and (only the editor shows them) the others below.
     */
    private static int[] inRow(HudEditor.Store store, int i, int screenW) {
        boolean on = store.get(ON[i], 0) > 0;
        int y = 4;
        List<Integer> row = new ArrayList<>();
        int width = 0;
        for (boolean group : new boolean[] {true, false}) {
            for (int j = FIRST_SHORTCUT; j < KEYS.length; j++) {
                if (!exists(store, j) || (store.get(ON[j], 0) > 0) != group) {
                    continue;
                }
                int side = (int) Math.round(TILE_SIZE * size(store, j));
                if (!row.isEmpty() && width + 4 + side > screenW - 8) {
                    if (row.contains(i)) {
                        return new int[] {rowStart(store, row, i, width, screenW), y};
                    }
                    y += tallest(store, row) + 4;
                    row.clear();
                    width = 0;
                }
                width += (row.isEmpty() ? 0 : 4) + side;
                row.add(j);
            }
            // switched-off buttons start a row of their own
            if (group && on && row.contains(i)) {
                break;
            }
            if (group && !row.isEmpty()) {
                y += tallest(store, row) + 4;
                row.clear();
                width = 0;
            }
        }
        return new int[] {row.contains(i) ? rowStart(store, row, i, width, screenW) : 4, y};
    }

    private static int rowStart(HudEditor.Store store, List<Integer> row, int i, int width, int screenW) {
        int x = (screenW - width) / 2;
        for (int j : row) {
            if (j == i) {
                break;
            }
            x += (int) Math.round(TILE_SIZE * size(store, j)) + 4;
        }
        return x;
    }

    private static int tallest(HudEditor.Store store, List<Integer> row) {
        int tallest = 0;
        for (int j : row) {
            tallest = Math.max(tallest, (int) Math.round(TILE_SIZE * size(store, j)));
        }
        return tallest;
    }

    /** The colours one box is drawn with. */
    private record Look(int style, int accent, int accent2, int onAccent, int text, int name) {
    }

    static int accent(HudEditor.Store store, int i) {
        return look(store, i).accent();
    }

    private static Look look(HudEditor.Store store, int i) {
        int style = style(store, i);
        int color = colorIndex(store, i);
        int accent;
        int accent2;
        if (color == 0) {
            accent = Theme.ACCENT;
            accent2 = Theme.ACCENT_2;
        } else if (color == RAINBOW) {
            float hue = (System.currentTimeMillis() % 6000) / 6000f + i * 0.08f;
            accent = Theme.BLACK | ColorPicker.rgb(hue % 1, 0.7f, 1);
            accent2 = Theme.BLACK | ColorPicker.rgb((hue + 0.12f) % 1, 0.7f, 1);
        } else {
            accent = COLORS[color];
            float[] hsv = ColorPicker.hsv(accent);
            accent2 = Theme.BLACK | ColorPicker.rgb((hsv[0] + 0.935f) % 1, hsv[1] * 0.95f, hsv[2] * 0.92f);
        }
        int onAccent = Theme.light(accent) < 0.62 ? Theme.WHITE : 0xFF0B1428;
        int text = style == GLASS ? Theme.TEXT : style == SOLID ? onAccent : style == NEON ? accent : Theme.WHITE;
        int name = style == SOLID ? onAccent & 0xB0FFFFFF
                : style == NEON ? 0xFFD5DBE8 : Shapes.mix(accent, style == GLASS ? Theme.TEXT : Theme.WHITE, 0.2);
        return new Look(style, accent, accent2, onAccent, text, name);
    }

    /** Text with a drop shadow when there is no box behind it. */
    private static void words(Canvas c, int style, String text, int x, int y, int color) {
        if (style == CLEAR) {
            c.text(text, x + 1, y + 1, 0xFF000000);
        }
        c.text(text, x, y, color);
    }

    private static void symbol(Canvas c, int style, String[] icon, int x, int y, int color) {
        if (style == CLEAR) {
            Shapes.icon(c, icon, x + 1, y + 1, 0xFF000000);
        }
        Shapes.icon(c, icon, x, y, color);
    }

    /** The shared backing of the Glass, Solid, Neon and Round styles. */
    private static void backing(Canvas c, Look look, int x, int y, int w, int h) {
        switch (look.style()) {
            case GLASS -> {
                Shapes.cutAcross(c, x, y, w, h, 5, Shapes.LEAN, Theme.CARD & 0xD8FFFFFF, Theme.CARD & 0xA8FFFFFF);
                // a blade on the left edge marks Static's boxes
                Shapes.rect(c, x, y + 5, 2, h - 5, look.accent());
            }
            case SOLID -> Shapes.cutAcross(c, x, y, w, h, 5, Shapes.LEAN, look.accent(), look.accent2());
            case NEON -> {
                c.glow(x + w / 2.0, y + h / 2.0, w * 1.7, h * 2.0, 0, look.accent() & 0x50FFFFFF);
                Shapes.cut(c, x, y, w, h, 5, Shapes.LEAN, 0xDC04050A);
                Shapes.cutEdge(c, x, y, w, h, 5, Shapes.LEAN, look.accent());
            }
            case ROUND -> Shapes.round(c, x, y, w, h, 8, 0xB0101218);
            default -> {
            }
        }
    }

    private static void line(Canvas c, Look look, int i, String[] icon, Info info, int x, int y, int w) {
        int style = look.style();
        int textAt = x + 19;
        if (style == TILE) {
            int tile = info.warn() ? Theme.WARN : look.accent();
            Shapes.cutAcross(c, x, y, 17, 16, 5, Shapes.TL, tile, info.warn() ? Theme.WARN : look.accent2());
            Shapes.cut(c, x + 17, y, w - 17, 16, 5, Shapes.BR, PLATE);
            symbol(c, style, icon, x + 4, y + 4, info.warn() ? 0xFF0B1428 : look.onAccent());
            textAt = x + 22;
        } else if (style == ROUND) {
            backing(c, look, x, y, w, 16);
            Shapes.circle(c, x + 2, y + 2, 12, info.warn() ? Theme.WARN : look.accent(),
                    info.warn() ? Theme.WARN : look.accent2());
            symbol(c, style, icon, x + 4, y + 4, info.warn() ? 0xFF0B1428 : look.onAccent());
            textAt = x + 18;
        } else {
            backing(c, look, x, y, w, 16);
            int color = info.warn() ? Theme.WARN : style == SOLID ? look.onAccent() : look.accent();
            symbol(c, style, icon, x + 6, y + 4, color);
        }
        String[] parts = parts(i, info.text());
        for (int p = 0; p < parts.length; p++) {
            int color = quiet(i, p) ? look.name() : info.warn() ? Theme.WARN : look.text();
            words(c, style, parts[p], textAt, y + 4, color);
            textAt += c.textWidth(parts[p]) + gap(i, p);
        }
    }

    /** The item itself, or a picture standing in for it in the editor. */
    private static void thing(Canvas c, Look look, int i, Gear gear, int x, int y) {
        if (gear.stack() == null) {
            int color = look.style() == SOLID || look.style() == TILE ? Theme.WHITE : look.accent();
            symbol(c, look.style(), ICONS[i], x + 4, y + 4, color);
        } else {
            c.item(gear.stack(), x, y);
        }
    }

    private static int wear(double left) {
        return left > 0.5 ? Theme.GOOD : left > 0.2 ? Theme.WARN : Theme.DANGER;
    }

    private static void bar(Canvas c, Gear gear, int x, int y, int w) {
        double left = Math.max(0, Math.min(1, gear.left()));
        Shapes.rect(c, x, y, w, 2, 0x90000000);
        Shapes.rect(c, x, y, Math.max(1, (int) Math.round(w * left)), 2, wear(left));
    }

    private static void items(Canvas c, Look look, HudEditor.Store store, int i, Info info, int x, int y,
            int w, int h) {
        int style = look.style();
        int numbers = (int) store.get(NUMBERS[i], 0);
        boolean plain = numbers == 2;
        boolean sideways = store.get(ROW[i], 0) > 0;
        if (style != TILE) {
            backing(c, look, x, y, w, h);
            if (style == SOLID) {
                // a dark plate keeps the warning colours readable on the bright box
                Shapes.rect(c, x + 3, y + 3, w - 6, h - 6, 0x80000818);
            }
        }
        // healthy gear keeps a calm colour, so only worn pieces catch the eye
        int healthy = style == GLASS ? Theme.TEXT : style == NEON ? look.accent() : Theme.WHITE;
        int n = info.gear().length;
        int cell = sideways ? (style == TILE ? (w + 1) / n - 1 : (w - 4) / n) : 0;
        for (int k = 0; k < n; k++) {
            Gear gear = info.gear()[k];
            String label = label(gear, numbers);
            int color = gear.left() > 0.5 ? healthy : wear(gear.left());
            if (sideways) {
                int at = style == TILE ? x + k * (cell + 1) : x + 2 + k * cell;
                if (style == TILE) {
                    Shapes.cut(c, at, y, cell, 20, 5, Shapes.TL, look.accent() & 0xB4FFFFFF, look.accent2() & 0xB4FFFFFF);
                    Shapes.cut(c, at, y + 20, cell, h - 20, 3, Shapes.BR, PLATE);
                }
                thing(c, look, i, gear, at + (cell - 16) / 2, y + 2);
                if (!plain) {
                    words(c, style, label, at + (cell - c.textWidth(label)) / 2, y + 21, color);
                }
                bar(c, gear, at + 2, plain ? y + 20 : y + 30, cell - 4);
                continue;
            }
            if (style == TILE) {
                int top = y + k * 20;
                Shapes.cutAcross(c, x, top, 20, 19, 5, Shapes.TL,
                        look.accent() & 0xB4FFFFFF, look.accent2() & 0xB4FFFFFF);
                thing(c, look, i, gear, x + 2, top + 1);
                if (plain) {
                    bar(c, gear, x + 2, top + 16, 16);
                } else {
                    Shapes.cut(c, x + 20, top, w - 20, 19, 5, Shapes.BR, PLATE);
                    words(c, style, label, x + 24, top + 4, color);
                    bar(c, gear, x + 24, top + 14, w - 29);
                }
            } else {
                int top = y + 2 + k * (plain ? 19 : 18);
                if (plain) {
                    thing(c, look, i, gear, x + 4, top);
                    bar(c, gear, x + 4, top + 16, 16);
                } else {
                    thing(c, look, i, gear, x + 5, top + 1);
                    words(c, style, label, x + 25, top + 3, color);
                    bar(c, gear, x + 25, top + 13, w - 30);
                }
            }
        }
    }

    /** An icon with every pixel drawn twice as big or more. */
    private static void big(Canvas c, String[] rows, int x, int y, int scale, int color) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) == '#') {
                    Shapes.rect(c, x + column * scale, y + row * scale, scale, scale, color);
                }
            }
        }
    }

    /** A name on one line, or on two when it is too long for one. */
    private static String[] lines(Canvas c, String name, int width) {
        if (c.textWidth(name) <= width) {
            return new String[] {name};
        }
        int cut = name.lastIndexOf(' ');
        while (cut > 0 && c.textWidth(name.substring(0, cut)) > width) {
            cut = name.lastIndexOf(' ', cut - 1);
        }
        if (cut <= 0) {
            cut = name.length() - 1;
            while (cut > 1 && c.textWidth(name.substring(0, cut)) > width) {
                cut--;
            }
        }
        return new String[] {name.substring(0, cut), Shapes.fit(c, name.substring(cut).trim(), width)};
    }

    /** A shortcut as a big button: its picture with its name under it, in the box's style and colour. */
    static void tile(Canvas c, HudEditor.Store store, int slot, int x, int y, int w, int h) {
        int i = FIRST_SHORTCUT + slot;
        Look look = look(store, i);
        int corners = Shapes.TL | Shapes.BR;
        int symbol = look.accent();
        int text = Theme.WHITE;
        switch (look.style()) {
            case TILE, SOLID -> {
                if (look.style() == TILE) {
                    // a darker edge underneath makes it look like a key that can be pushed
                    Shapes.cut(c, x, y + 3, w, h - 3, 9, corners, Shapes.mix(look.accent2(), 0xFF000000, 0.45));
                    Shapes.cut(c, x, y, w, h - 3, 9, corners, look.accent(), look.accent2());
                } else {
                    Shapes.cutAcross(c, x, y, w, h, 9, corners, look.accent(), look.accent2());
                }
                symbol = look.onAccent();
                text = look.onAccent();
            }
            case GLASS -> {
                Shapes.cut(c, x, y, w, h, 9, corners, Theme.CARD & 0xD8FFFFFF, Theme.CARD & 0xA8FFFFFF);
                Shapes.rect(c, x, y + h - 3, w - 9, 3, look.accent());
                text = Theme.TEXT;
            }
            case NEON -> {
                c.glow(x + w / 2.0, y + h / 2.0, w * 1.7, h * 1.7, 0, look.accent() & 0x50FFFFFF);
                Shapes.cut(c, x, y, w, h, 9, corners, 0xDC04050A);
                Shapes.cutEdge(c, x, y, w, h, 9, corners, look.accent());
                text = look.accent();
            }
            case ROUND -> Shapes.round(c, x, y, w, h, 8, 0xB0101218);
            default -> {
            }
        }
        String[] icon = icon(store, i);
        String[] name = lines(c, Shortcuts.name(store, slot), w - 4);
        int scale = 2;
        int iconW = icon[0].length() * scale;
        // the picture and the name are centred together
        int content = 8 * scale + (name.length == 1 ? 12 : 19);
        int top = y + (h - content) / 2;
        if (look.style() == CLEAR) {
            big(c, icon, x + (w - iconW) / 2 + 1, top + 1, scale, 0xFF000000);
        }
        big(c, icon, x + (w - iconW) / 2, top, scale, symbol);
        int line = top + 8 * scale + (name.length == 1 ? 5 : 3);
        for (String part : name) {
            words(c, look.style(), part, x + (w - c.textWidth(part)) / 2, line, text);
            line += 9;
        }
    }

    static void resetBox(HudEditor.Store store, int i) {
        store.set(X[i], i < FIRST_SHORTCUT ? START[i][0] : AUTO);
        store.set(Y[i], i < FIRST_SHORTCUT ? START[i][1] : AUTO);
        store.set(SIZE[i], 100);
        store.set(LOOK[i], -1);
        store.set(COLOR[i], 0);
        store.set(ROW[i], 0);
        store.set(NUMBERS[i], 0);
    }

    /** b is what box() returned for the same item. */
    static void item(Canvas c, HudEditor.Store store, int i, Info info, int[] b) {
        Look look = look(store, i);
        int[] natural = natural(c, store, i, info, look.style());
        double size = size(store, i);
        if (size != 1) {
            c.zoom(size, b[0], b[1]);
        }
        if (i >= FIRST_SHORTCUT) {
            tile(c, store, i - FIRST_SHORTCUT, b[0], b[1], natural[0], natural[1]);
        } else if (info.gear() == null) {
            line(c, look, i, icon(store, i), info, b[0], b[1], natural[0]);
        } else {
            items(c, look, store, i, info, b[0], b[1], natural[0], natural[1]);
        }
        if (size != 1) {
            c.unzoom();
        }
    }

    /** infos follows KEYS; null means that item is not shown right now. */
    public static void draw(Canvas c, HudEditor.Store store, Info[] infos, int screenW, int screenH) {
        draw(c, store, infos, screenW, screenH, null);
    }

    /** The same, and remembers in boxes where each item went, so fingers can find the buttons. */
    public static void draw(Canvas c, HudEditor.Store store, Info[] infos, int screenW, int screenH, int[][] boxes) {
        for (int i = 0; i < infos.length; i++) {
            int[] box = infos[i] == null ? null : box(c, store, i, infos[i], screenW, screenH);
            if (boxes != null) {
                boxes[i] = box;
            }
            if (box != null) {
                item(c, store, i, infos[i], box);
            }
        }
    }
}
