package dev.staticmod.ui;

/** One line of a menu page. Every value is a whole number: switches are 0 or 1, choices count from 0. */
public record Row(Kind kind, String id, String name, String help,
                  int min, int max, int step, String unit, String[] choices) {
    public enum Kind { SECTION, SLIDER, SWITCH, CHOICE, BUTTON, INFO, COLORS, HERO, HINT, KEY }

    static Row section(String name) {
        return new Row(Kind.SECTION, "", name, "", 0, 0, 1, "", null);
    }

    static Row slider(String id, String name, String help, int min, int max, int step, String unit) {
        return new Row(Kind.SLIDER, id, name, help, min, max, step, unit, null);
    }

    static Row toggle(String id, String name, String help) {
        return new Row(Kind.SWITCH, id, name, help, 0, 1, 1, "", null);
    }

    static Row choice(String id, String name, String help, String... choices) {
        return new Row(Kind.CHOICE, id, name, help, 0, choices.length - 1, 1, "", choices);
    }

    static Row button(String id, String name, String help, String label) {
        return new Row(Kind.BUTTON, id, name, help, 0, 0, 1, label, null);
    }

    /** The value on the right comes from the game. */
    static Row info(String id, String name, String help) {
        return new Row(Kind.INFO, id, name, help, 0, 0, 1, "", null);
    }

    /** The banner with live numbers on the Home tab. */
    static Row hero() {
        return new Row(Kind.HERO, "", "Static", "", 0, 0, 1, "", null);
    }

    static Row hint(String text) {
        return new Row(Kind.HINT, "", text, "", 0, 0, 1, "", null);
    }

    /** One entry in the list of keys; its place in the list is kept in min. */
    static Row key(int index, String name) {
        return new Row(Kind.KEY, "", name, "", index, index, 1, "", null);
    }

    static Row colors() {
        return new Row(Kind.COLORS, "", "Colors", "", 0, 0, 1, "", null);
    }

    boolean canPin() {
        return kind == Kind.SLIDER || kind == Kind.SWITCH || kind == Kind.CHOICE || kind == Kind.BUTTON;
    }

    int height() {
        return switch (kind) {
            case SECTION -> 20;
            case SLIDER -> 45;
            case CHOICE -> 47;
            case KEY -> 25;
            case COLORS -> ColorPicker.HEIGHT + 4;
            case HERO -> 74;
            default -> 32;
        };
    }
}
