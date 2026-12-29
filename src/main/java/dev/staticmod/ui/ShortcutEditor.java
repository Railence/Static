package dev.staticmod.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * The shortcut editor: every shortcut down the left side, the chosen one's settings on the right.
 * The screen keeps a hidden game text field for each place field() says, so typing works
 * with every launcher's keyboard, and typing() writes what is in it.
 */
public final class ShortcutEditor {
    public interface Host {
        /** Everything a shortcut can press, as shown and as saved. */
        List<String> keyNames();

        List<String> keyIds();

        void close();

        void moveButtons();

        /** The text fields have to be made again. */
        void refresh();

        default void sound(String name) {
        }
    }

    public record Area(int x, int y, int w, int h) {
        public boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private record Button(String id, Area area) {
    }

    private static final String[][] TYPE_ABOUT = {
        {"Send Message", "Says it in chat straight away"},
        {"Type in Chat", "Fills the chat so you can edit first"},
        {"Press a Key", "Like a key on a keyboard"}};
    private static final String[] TABS = {"Send", "Type", "Key"};
    private static final int KEYS_PER_PAGE = 12;
    private static final int FIELD = 0xF0070A11;

    private final HudEditor.Store store;
    private final Host host;
    private final List<Button> buttons = new ArrayList<>();
    private int slot;
    /** The page of the key list, or -1 while it is closed. */
    private int keyPage = -1;
    private boolean sure;
    private String pressed;
    private int screenW;
    private int screenH;

    public ShortcutEditor(HudEditor.Store store, Host host, int slot) {
        this.store = store;
        this.host = host;
        this.slot = slot;
    }

    public int slot() {
        return slot;
    }

    public void resize(int width, int height) {
        screenW = width;
        screenH = height;
    }

    /** The panel sits at the top, where an on-screen keyboard does not cover the fields. */
    public Area panel() {
        int w = Math.min(screenW - 8, 400);
        return new Area((screenW - w) / 2, Math.max(2, Math.min(8, screenH - 174)), w, 172);
    }

    private int rightX() {
        return panel().x() + 103;
    }

    private int rightW() {
        return panel().w() - 109;
    }

    private boolean preview() {
        return rightW() >= 250;
    }

    private int fieldW() {
        return preview() ? rightW() - 48 : rightW();
    }

    /** Where the text field for "name" or "text" is, or null while it is not shown. */
    public Area field(String what) {
        int type = Shortcuts.type(store, slot);
        if (type == Shortcuts.EMPTY || keyPage >= 0) {
            return null;
        }
        if (what.equals("name")) {
            return new Area(rightX(), panel().y() + 45, fieldW(), 18);
        }
        return type == Shortcuts.KEY ? null : new Area(rightX(), panel().y() + 66, fieldW(), 18);
    }

    private String setting(String what) {
        return Shortcuts.setting(slot, what);
    }

    private String hud() {
        return "hud." + Hud.KEYS[Hud.FIRST_SHORTCUT + slot] + ".";
    }

