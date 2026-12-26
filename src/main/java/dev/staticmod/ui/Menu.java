package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.List;

/** Layout, drawing and finger handling of the Static menu. */
public final class Menu {
    /** What the menu needs from the game. */
    public interface Host {
        int value(String id);

        void change(String id, int value);

        String info(String id);

        void press(String id);

        void tabChanged(int tab);

        void close();

        /** slot 0 is the primary colour, 1 the secondary one, as 0xRRGGBB. */
        int color(int slot);

        void color(int slot, int rgb);

        void saveColors();
    }

    private enum Drag { NONE, SLIDE, SCROLL, PICK }

    private static final int CLOSE = -1;
    private static final int TAB = 0;
    private static final int ROW = 1;
    private static final int RESIZE = 2;

    private record Hit(int kind, int index, Row row, int x, int y, int w, int h) {
        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final Host host;
    private final HudEditor.Store store;
    private final ColorPicker picker = new ColorPicker();
    private int zone;
    private final List<Hit> hits = new ArrayList<>();
    private int tab;
    private double scroll;
    private double maxScroll;
    private int contentTop;
    private int contentBottom;
    private int contentLeft;
    private int contentRight;

    private Hit pressed;
    private boolean inContent;
    private Drag drag = Drag.NONE;
    private double pressX;
    private double pressY;
    private double pressScroll;
    private int slideValue;

    private long opened = -1;
    private long toastUntil;
    private long now;
    private double marker = -1;

    public Menu(Host host, HudEditor.Store store, int tab) {
        this.host = host;
        this.store = store;
        this.tab = Math.max(0, Math.min(tab, Page.ALL.size() - 1));
    }

    /** 0 to 1 while the menu fades in. */
    public double opening(long time) {
        if (opened < 0) {
            opened = time;
        }
        double t = Math.min(1, (time - opened) / 140.0);
        return 1 - (1 - t) * (1 - t);
    }

    public int tab() {
        return tab;
    }

