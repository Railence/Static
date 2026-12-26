package dev.staticmod.ui;

/** All menu colours, worked out from the two colours the player picks. */
public final class Theme {
    /** Menu background colour. */
    public static final int DEFAULT_PRIMARY = 0xE4F0FF;
    /** Buttons, sliders and highlights. */
    public static final int DEFAULT_SECONDARY = 0x2F7DF0;

    public static final int BACKDROP = 0x33102B55;
    public static final int EDGE = 0x99FFFFFF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GOOD = 0xFF22A865;
    public static final int WARN = 0xFFE09A1E;
    public static final int DANGER = 0xFFE04848;

    public static int PANEL_TOP, PANEL_BOTTOM, GLASS, CARD, TEXT, MUTED, FAINT,
            ACCENT, ACCENT_LIGHT, ACCENT_PALE, ON_ACCENT, TRACK, LINE;

    static {
        apply(DEFAULT_PRIMARY, DEFAULT_SECONDARY);
    }

    private Theme() {
    }

    public static void apply(int primary, int secondary) {
        int base = 0xFF000000 | primary;
        boolean dark = light(base) < 0.55;
        TEXT = dark ? 0xFFF3F7FF : 0xFF132849;
        int card = Shapes.mix(base, WHITE, dark ? 0.09 : 0.75);
        CARD = alpha(card, 0xDD);
        GLASS = alpha(card, 0x80);
        PANEL_TOP = alpha(Shapes.mix(base, WHITE, dark ? 0.03 : 0.3), 0xE8);
        PANEL_BOTTOM = alpha(base, 0xE0);
        MUTED = Shapes.mix(TEXT, card, 0.22);
        FAINT = Shapes.mix(TEXT, card, 0.36);
        // keep highlights visible even when both colours are nearly the same
        int accent = 0xFF000000 | secondary;
        for (int i = 0; i < 4 && Math.abs(light(accent) - light(card)) < 0.18; i++) {
            accent = Shapes.mix(accent, TEXT, 0.3);
        }
        ACCENT = accent;
        ACCENT_LIGHT = Shapes.mix(accent, WHITE, 0.14);
        ACCENT_PALE = Shapes.mix(card, accent, 0.18);
        ON_ACCENT = light(accent) < 0.62 ? WHITE : 0xFF132849;
        TRACK = Shapes.mix(card, TEXT, 0.14);
        LINE = alpha(TEXT, 0x22);
    }

    static double light(int c) {
        return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255;
    }

    private static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }
}
