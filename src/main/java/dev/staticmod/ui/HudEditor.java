package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.List;

/** Drag boxes where they should sit; tap one to change its size, style and colour. */
public final class HudEditor {
    public interface Store {
        double get(String key, double fallback);

        void set(String key, double value);

        void save();

        default String text(String key, String fallback) {
            return fallback;
        }

        default void setText(String key, String value) {
        }
    }

    private static final String[] SNAPS = {"Off", "Lines", "Fine Grid", "Big Grid"};
    private static final String[] NUMBER_NAMES = {"Uses", "Percent", "None"};
    private static final int[] GRID = {0, 0, 6, 12};
    /** How close a box has to be to a line before it jumps onto it. */
    private static final int PULL = 5;
    private static final int WIDTH = 230;

    private record Button(String id, int x, int y, int w, int h) {
        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final Store store;
    private final Runnable done;
    private final int[][] boxes = new int[Hud.KEYS.length][4];
    private final List<Button> buttons = new ArrayList<>();
    private Button area;
    private int held = -1;
    private int selected = -1;
    private String pressed;
    private boolean dragging;
    private boolean empty;
    private boolean sure;
    private double downX;
    private double downY;
    private double grabX;
    private double grabY;
    private int screenW;
    private int screenH;
    private int guideX = -1;
    private int guideY = -1;

    public HudEditor(Store store, Runnable done) {
        this.store = store;
        this.done = done;
    }

    public void draw(Canvas c, int width, int height) {
        screenW = width;
        screenH = height;
        Shapes.rect(c, 0, 0, width, height, 0x90000308);
        int snap = snap();
        if (dragging && GRID[snap] > 0) {
            for (int x = 4; x < width; x += GRID[snap] * 2) {
                Shapes.rect(c, x, 0, 1, height, 0x14FFFFFF);
            }
            for (int y = 4; y < height; y += GRID[snap] * 2) {
                Shapes.rect(c, 0, y, width, 1, 0x14FFFFFF);
            }
        }

        for (int i = 0; i < Hud.KEYS.length; i++) {
            if (!Hud.exists(store, i)) {
                boxes[i] = new int[] {-1000, -1000, 0, 0};
                continue;
            }
            Hud.Info sample = Hud.sample(store, i);
            boxes[i] = Hud.box(c, store, i, sample, width, height);
            int[] b = boxes[i];
            // boxes that are switched off show faded
            c.alpha(on(i) ? 1 : 0.55);
            Hud.item(c, store, i, sample, b);
            c.alpha(1);
            if (selected == i) {
                Shapes.cutEdge(c, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6, 6, Shapes.LEAN, Theme.WHITE);
            } else {
                Shapes.cutEdge(c, b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, 6, Shapes.LEAN, Theme.EDGE);
            }
        }

        if (dragging && guideX >= 0) {
            Shapes.rect(c, guideX, 0, 1, height, Theme.ACCENT);
        }
        if (dragging && guideY >= 0) {
            Shapes.rect(c, 0, guideY, width, 1, Theme.ACCENT);
        }

        buttons.clear();
        area = null;
        // the panel gets out of the way while a box is being moved
        if (!dragging) {
            if (selected < 0) {
                mainPanel(c);
            } else {
                boxPanel(c, selected);
            }
        }
    }

    private void frame(Canvas c, int x, int y, int h, String title) {
        area = new Button("panel", x, y, WIDTH, h);
        Shapes.cut(c, x, y, WIDTH, h, 10, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, x, y, WIDTH, h, 10, Shapes.TR | Shapes.BL, Theme.EDGE);
        c.title(title, x + WIDTH / 2 - c.titleWidth(title) / 2, y + 8, Theme.TEXT);
    }

