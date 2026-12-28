package dev.staticmod.ui;

/**
 * The player's own buttons. Each one sends a chat message or command, puts text in the chat,
 * or presses a key. One tap does it once: there is deliberately no repeating.
 */
public final class Shortcuts {
    public static final int COUNT = 8;
    public static final int EMPTY = 0;
    public static final int SEND = 1;
    public static final int FILL = 2;
    public static final int KEY = 3;
    public static final String[] TYPES = {"Nothing", "Send Message", "Type in Chat", "Press a Key"};
    /** The longest message a server accepts. */
    public static final int MAX_MESSAGE = 256;

    private Shortcuts() {
    }

    public static String setting(int slot, String what) {
        return "short." + (slot + 1) + "." + what;
    }

    public static int type(HudEditor.Store store, int slot) {
        int type = (int) store.get(setting(slot, "type"), EMPTY);
        return type >= 0 && type < TYPES.length ? type : EMPTY;
    }

    public static String message(HudEditor.Store store, int slot) {
        return store.text(setting(slot, "text"), "");
    }

    /** The name the player gave, or else something that says what it does. */
    public static String name(HudEditor.Store store, int slot) {
        String name = store.text(setting(slot, "name"), "").trim();
        if (name.isEmpty()) {
            int type = type(store, slot);
            if (type == KEY) {
                name = store.text(setting(slot, "keylabel"), "Esc");
            } else if (type != EMPTY) {
                name = message(store, slot).trim();
            }
        }
        if (name.isEmpty()) {
            return "Shortcut " + (slot + 1);
        }
        return name.length() > 16 ? name.substring(0, 15) + ".." : name;
    }

    /** One line saying what the shortcut does. */
    public static String about(HudEditor.Store store, int slot) {
        int type = type(store, slot);
        String what = switch (type) {
            case SEND -> "sends " + message(store, slot);
            case FILL -> "types " + message(store, slot);
            case KEY -> "presses " + store.text(setting(slot, "keylabel"), "Esc");
            default -> "";
        };
        return type == EMPTY ? "Not set up yet" : name(store, slot) + ": " + what;
    }

    /** Swaps {coords}, {x}, {y} and {z} for where the player stands. */
    public static String expand(String text, int x, int y, int z) {
        String result = text.replace("{coords}", x + " " + y + " " + z).replace("{x}", Integer.toString(x))
                .replace("{y}", Integer.toString(y)).replace("{z}", Integer.toString(z)).trim();
        return result.length() > MAX_MESSAGE ? result.substring(0, MAX_MESSAGE) : result;
    }

    /** A few ready-made ones, added once. */
    public static void addExamples(HudEditor.Store store) {
        if (store.get("short.ready", 0) > 0) {
            return;
        }
        String[][] examples = {{"GG", "gg"}, {"Hello", "hello"}, {"My Coords", "I'm at {coords}"}};
        for (int i = 0; i < examples.length; i++) {
            store.set(setting(i, "type"), SEND);
            store.setText(setting(i, "name"), examples[i][0]);
            store.setText(setting(i, "text"), examples[i][1]);
        }
        store.set("short.ready", 1);
        store.save();
    }
}