    public void draw(Canvas c, int width, int height, long time) {
        now = time;
        hits.clear();
        Shapes.rect(c, 0, 0, width, height, Theme.BACKDROP);

        MenuBox box = MenuBox.load(store, width, height);
        int w = box.w();
        int h = box.h();
        int x = box.x();
        int y = box.y() + (int) Math.round((1 - opening(time)) * 8);

        Shapes.shadow(c, x, y, w, h, 14);
        Shapes.round(c, x, y, w, h, 14, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.outline(c, x, y, w, h, 14, Theme.EDGE);

        header(c, x, y, w);
        int side = w >= 360 ? 100 : 86;
        sidebar(c, x + 6, y + 32, side - 6, h - 38);
        page(c, x + side + 6, y + 32, w - side - 12, h - 38);
        toast(c, x + side + 6, y + h - 24, w - side - 12);
    }

    private void header(Canvas c, int x, int y, int w) {
        c.image("ball", x + 10, y + 8, 18, 0xFF);
        c.text("Static", x + 34, y + 13, Theme.TEXT);

        String status = host.info("status");
        int chipW = c.textWidth(status) + 20;
        int chipX = x + w - 58 - chipW;
        Shapes.round(c, chipX, y + 10, chipW, 14, 7, Theme.CARD);
        Shapes.circle(c, chipX + 6, y + 14, 6, status.endsWith("off") ? Theme.WARN : Theme.GOOD,
                status.endsWith("off") ? Theme.WARN : Theme.GOOD);
        c.text(status, chipX + 15, y + 13, Theme.MUTED);

        Shapes.circle(c, x + w - 28, y + 7, 20, Theme.CARD, Theme.CARD);
        Shapes.icon(c, new String[] {
            "#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"},
                x + w - 21, y + 14, Theme.MUTED);
        hits.add(new Hit(CLOSE, 0, null, x + w - 36, y, 36, 32));

        Shapes.circle(c, x + w - 52, y + 7, 20, Theme.CARD, Theme.CARD);
        Shapes.icon(c, new String[] {"....###", ".....##", "....#.#", ".......", "#.#....", "##.....", "###...."},
                x + w - 45, y + 14, Theme.MUTED);
        hits.add(new Hit(RESIZE, 0, null, x + w - 56, y, 20, 32));
    }

    private void sidebar(Canvas c, int x, int y, int w, int h) {
        Shapes.round(c, x, y, w, h, 10, Theme.GLASS);
        int step = Math.min(26, (h - 4) / Page.ALL.size());
        int top = y + (h - step * Page.ALL.size()) / 2;
        top = Math.min(top, y + 4);
        // the blue marker glides to the chosen tab (counted in tabs, so it follows the menu)
        marker = marker < 0 || Math.abs(marker - tab) < 0.03 ? tab : marker + (tab - marker) * 0.4;
        Shapes.round(c, x + 3, top + (int) Math.round(marker * step) + 1, w - 6, step - 2, 8, Theme.ACCENT_LIGHT, Theme.ACCENT);
        for (int i = 0; i < Page.ALL.size(); i++) {
            int rowY = top + i * step;
            boolean on = i == tab;
            Page page = Page.ALL.get(i);
            Shapes.icon(c, page.icon(), x + 9, rowY + (step - 9) / 2, on ? Theme.ON_ACCENT : Theme.ACCENT);
            c.text(Shapes.fit(c, page.name(), w - 24), x + 23, rowY + (step - 8) / 2, on ? Theme.ON_ACCENT : Theme.TEXT);
            hits.add(new Hit(TAB, i, null, x, rowY, w, step));
        }
    }

    private void page(Canvas c, int x, int y, int w, int h) {
        Page page = Page.ALL.get(tab);
        c.text(page.name(), x + 4, y + 2, Theme.TEXT);
        c.text(Shapes.fit(c, page.about(), w - 8), x + 4, y + 13, Theme.MUTED);

        contentLeft = x;
        contentRight = x + w;
        contentTop = y + 26;
        contentBottom = y + h;
        if (page.rows().isEmpty()) {
            empty(c, x, contentTop, w, contentBottom - contentTop);
            maxScroll = 0;
            return;
        }

        int total = 0;
        for (Row row : page.rows()) {
            total += row.height();
        }
        maxScroll = Math.max(0, total + 4 - (contentBottom - contentTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        c.clip(contentLeft, contentTop, contentRight, contentBottom);
        int rowY = contentTop - (int) Math.round(scroll);
        int cardW = w - 6;
        List<Row> rows = page.rows();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.kind() == Row.Kind.SECTION) {
                c.text(row.name().toUpperCase(), x + 4, rowY + 5, Theme.ACCENT);
                // one white card behind all rows of this section
                int cardH = 0;
                for (int j = i + 1; j < rows.size() && rows.get(j).kind() != Row.Kind.SECTION; j++) {
                    cardH += rows.get(j).height();
                }
                Shapes.round(c, x, rowY + 16, cardW, cardH, 9, Theme.CARD);
            } else {
                if (rowY + row.height() > contentTop && rowY < contentBottom) {
                    row(c, row, x + 8, rowY, cardW - 16);
                    if (i + 1 < rows.size() && rows.get(i + 1).kind() != Row.Kind.SECTION) {
                        Shapes.rect(c, x + 8, rowY + row.height() - 1, cardW - 16, 1, Theme.LINE);
                    }
                    int top = Math.max(rowY, contentTop);
                    int bottom = Math.min(rowY + row.height(), contentBottom);
                    hits.add(new Hit(ROW, i, row, x, top, cardW, bottom - top));
                }
            }
            rowY += row.height();
        }
        c.unclip();

        if (maxScroll > 0) {
            int track = contentBottom - contentTop;
            int thumb = (int) Math.max(18, track * track / (track + maxScroll));
            int thumbY = contentTop + (int) Math.round((track - thumb) * scroll / maxScroll);
            Shapes.round(c, x + w - 3, thumbY, 3, thumb, 2, Theme.FAINT);
        }
    }

    private void empty(Canvas c, int x, int y, int w, int h) {
        Shapes.round(c, x, y, w - 6, h, 9, Theme.CARD);
        int middle = x + (w - 6) / 2;
        int top = y + h / 2 - 34;
        Shapes.circle(c, middle - 18, top, 36, Theme.ACCENT_PALE, Theme.ACCENT_PALE);
        Shapes.icon(c, Page.ALL.get(0).icon(), middle - 4, top + 14, Theme.ACCENT);
        Shapes.centered(c, "No favorites yet", middle, top + 44, Theme.TEXT);
        Shapes.centered(c, Shapes.fit(c, "Pinning comes in a later version", w - 16), middle, top + 57, Theme.MUTED);
    }

    private void row(Canvas c, Row row, int x, int y, int w) {
        boolean soon = row.soon();
        int nameColor = soon ? Theme.MUTED : Theme.TEXT;
        int right = 0;
        switch (row.kind()) {
            case SWITCH -> right = 26;
            case BUTTON -> right = c.textWidth(row.unit()) + 16;
            case INFO -> right = Math.min(c.textWidth(host.info(row.id())), w / 2);
            default -> {
            }
        }

        String value = "";
        if (row.kind() == Row.Kind.SLIDER && !soon) {
            int number = drag == Drag.SLIDE && pressed != null && pressed.row() == row
                    ? slideValue : host.value(row.id());
            value = number + row.unit();
        }
        int pill = soon ? c.textWidth("Soon") + 8 : 0;
        int valueW = value.isEmpty() ? 0 : c.textWidth(value) + 6;
        int nameW = w - (right > 0 ? right + 6 : 0) - valueW - (soon ? pill + 5 : 0);
        String name = Shapes.fit(c, row.name(), nameW);
        if (row.kind() == Row.Kind.COLORS) {
            picker.draw(c, host, x, y, w);
            return;
        }
        c.text(name, x, y + 5, nameColor);
        if (soon) {
            int pillX = x + c.textWidth(name) + 5;
            Shapes.round(c, pillX, y + 3, pill, 12, 6, Theme.ACCENT_PALE);
            c.text("Soon", pillX + 4, y + 5, Theme.ACCENT);
        }
        int helpW = row.kind() == Row.Kind.SLIDER || row.kind() == Row.Kind.CHOICE ? w : w - right - 6;
        c.text(Shapes.fit(c, row.help(), helpW), x, y + 16, Theme.FAINT);

        switch (row.kind()) {
            case SWITCH -> {
                Shapes.round(c, x + w - 24, y + 7, 24, 13, 7, Theme.TRACK);
                Shapes.circle(c, x + w - 22, y + 9, 9, Theme.WHITE, Theme.WHITE);
            }
            case BUTTON -> {
                Shapes.round(c, x + w - right, y + 6, right, 15, 7,
                        soon ? Theme.TRACK : Theme.ACCENT_LIGHT, soon ? Theme.TRACK : Theme.ACCENT);
                Shapes.centered(c, row.unit(), x + w - right / 2, y + 10, soon ? Theme.MUTED : Theme.ON_ACCENT);
            }
            case INFO -> {
                String text = Shapes.fit(c, host.info(row.id()), w / 2);
                c.text(text, x + w - c.textWidth(text), y + 9, Theme.ACCENT);
            }
            case CHOICE -> {
                int each = w / row.choices().length;
                Shapes.round(c, x, y + 26, each * row.choices().length, 13, 7, Theme.TRACK);
                for (int i = 0; i < row.choices().length; i++) {
                    Shapes.centered(c, Shapes.fit(c, row.choices()[i], each - 4),
                            x + each * i + each / 2, y + 29, Theme.MUTED);
                }
            }
            case SLIDER -> {
                c.text(value, x + w - c.textWidth(value), y + 5, Theme.ACCENT);
                double share = 0.5;
                if (!soon) {
                    int number = Integer.parseInt(value.substring(0, value.length() - row.unit().length()));
                    share = Math.max(0, Math.min(1, (number - row.min()) / (double) (row.max() - row.min())));
                }
                int knob = x + (int) Math.round(share * (w - 11));
                Shapes.round(c, x, y + 30, w, 5, 3, Theme.TRACK);
                if (!soon) {
                    Shapes.round(c, x, y + 30, knob - x + 6, 5, 3, Theme.ACCENT);
                    Shapes.circle(c, knob - 1, y + 26, 13, Theme.ACCENT_LIGHT, Theme.ACCENT);
                }
                Shapes.circle(c, knob + 1, y + 28, 9, Theme.WHITE, soon ? Theme.TRACK : Theme.ACCENT_PALE);
            }
            default -> {
            }
        }
    }

    private void toast(Canvas c, int x, int y, int w) {
        if (now >= toastUntil) {
            return;
        }
        String text = Shapes.fit(c, "Coming in a later version", w - 16);
        int tw = c.textWidth(text) + 16;
        int tx = x + (w - tw) / 2;
        Shapes.round(c, tx, y, tw, 18, 9, 0xF217325C);
        c.text(text, tx + 8, y + 5, Theme.WHITE);
    }

    private Hit find(double x, double y) {
        for (Hit hit : hits) {
            if (hit.has(x, y)) {
                return hit;
            }
        }
        return null;
    }

    public void down(double x, double y) {
        pressed = find(x, y);
        inContent = x >= contentLeft && x < contentRight && y >= contentTop && y < contentBottom;
        drag = Drag.NONE;
        zone = 0;
        if (inContent && isColors(pressed)) {
            zone = ColorPicker.zone(x, y, rowX(pressed), rowTop(pressed), pressed.w() - 16);
        }
        pressX = x;
        pressY = y;
        pressScroll = scroll;
    }

    /** Sideways on a slider slides it; anything else in the page scrolls. */
    public void move(double x, double y) {
        double dx = x - pressX;
        double dy = y - pressY;
        if (drag == Drag.NONE && Math.hypot(dx, dy) > 3) {
            if (zone > 0) {
                drag = Drag.PICK;
            } else if (isSlider(pressed) && Math.abs(dx) > Math.abs(dy)) {
                drag = Drag.SLIDE;
            } else if (inContent) {
                drag = Drag.SCROLL;
            }
        }
        if (drag == Drag.PICK) {
            picker.drag(host, zone, x, y, rowX(pressed), rowTop(pressed), pressed.w() - 16);
        } else if (drag == Drag.SLIDE) {
            slideValue = valueAt(pressed, x);
        } else if (drag == Drag.SCROLL) {
            scroll = Math.max(0, Math.min(maxScroll, pressScroll - dy));
        }
    }

    public void up(double x, double y) {
        Hit hit = pressed;
        if (drag == Drag.PICK) {
            host.saveColors();
        } else if (drag == Drag.SLIDE) {
            host.change(hit.row().id(), slideValue);
        } else if (drag == Drag.NONE && hit != null && hit.has(x, y)) {
            tap(hit, x, y);
        }
        pressed = null;
        drag = Drag.NONE;
    }

    public void wheel(double amount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - amount * 24));
    }