    private int free() {
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            if (Shortcuts.type(store, i) == Shortcuts.EMPTY) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Writes what is in a field, in Static's font, with the typing line at cursor.
     * A long text slides so the line stays in view. Returns the part that is shown.
     */
    public String typing(Canvas c, String what, String value, int cursor, boolean line) {
        Area a = field(what);
        if (a == null) {
            return "";
        }
        int room = a.w() - 14;
        cursor = Math.max(0, Math.min(cursor, value.length()));
        // the first letter that still leaves the typing line inside the field
        int low = 0;
        int high = cursor;
        while (low < high) {
            int middle = (low + high) / 2;
            if (c.textWidth(value.substring(middle, cursor)) > room - 2) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        int start = low;
        // and the last letter that fits
        low = cursor;
        high = value.length();
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (c.textWidth(value.substring(start, middle)) > room) {
                high = middle - 1;
            } else {
                low = middle;
            }
        }
        String shown = value.substring(start, low);
        if (!shown.isEmpty()) {
            c.text(shown, a.x() + 7, a.y() + 5, Theme.WHITE);
        }
        if (line) {
            int s = c.scale();
            int x = a.x() + 7 + c.textWidth(value.substring(start, cursor));
            c.pixels(x * s, (a.y() + 4) * s, x * s + s, (a.y() + 14) * s, Theme.WHITE);
        }
        return shown;
    }

    /** focused is "name", "text" or null. */
    public void draw(Canvas c, String focused) {
        buttons.clear();
        Area p = panel();
        Shapes.rect(c, 0, 0, screenW, screenH, 0x90000308);
        Shapes.cut(c, p.x(), p.y(), p.w(), p.h(), 12, Shapes.TR | Shapes.BL, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        Shapes.cutEdge(c, p.x(), p.y(), p.w(), p.h(), 12, Shapes.TR | Shapes.BL, Theme.EDGE);
        c.title("Shortcuts", p.x() + 9, p.y() + 7, Theme.TEXT);
        button(c, "close", "X", new Area(p.x() + p.w() - 24, p.y() + 4, 18, 15), Theme.TRACK, Theme.TEXT);
        list(c, p);
        Shapes.rect(c, p.x() + 99, p.y() + 23, 1, p.h() - 29, Theme.LINE);

        if (keyPage >= 0) {
            keys(c, p);
        } else if (Shortcuts.type(store, slot) == Shortcuts.EMPTY) {
            chooser(c, p);
        } else {
            settings(c, p, focused);
        }
    }

    private void list(Canvas c, Area p) {
        for (int i = 0; i < Shortcuts.COUNT; i++) {
            Area row = new Area(p.x() + 5, p.y() + 23 + i * 18, 90, 17);
            buttons.add(new Button("slot" + i, row));
            boolean set = Shortcuts.type(store, i) != Shortcuts.EMPTY;
            if (i == slot) {
                Shapes.cutAcross(c, row.x(), row.y(), row.w(), row.h(), 6, Shapes.LEAN, Theme.ACCENT, Theme.ACCENT_2);
            } else {
                Shapes.cut(c, row.x(), row.y(), row.w(), row.h(), 6, Shapes.LEAN, set ? Theme.TRACK : Theme.RAISED);
            }
            int color = i == slot ? Theme.ON_ACCENT : set ? Theme.TEXT : Theme.FAINT;
            if (set) {
                Shapes.icon(c, Hud.icon(store, Hud.FIRST_SHORTCUT + i), row.x() + 5, row.y() + 4,
                        i == slot ? Theme.ON_ACCENT : Hud.accent(store, Hud.FIRST_SHORTCUT + i));
                c.text(Shapes.fit(c, Shortcuts.name(store, i), row.w() - 22), row.x() + 18, row.y() + 5, color);
            } else {
                c.text("+ New", row.x() + 18, row.y() + 5, color);
            }
        }
    }

    /** What an unused place offers. */
    private void chooser(Canvas c, Area p) {
        int x = rightX();
        int w = rightW();
        c.text("What should it do?", x, p.y() + 28, Theme.TEXT);
        for (int i = 0; i < TYPE_ABOUT.length; i++) {
            Area card = new Area(x, p.y() + 42 + i * 34, w, 30);
            buttons.add(new Button("new" + (i + 1), card));
            Shapes.cut(c, card.x(), card.y(), card.w(), card.h(), 9, Shapes.LEAN, Theme.TRACK);
            Shapes.rect(c, card.x(), card.y() + 9, 2, card.h() - 9, Theme.ACCENT);
            c.text(Shapes.fit(c, TYPE_ABOUT[i][0], w - 16), x + 10, card.y() + 6, Theme.TEXT);
            c.text(Shapes.fit(c, TYPE_ABOUT[i][1], w - 16), x + 10, card.y() + 18, Theme.MUTED);
        }
        button(c, "done", "Done", new Area(x + w - 60, p.y() + 148, 60, 18), Theme.ACCENT, Theme.ON_ACCENT);
    }

    private void settings(Canvas c, Area p, String focused) {
        int x = rightX();
        int w = rightW();
        int type = Shortcuts.type(store, slot);
        int each = (w - 4) / 3;
        for (int i = 0; i < TABS.length; i++) {
            boolean on = type == i + 1;
            button(c, "type" + (i + 1), TABS[i], new Area(x + i * (each + 2), p.y() + 23, each, 18),
                    on ? Theme.ACCENT : Theme.TRACK, on ? Theme.ON_ACCENT : Theme.MUTED);
        }

        field(c, "name", Shortcuts.name(store, slot), focused);
        if (type == Shortcuts.KEY) {
            button(c, "keys", "Key: " + store.text(setting("keylabel"), "Esc"), new Area(x, p.y() + 66, fieldW(), 18),
                    Theme.TRACK, Theme.TEXT);
        } else {
            field(c, "text", "Type your message", focused);
            button(c, "coords", "+ Coords", new Area(x, p.y() + 88, 62, 15), Theme.RAISED, Theme.ACCENT_LIGHT);
            c.text(Shapes.fit(c, "adds where you are", w - 70), x + 68, p.y() + 92, Theme.FAINT);
        }
        if (preview()) {
            Hud.tile(c, store, slot, x + w - 42, p.y() + 45, 42, 39);
        }

        int color = (int) store.get(hud() + "color", 0);
        int step = Math.min(18, (w - 14) / (Hud.COLORS.length - 1));
        for (int k = 0; k < Hud.COLORS.length; k++) {
            int sx = x + k * step;
            int sy = p.y() + 109;
            buttons.add(new Button("color" + k, new Area(sx, sy - 2, step, 18)));
            if (k == color) {
                Shapes.rect(c, sx - 1, sy - 1, 15, 15, Theme.TEXT);
            }
            HudEditor.swatch(c, k, sx, sy, 13);
        }

        boolean shown = store.get(hud() + "on", 0) > 0;
        Area toggle = new Area(x, p.y() + 127, 108, 17);
        buttons.add(new Button("screen", toggle));
        Shapes.cutAcross(c, x, toggle.y() + 2, 26, 13, 6, Shapes.LEAN,
                shown ? Theme.ACCENT : Theme.TRACK, shown ? Theme.ACCENT_2 : Theme.TRACK);
        Shapes.cut(c, x + (shown ? 13 : 2), toggle.y() + 4, 11, 9, 4, Shapes.LEAN, Theme.WHITE);
        c.text("On screen", x + 32, toggle.y() + 5, Theme.TEXT);
        button(c, "move", "Move Buttons", new Area(x + 112, p.y() + 127, Math.min(90, w - 112), 17), Theme.TRACK,
                Theme.TEXT);

        button(c, "delete", sure ? "Sure?" : "Delete", new Area(x, p.y() + 149, 52, 18),
                sure ? Theme.DANGER : Theme.TRACK, sure ? Theme.WHITE : Theme.DANGER);
        button(c, "copy", "Duplicate", new Area(x + 56, p.y() + 149, 66, 18), Theme.TRACK,
                free() < 0 ? Theme.FAINT : Theme.TEXT);
        button(c, "done", "Done", new Area(x + w - Math.min(60, w - 126), p.y() + 149, Math.min(60, w - 126), 18),
                Theme.ACCENT, Theme.ON_ACCENT);
    }

    /** The frame of a text field, and what it shows while it is empty. */
    private void field(Canvas c, String what, String hint, String focused) {
        Area a = field(what);
        boolean on = what.equals(focused);
        Shapes.cut(c, a.x(), a.y(), a.w(), a.h(), 6, Shapes.LEAN, FIELD);
        Shapes.cutEdge(c, a.x(), a.y(), a.w(), a.h(), 6, Shapes.LEAN, on ? Theme.ACCENT : Theme.EDGE);
        if (store.text(setting(what), "").isEmpty()) {
            c.text(Shapes.fit(c, hint, a.w() - 14), a.x() + 7, a.y() + 5, 0x80FFFFFF);
        }
    }

    private void keys(Canvas c, Area p) {
        int x = rightX();
        int w = rightW();
        List<String> names = host.keyNames();
        int pages = Math.max(1, (names.size() + KEYS_PER_PAGE - 1) / KEYS_PER_PAGE);
        keyPage = Math.floorMod(keyPage, pages);
        c.text("Choose a key", x, p.y() + 28, Theme.TEXT);
        String page = (keyPage + 1) + " / " + pages;
        c.text(page, x + w - c.textWidth(page), p.y() + 28, Theme.FAINT);
        int each = (w - 3) / 2;
        String chosen = store.text(setting("key"), "esc");
        for (int i = 0; i < KEYS_PER_PAGE && keyPage * KEYS_PER_PAGE + i < names.size(); i++) {
            int k = keyPage * KEYS_PER_PAGE + i;
            boolean on = host.keyIds().get(k).equals(chosen);
            button(c, "key" + k, names.get(k), new Area(x + (i % 2) * (each + 3), p.y() + 41 + (i / 2) * 17, each, 15),
                    on ? Theme.ACCENT : Theme.TRACK, on ? Theme.ON_ACCENT : Theme.TEXT);
        }
        button(c, "page-", "<", new Area(x, p.y() + 148, 34, 18), Theme.TRACK, Theme.TEXT);
        button(c, "page+", ">", new Area(x + 38, p.y() + 148, 34, 18), Theme.TRACK, Theme.TEXT);
        button(c, "back", "Back", new Area(x + w - 60, p.y() + 148, 60, 18), Theme.ACCENT, Theme.ON_ACCENT);
    }

    private void button(Canvas c, String id, String text, Area a, int fill, int color) {
        buttons.add(new Button(id, a));
        Shapes.cut(c, a.x(), a.y(), a.w(), a.h(), 6, Shapes.LEAN, fill);
        Shapes.centered(c, Shapes.fit(c, text, a.w() - 6), a.x() + a.w() / 2, a.y() + (a.h() - 7) / 2, color);
    }

    private String at(double x, double y) {
        for (Button button : buttons) {
            if (button.area().has(x, y)) {
                return button.id();
            }
        }
        return null;
    }

    public void down(double x, double y) {
        pressed = at(x, y);
    }

    public void up(double x, double y) {
        String id = pressed;
        pressed = null;
        if (id != null && id.equals(at(x, y))) {
            press(id);
        }
    }

    private void press(String id) {
        if (!id.equals("delete")) {
            sure = false;
        }
        host.sound(id.equals("close") || id.equals("done") ? "close" : "tap");
        if (id.startsWith("slot")) {
            slot = Integer.parseInt(id.substring(4));
            keyPage = -1;
            host.refresh();
        } else if (id.startsWith("new")) {
            store.set(setting("type"), Integer.parseInt(id.substring(3)));
            // a new shortcut gets its button right away
            store.set(hud() + "on", 1);
            host.refresh();
        } else if (id.startsWith("type")) {
            store.set(setting("type"), Integer.parseInt(id.substring(4)));
            host.refresh();
        } else if (id.startsWith("color")) {
            store.set(hud() + "color", Integer.parseInt(id.substring(5)));
        } else if (id.startsWith("key") && !id.equals("keys")) {
            int k = Integer.parseInt(id.substring(3));
            store.setText(setting("key"), host.keyIds().get(k));
            store.setText(setting("keylabel"), host.keyNames().get(k));
            keyPage = -1;
            host.refresh();
        } else {
            switch (id) {
                case "close", "done" -> {
                    store.save();
                    host.close();
                    return;
                }
                case "move" -> {
                    store.save();
                    host.moveButtons();
                    return;
                }
                case "keys" -> {
                    keyPage = 0;
                    host.refresh();
                }
                case "back" -> {
                    keyPage = -1;
                    host.refresh();
                }
                case "page-" -> keyPage--;
                case "page+" -> keyPage++;
                case "coords" -> {
                    String text = Shortcuts.message(store, slot);
                    String space = text.isEmpty() || text.endsWith(" ") ? "" : " ";
                    if (text.length() + space.length() + 8 <= Shortcuts.MAX_MESSAGE) {
                        store.setText(setting("text"), text + space + "{coords}");
                        host.refresh();
                    }
                }
                case "screen" -> store.set(hud() + "on", store.get(hud() + "on", 0) > 0 ? 0 : 1);
                case "delete" -> delete();
                case "copy" -> copy();
                default -> {
                }
            }
        }
        store.save();
    }

    /** Asks once more, then empties this place. */
    private void delete() {
        if (!sure) {
            sure = true;
            return;
        }
        sure = false;
        store.set(setting("type"), Shortcuts.EMPTY);
        for (String what : new String[] {"name", "text", "key", "keylabel"}) {
            store.setText(setting(what), "");
        }
        store.set(hud() + "on", 0);
        Hud.resetBox(store, Hud.FIRST_SHORTCUT + slot);
        host.refresh();
    }

    private void copy() {
        int to = free();
        if (to < 0) {
            host.sound("error");
            return;
        }
        store.set(Shortcuts.setting(to, "type"), Shortcuts.type(store, slot));
        for (String what : new String[] {"name", "text", "key", "keylabel"}) {
            store.setText(Shortcuts.setting(to, what), store.text(setting(what), ""));
        }
        String target = "hud." + Hud.KEYS[Hud.FIRST_SHORTCUT + to] + ".";
        store.set(target + "color", store.get(hud() + "color", 0));
        store.set(target + "on", 1);
        slot = to;
        host.refresh();
    }

    /** The middle of a button that is on screen, or null. Used by the tests. */
    public int[] find(String id) {
        for (Button button : buttons) {
            if (button.id().equals(id)) {
                Area a = button.area();
                return new int[] {a.x() + a.w() / 2, a.y() + a.h() / 2};
            }
        }
        return null;
    }
}