    private void button(Canvas c, String id, String text, int x, int y, int w, boolean main) {
        buttons.add(new Button(id, x, y, w, 17));
        if (main) {
            Shapes.cutAcross(c, x, y, w, 17, 6, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
        } else {
            Shapes.cut(c, x, y, w, 17, 6, Shapes.LEAN, Theme.TRACK);
        }
        Shapes.centered(c, Shapes.fit(c, text, w - 4), x + w / 2, y + 5, main ? Theme.ON_ACCENT : Theme.TEXT);
    }

    private void mainPanel(Canvas c) {
        int x = (screenW - WIDTH) / 2;
        int y = screenH / 2 - 38;
        frame(c, x, y, 76, "Edit HUD Layout");
        Shapes.centered(c, "Tap a box to change it. Drag to move.", x + WIDTH / 2, y + 23, Theme.MUTED);
        Shapes.centered(c, "Faded boxes are switched off.", x + WIDTH / 2, y + 34, Theme.FAINT);
        button(c, "snap", "Snap: " + SNAPS[snap()], x + 8, y + 51, 100, false);
        button(c, "reset", sure ? "Sure?" : "Reset All", x + 113, y + 51, 60, false);
        button(c, "done", "Done", x + 178, y + 51, 44, true);
    }

    /** Where the panel for box i goes: the first spot that leaves the box visible. */
    private int[] place(int i, int h) {
        int[] b = boxes[i];
        int cx = (screenW - WIDTH) / 2;
        int cy = (screenH - h) / 2;
        int right = screenW - WIDTH - 4;
        int bottom = screenH - h - 4;
        int[][] spots = {{cx, cy}, {right, cy}, {4, cy}, {cx, bottom}, {cx, 4}, {right, bottom}, {4, bottom}};
        for (int[] spot : spots) {
            if (b[0] + b[2] + 3 <= spot[0] || b[0] - 3 >= spot[0] + WIDTH
                    || b[1] + b[3] + 3 <= spot[1] || b[1] - 3 >= spot[1] + h) {
                return spot;
            }
        }
        return spots[0];
    }

    private void boxPanel(Canvas c, int i) {
        boolean gear = Hud.isGear(i);
        int h = gear ? 123 : 103;
        int[] at = place(i, h);
        int x = at[0];
        int y = at[1];
        frame(c, x, y, h, Hud.title(store, i));

        stepper(c, "Size", (int) Math.round(Hud.size(store, i) * 100) + "%", "size", x, y + 21);
        int look = (int) store.get(Hud.LOOK[i], -1);
        stepper(c, "Style", look < 0 ? "Default" : Hud.STYLES[look % Hud.STYLES.length], "look", x, y + 40);

        int color = (int) store.get(Hud.COLOR[i], 0);
        for (int k = 0; k < Hud.COLORS.length; k++) {
            int sx = x + 8 + k * 20;
            int sy = y + 61;
            buttons.add(new Button("color" + k, sx - 2, sy - 2, 20, 18));
            if (k == color) {
                Shapes.rect(c, sx - 2, sy - 2, 18, 18, Theme.TEXT);
            }
            swatch(c, k, sx, sy);
        }

        if (gear) {
            button(c, "row", "Layout: " + (store.get(Hud.ROW[i], 0) > 0 ? "Row" : "List"), x + 8, y + 80, 104, false);
            int numbers = (int) store.get(Hud.NUMBERS[i], 0);
            button(c, "numbers", "Number: " + NUMBER_NAMES[numbers % NUMBER_NAMES.length], x + 118, y + 80, 104, false);
        }

        int by = y + h - 22;
        button(c, "on", on(i) ? "Hide" : "Show", x + 8, by, 44, false);
        button(c, "all", "Use For All", x + 56, by, 78, false);
        button(c, "one", "Reset", x + 138, by, 44, false);
        button(c, "ok", "OK", x + 186, by, 36, true);
    }

    private void stepper(Canvas c, String name, String value, String id, int x, int y) {
        c.text(name, x + 12, y + 5, Theme.MUTED);
        button(c, id + "-", "<", x + 74, y, 28, false);
        Shapes.centered(c, value, x + 148, y + 5, Theme.TEXT);
        button(c, id + "+", ">", x + 194, y, 28, false);
    }

    private void swatch(Canvas c, int k, int x, int y) {
        if (k == 0) {
            // the menu's own colour, marked with a white dot
            Shapes.rect(c, x, y, 14, 14, Theme.ACCENT);
            Shapes.rect(c, x + 5, y + 5, 4, 4, Theme.ON_ACCENT);
        } else if (k == Hud.RAINBOW) {
            int[] stripes = {1, 3, 4, 6, 7};
            for (int s = 0; s < stripes.length; s++) {
                Shapes.rect(c, x + s * 14 / 5, y, (s + 1) * 14 / 5 - s * 14 / 5, 14, Hud.COLORS[stripes[s]]);
            }
        } else {
            Shapes.rect(c, x, y, 14, 14, Hud.COLORS[k]);
        }
    }

    private int snap() {
        int snap = (int) store.get("hud.snap", 1);
        return snap >= 0 && snap < SNAPS.length ? snap : 1;
    }

    private boolean on(int i) {
        return store.get(Hud.ON[i], 0) > 0;
    }

    public void down(double x, double y) {
        held = -1;
        dragging = false;
        empty = false;
        downX = x;
        downY = y;
        pressed = buttonAt(x, y);
        if (pressed != null || area != null && area.has(x, y)) {
            return;
        }
        // a box right under the finger wins over one that is only close
        for (int room = 0; room <= 6 && held < 0; room += 6) {
            for (int i = 0; i < Hud.KEYS.length; i++) {
                int[] b = boxes[i];
                if (x >= b[0] - room && x < b[0] + b[2] + room && y >= b[1] - room && y < b[1] + b[3] + room) {
                    held = i;
                    grabX = x - b[0];
                    grabY = y - b[1];
                }
            }
        }
        empty = held < 0;
    }

    public void move(double x, double y) {
        if (held < 0 || !dragging && Math.abs(x - downX) + Math.abs(y - downY) < 4) {
            return;
        }
        dragging = true;
        int w = boxes[held][2];
        int h = boxes[held][3];
        int left = (int) Math.round(x - grabX);
        int top = (int) Math.round(y - grabY);
        guideX = -1;
        guideY = -1;
        int snap = snap();
        if (GRID[snap] > 0) {
            left = 4 + Math.round((left - 4) / (float) GRID[snap]) * GRID[snap];
            top = 4 + Math.round((top - 4) / (float) GRID[snap]) * GRID[snap];
        } else if (snap == 1) {
            int[] sx = pull(left, w, screenW, 0);
            int[] sy = pull(top, h, screenH, 1);
            left = sx[0];
            guideX = sx[1];
            top = sy[0];
            guideY = sy[1];
        }
        double shareX = (left - 4) / (double) Math.max(1, screenW - w - 8);
        double shareY = (top - 4) / (double) Math.max(1, screenH - h - 8);
        store.set(Hud.X[held], Math.max(0, Math.min(1, shareX)));
        store.set(Hud.Y[held], Math.max(0, Math.min(1, shareY)));
    }

    /**
     * Snaps one direction (axis 0 across, 1 down) to the screen's edges and middle and to the
     * other boxes. Returns the new position and where the guide line is, or -1.
     */
    private int[] pull(int at, int length, int screen, int axis) {
        int[] best = {at, -1, PULL + 1};
        near(best, at, 4, 4);
        near(best, at, (screen - length) / 2, screen / 2);
        near(best, at, screen - 4 - length, screen - 5);
        for (int i = 0; i < Hud.KEYS.length; i++) {
            if (i == held) {
                continue;
            }
            int start = boxes[i][axis];
            int end = start + boxes[i][axis + 2];
            near(best, at, start, start);
            near(best, at, end - length, end);
            near(best, at, (start + end - length) / 2, (start + end) / 2);
            // stacked with a small gap
            near(best, at, end + 3, end + 1);
            near(best, at, start - 3 - length, start - 2);
        }
        return new int[] {best[0], best[1]};
    }

    private static void near(int[] best, int at, int target, int line) {
        int away = Math.abs(at - target);
        if (away < best[2]) {
            best[0] = target;
            best[1] = line;
            best[2] = away;
        }
    }

    /** Returns -1 if no button was pressed, 0 for a reset, 1 for any other button. */
    public int up(double x, double y) {
        int result = -1;
        if (held >= 0) {
            if (dragging) {
                store.save();
                if (selected >= 0) {
                    selected = held;
                }
            } else {
                selected = held;
            }
            sure = false;
        } else if (pressed != null && pressed.equals(buttonAt(x, y))) {
            result = press(pressed);
        } else if (empty) {
            selected = -1;
            sure = false;
        }
        held = -1;
        pressed = null;
        dragging = false;
        empty = false;
        return result;
    }

    private int press(String id) {
        if (!id.equals("reset")) {
            sure = false;
        }
        int i = selected;
        if (id.startsWith("color")) {
            store.set(Hud.COLOR[i], Integer.parseInt(id.substring(5)));
        } else {
            switch (id) {
                case "snap" -> store.set("hud.snap", (snap() + 1) % SNAPS.length);
                case "reset" -> {
                    // asks once more, because it undoes all the changes
                    if (!sure) {
                        sure = true;
                        return 1;
                    }
                    sure = false;
                    for (int k = 0; k < Hud.KEYS.length; k++) {
                        reset(k);
                    }
                    store.save();
                    return 0;
                }
                case "done" -> {
                    done.run();
                    return 1;
                }
                case "ok" -> selected = -1;
                case "size-", "size+" -> {
                    int size = (int) Math.round(Hud.size(store, i) * 100) + (id.endsWith("+") ? 10 : -10);
                    store.set(Hud.SIZE[i], Math.max(Hud.MIN_SIZE, Math.min(Hud.MAX_SIZE, size)));
                }
                case "look-", "look+" -> {
                    // -1 (follow the HUD's style) is one of the steps
                    int steps = Hud.STYLES.length + 1;
                    int look = (int) store.get(Hud.LOOK[i], -1) + 1 + (id.endsWith("+") ? 1 : steps - 1);
                    store.set(Hud.LOOK[i], look % steps - 1);
                }
                case "row" -> store.set(Hud.ROW[i], store.get(Hud.ROW[i], 0) > 0 ? 0 : 1);
                case "numbers" -> store.set(Hud.NUMBERS[i],
                        ((int) store.get(Hud.NUMBERS[i], 0) + 1) % NUMBER_NAMES.length);
                case "on" -> store.set(Hud.ON[i], on(i) ? 0 : 1);
                case "all" -> {
                    double size = Math.round(Hud.size(store, i) * 100);
                    double color = store.get(Hud.COLOR[i], 0);
                    store.set("hud.look", Hud.style(store, i));
                    for (int k = 0; k < Hud.KEYS.length; k++) {
                        store.set(Hud.LOOK[k], -1);
                        // buttons and info boxes keep sizes of their own
                        if (k >= Hud.FIRST_SHORTCUT == i >= Hud.FIRST_SHORTCUT) {
                            store.set(Hud.SIZE[k], size);
                        }
                        store.set(Hud.COLOR[k], color);
                    }
                }
                case "one" -> reset(i);
                default -> {
                }
            }
        }
        store.save();
        return 1;
    }

    private void reset(int i) {
        store.set(Hud.X[i], Hud.START[i][0]);
        store.set(Hud.Y[i], Hud.START[i][1]);
        store.set(Hud.SIZE[i], Hud.normalSize(i));
        store.set(Hud.LOOK[i], -1);
        store.set(Hud.COLOR[i], 0);
        store.set(Hud.ROW[i], 0);
        store.set(Hud.NUMBERS[i], 0);
    }

    private String buttonAt(double x, double y) {
        for (Button button : buttons) {
            if (button.has(x, y)) {
                return button.id();
            }
        }
        return null;
    }

    /** The middle of a button that is on screen, or null. Used by the tests. */
    public int[] find(String id) {
        for (Button button : buttons) {
            if (button.id().equals(id)) {
                return new int[] {button.x() + button.w() / 2, button.y() + button.h() / 2};
            }
        }
        return null;
    }
}
