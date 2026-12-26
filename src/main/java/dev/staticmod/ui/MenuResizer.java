package dev.staticmod.ui;

/** Drag the menu outline to move it, drag its corner to resize it. */
public final class MenuResizer {
    private final HudEditor.Store store;
    private final Runnable done;
    private MenuBox box;
    private MenuBox start;
    private int screenW;
    private int screenH;
    private int mode; // 0 nothing, 1 move, 2 resize, 3 reset, 4 done
    private double pressX;
    private double pressY;

    public MenuResizer(HudEditor.Store store, Runnable done) {
        this.store = store;
        this.done = done;
    }

    public void draw(Canvas c, int width, int height) {
        screenW = width;
        screenH = height;
        box = MenuBox.load(store, width, height);
        int x = box.x();
        int y = box.y();
        int w = box.w();
        int h = box.h();
        Shapes.rect(c, 0, 0, width, height, Theme.BACKDROP);
        Shapes.round(c, x, y, w, h, 14, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.outline(c, x, y, w, h, 14, Theme.ACCENT);
        Shapes.centered(c, "Resize menu", x + w / 2, y + 16, Theme.TEXT);
        Shapes.centered(c, "Drag to move", x + w / 2, y + h / 2 - 22, Theme.MUTED);
        Shapes.centered(c, "Drag the corner to resize", x + w / 2, y + h / 2 - 10, Theme.MUTED);
        Shapes.round(c, x + w / 2 - 72, y + h / 2 + 8, 66, 18, 9, Theme.CARD);
        Shapes.centered(c, "Reset", x + w / 2 - 39, y + h / 2 + 13, Theme.ACCENT);
        Shapes.round(c, x + w / 2 + 6, y + h / 2 + 8, 66, 18, 9, Theme.ACCENT);
        Shapes.centered(c, "Done", x + w / 2 + 39, y + h / 2 + 13, Theme.ON_ACCENT);
        // the resize handle
        Shapes.round(c, x + w - 20, y + h - 20, 18, 18, 9, Theme.ACCENT);
        Shapes.icon(c, new String[] {"......#", ".....##", "....#.#", "...#..#", "..#...#", ".#....#", "#######"},
                x + w - 15, y + h - 15, Theme.ON_ACCENT);
    }

    public void down(double px, double py) {
        pressX = px;
        pressY = py;
        start = box;
        mode = 0;
        if (box == null) {
            return;
        }
        int button = buttonAt(px, py);
        if (button > 0) {
            mode = button;
        } else if (px >= box.x() + box.w() - 30 && px < box.x() + box.w() + 10
                && py >= box.y() + box.h() - 30 && py < box.y() + box.h() + 10) {
            mode = 2;
        } else if (px >= box.x() && px < box.x() + box.w() && py >= box.y() && py < box.y() + box.h()) {
            mode = 1;
        }
    }

    public void move(double px, double py) {
        int dx = (int) Math.round(px - pressX);
        int dy = (int) Math.round(py - pressY);
        if (mode == 1) {
            box = new MenuBox(MenuBox.clamp(start.x() + dx, 0, screenW - start.w()),
                    MenuBox.clamp(start.y() + dy, 0, screenH - start.h()), start.w(), start.h());
        } else if (mode == 2) {
            // the top left corner stays where it is
            box = new MenuBox(start.x(), start.y(),
                    MenuBox.clamp(start.w() + dx, Math.min(MenuBox.MIN_W, screenW - start.x()), screenW - start.x()),
                    MenuBox.clamp(start.h() + dy, Math.min(MenuBox.MIN_H, screenH - start.y()), screenH - start.y()));
        } else {
            return;
        }
        box.store(store, screenW, screenH);
    }

    public void up(double px, double py) {
        if (mode == 1 || mode == 2) {
            store.save();
        } else if (mode == 3 && buttonAt(px, py) == 3) {
            new MenuBox(0, 0, Math.min(screenW - 16, 430), Math.min(screenH - 10, 256)).store(store, screenW, screenH);
            store.set("menu.x", 0.5);
            store.set("menu.y", 0.5);
            store.save();
        } else if (mode == 4 && buttonAt(px, py) == 4) {
            done.run();
        }
        mode = 0;
    }

    private int buttonAt(double px, double py) {
        int middle = box.x() + box.w() / 2;
        int top = box.y() + box.h() / 2 + 6;
        if (py < top || py >= top + 22) {
            return 0;
        }
        if (px >= middle - 74 && px < middle - 4) {
            return 3;
        }
        return px >= middle + 4 && px < middle + 74 ? 4 : 0;
    }
}
