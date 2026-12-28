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
            ACCENT, ACCENT_2, ACCENT_LIGHT, ACCENT_DEEP, ACCENT_PALE, ON_ACCENT, TRACK, LINE, EDGE,
            HERO, HERO_2, CARD_FROM, CARD_TO, POP_FROM, POP_VIVID, POP_LIGHT, POP_TO;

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
        PANEL_BOTTOM = alpha(Shapes.mix(base, BLACK, dark ? 0.25 : 0), 0xF4);
        RAIL = alpha(dark ? Shapes.mix(base, BLACK, 0.45) : Shapes.mix(base, WHITE, 0.6), 0xF6);
        MUTED = Shapes.mix(TEXT, base, 0.2);
        FAINT = Shapes.mix(TEXT, base, 0.32);
        // keep highlights visible even when both colours are nearly the same
        int accent = 0xFF000000 | secondary;
        for (int i = 0; i < 4 && Math.abs(light(accent) - light(base)) < 0.2; i++) {
            accent = Shapes.mix(accent, TEXT, 0.35);
        }
        ACCENT = accent;
        // the other end of every gradient: the same colour leaning towards the next one round
        float[] hsv = ColorPicker.hsv(accent);
        ACCENT_2 = BLACK | ColorPicker.rgb((hsv[0] + 0.935f) % 1, hsv[1] * 0.95f, hsv[2] * 0.96f);
        // the pop-up stays colourful: with a white or grey accent it falls back to Static's blue
        int vivid = hsv[1] < 0.2 ? BLACK | DEFAULT_SECONDARY : accent;
        float[] bright = ColorPicker.hsv(vivid);
        POP_VIVID = vivid;
        POP_FROM = Shapes.mix(vivid, BLACK, 0.45);
        POP_TO = BLACK | ColorPicker.rgb((bright[0] + 0.935f) % 1, bright[1] * 0.95f, bright[2] * 0.88f);
        POP_LIGHT = Shapes.mix(POP_TO, WHITE, 0.2);
        PANEL_TOP = alpha(Shapes.mix(base, accent, dark ? 0.2 : 0.1), 0xF6);
        CARD_FROM = alpha(Shapes.mix(TEXT, accent, 0.45), dark ? 0x22 : 0x1C);
        CARD_TO = alpha(TEXT, 0x08);
        ACCENT_LIGHT = Shapes.mix(accent, dark ? WHITE : BLACK, 0.16); // for small text
        ACCENT_DEEP = Shapes.mix(accent, BLACK, 0.28);
        ACCENT_PALE = Shapes.mix(base, accent, dark ? 0.24 : 0.18);
        ON_ACCENT = light(accent) < 0.62 ? WHITE : 0xFF0B1428;
        TRACK = Shapes.mix(base, TEXT, 0.15);
        LINE = alpha(TEXT, 0x1A);
        EDGE = alpha(Shapes.mix(accent, TEXT, 0.25), 0x66);
        // the banner stays dark in every theme, like the logo's background
        HERO = Shapes.mix(BLACK, accent, 0.5);
        HERO_2 = Shapes.mix(BLACK, ACCENT_2, 0.14);
    }

    static double light(int c) {
        return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255;
    }

    private static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }
}