    private void tap(Hit hit, double x, double y) {
        if (hit.kind() == CLOSE) {
            host.close();
        } else if (hit.kind() == RESIZE) {
            host.press("resize");
        } else if (isColors(hit)) {
            picker.tap(host, x, y, rowX(hit), rowTop(hit), hit.w() - 16);
        } else if (hit.kind() == TAB) {
            if (tab != hit.index()) {
                tab = hit.index();
                scroll = 0;
                toastUntil = 0;
                host.tabChanged(tab);
            }
        } else if (hit.row().soon()) {
            toastUntil = now + 1500;
        } else if (hit.row().kind() == Row.Kind.BUTTON) {
            host.press(hit.row().id());
        } else if (isSlider(hit) && y >= hit.y() + hit.h() - 18) {
            host.change(hit.row().id(), valueAt(hit, x));
        }
    }

    private static boolean isColors(Hit hit) {
        return hit != null && hit.kind() == ROW && hit.row().kind() == Row.Kind.COLORS;
    }

    private static int rowX(Hit hit) {
        return hit.x() + 8;
    }

    /** The row's own top, even when part of it is scrolled out of sight. */
    private int rowTop(Hit hit) {
        int y = contentTop - (int) Math.round(scroll);
        for (Row row : Page.ALL.get(tab).rows()) {
            if (row == hit.row()) {
                break;
            }
            y += row.height();
        }
        return y;
    }

    private static boolean isSlider(Hit hit) {
        return hit != null && hit.kind() == ROW && hit.row().kind() == Row.Kind.SLIDER && !hit.row().soon();
    }

    private static int valueAt(Hit hit, double x) {
        int trackX = hit.x() + 8;
        int trackW = hit.w() - 16;
        double share = Math.max(0, Math.min(1, (x - trackX - 5) / (trackW - 11)));
        return (int) Math.round(hit.row().min() + share * (hit.row().max() - hit.row().min()));
    }
}
