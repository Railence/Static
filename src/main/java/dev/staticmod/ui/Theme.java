package dev.staticmod.ui;

/** All menu colours, worked out from the two colours the player picks. */
public final class Theme {
    /** Menu background colour: a blue black. */
    public static final int DEFAULT_PRIMARY = 0x0B0F19;
    /** Buttons, sliders and highlights: the blue of the logo. */
    public static final int DEFAULT_SECONDARY = 0x2E86FF;

    public static final int BACKDROP = 0x66000308;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = 0xFF000000;
    public static final int GOOD = 0xFF2ECC82;
    public static final int WARN = 0xFFFFB02E;
    public static final int DANGER = 0xFFFF5563;

    public static int PANEL_TOP, PANEL_BOTTOM, RAIL, RAISED, CARD, TEXT, MUTED, FAINT,
            ACCENT, ACCENT_LIGHT, ACCENT_DEEP, ACCENT_PALE, ON_ACCENT, TRACK, LINE, EDGE, HERO;

    static {
        apply(DEFAULT_PRIMARY, DEFAULT_SECONDARY);
    }

    private Theme() {
    }

    public static void apply(int primary, int secondary) {
        int base = 0xFF000000 | primary;
        boolean dark = light(base) < 0.55;
        TEXT = dark ? 0xFFF4F7FF : 0xFF0B1428;
        RAISED = Shapes.mix(base, WHITE, dark ? 0.075 : 0.8);
        CARD = alpha(RAISED, 0xE0);
        PANEL_TOP = alpha(Shapes.mix(base, WHITE, dark ? 0.04 : 0.35), 0xF5);
        PANEL_BOTTOM = alpha(base, 0xF2);
        RAIL = alpha(dark ? Shapes.mix(base, BLACK, 0.45) : Shapes.mix(base, WHITE, 0.6), 0xF6);
        MUTED = Shapes.mix(TEXT, base, 0.3);
        FAINT = Shapes.mix(TEXT, base, 0.46);
        // keep highlights visible even when both colours are nearly the same
        int accent = 0xFF000000 | secondary;
        for (int i = 0; i < 4 && Math.abs(light(accent) - light(base)) < 0.2; i++) {
            accent = Shapes.mix(accent, TEXT, 0.35);
        }
        ACCENT = accent;
        ACCENT_LIGHT = Shapes.mix(accent, dark ? WHITE : BLACK, 0.16); // for small text
        ACCENT_DEEP = Shapes.mix(accent, BLACK, 0.28);
        ACCENT_PALE = Shapes.mix(base, accent, dark ? 0.24 : 0.18);
        ON_ACCENT = light(accent) < 0.62 ? WHITE : 0xFF0B1428;
        TRACK = Shapes.mix(base, TEXT, 0.15);
        LINE = alpha(TEXT, 0x1A);
        EDGE = alpha(Shapes.mix(accent, TEXT, 0.25), 0x66);
        // the banner stays dark in every theme, like the logo's background
        HERO = Shapes.mix(BLACK, accent, 0.09);
    }

    static double light(int c) {
        return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255;
    }

    private static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }
}
