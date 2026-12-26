package dev.staticmod.ui;

/** One line of a menu page. "soon" rows are drawn greyed out and do nothing yet. */
public record Row(Kind kind, String id, String name, String help, boolean soon,
                  int min, int max, String unit, String[] choices) {
    public enum Kind { SECTION, SLIDER, SWITCH, CHOICE, BUTTON, INFO, COLORS }

    static Row section(String name) {
        return new Row(Kind.SECTION, "", name, "", false, 0, 0, "", null);
    }

    static Row slider(String id, String name, String help, int min, int max, String unit) {
        return new Row(Kind.SLIDER, id, name, help, false, min, max, unit, null);
    }

    static Row soonSlider(String name, String help) {
        return new Row(Kind.SLIDER, "", name, help, true, 0, 100, "", null);
    }

    static Row soonSwitch(String name, String help) {
        return new Row(Kind.SWITCH, "", name, help, true, 0, 0, "", null);
    }

    static Row soonChoice(String name, String help, String... choices) {
        return new Row(Kind.CHOICE, "", name, help, true, 0, 0, "", choices);
    }

    static Row button(String id, String name, String help, String label) {
        return new Row(Kind.BUTTON, id, name, help, false, 0, 0, label, null);
    }

    static Row soonButton(String name, String help, String label) {
        return new Row(Kind.BUTTON, "", name, help, true, 0, 0, label, null);
    }

    /** The value on the right comes from the game. */
    static Row info(String id, String name, String help) {
        return new Row(Kind.INFO, id, name, help, false, 0, 0, "", null);
    }

    static Row colors() {
        return new Row(Kind.COLORS, "", "Colours", "", false, 0, 0, "", null);
    }

    int height() {
        return switch (kind) {
            case SECTION -> 16;
            case SLIDER -> 40;
            case COLORS -> ColorPicker.HEIGHT;
            case CHOICE -> 43;
            default -> 27;
        };
    }
}
