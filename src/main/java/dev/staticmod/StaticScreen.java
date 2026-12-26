package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The blue and white Static menu. Tabs are empty until later stages. */
class StaticScreen extends Screen {
    private static final String[] TABS = {"Video", "Static", "HUD", "Comfort"};
    /** What each tab will hold. These are not working switches yet. */
    private static final String[][] COMING = {
        {"Render distance", "Simulation distance", "Brightness"},
        {"Ball opacity", "Lock ball in place", "Hide ball"},
        {"FPS counter", "Coordinates", "Armor durability"},
        {"Zoom", "Toggle sprint", "Waypoints"}
    };
    private static final int[] STAGE = {3, 4, 5, 6};
    private static final int WHITE = 0xFFFFFFFF;
    private static final int SOFT = 0xFF8FA6D6;
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 170;
    private static final int SIDE = 84;
    private static final int TAB_TOP = 38;
    private static final int TAB_STEP = 32;

    private final Screen parent;
    private int tab;
    /** Which video slider the finger is on, or -1. */
    private int dragging = -1;
    private int dragValue;

    private static final String[] SLIDERS = {"Render distance", "Simulation distance", "Brightness"};
    private static final int[] MIN = {2, 5, 0};
    private static final int[] MAX = {32, 32, 100};
    private static final int ROW = 40;

    StaticScreen(Screen parent) {
        super(Component.literal("Static"));
        this.parent = parent;
    }

    private int left() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        // flat dark panel with one blue line at the top
        g.fill(0, 0, width, height, 0x80040812);
        Draw.round(g, x, y, PANEL_WIDTH, PANEL_HEIGHT, 12, 0xFA0E1628);
        Draw.round(g, x + 12, y, PANEL_WIDTH - 24, 2, 1, 0xFF3D8BFF);

        g.text(font, "STATIC", x + 12, y + 13, WHITE);
        g.text(font, Touch.detected ? "Direct touch: on"
                        : Touch.connected ? "Direct touch: ready" : "Direct touch: off",
                x + 60, y + 13, SOFT);
        g.centeredText(font, "x", x + PANEL_WIDTH - 17, y + 12, WHITE);
        g.fill(x + SIDE, y + TAB_TOP, x + SIDE + 1, y + PANEL_HEIGHT - 10, 0x22FFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int tabY = y + TAB_TOP + i * TAB_STEP;
            if (i == tab) {
                Draw.round(g, x + 8, tabY, SIDE - 16, 26, 8, 0xFF2F74F0);
            }
            g.text(font, TABS[i], x + 17, tabY + 9, i == tab ? WHITE : SOFT);
        }

        int rowX = x + SIDE + 12;
        int rowWidth = PANEL_WIDTH - SIDE - 24;
        if (tab == 0) {
            for (int i = 0; i < SLIDERS.length; i++) {
                drawSlider(g, i, rowX, y + TAB_TOP + i * ROW, rowWidth);
            }
            return;
        }
        if (tab == 1) {
            g.text(font, "Look speed copied from launcher:", rowX, y + TAB_TOP + 10, WHITE);
            g.text(font, LookSpeed.describe(), rowX, y + TAB_TOP + 28, SOFT);
            g.text(font, "Ball settings come later", rowX, y + TAB_TOP + 58, SOFT);
            return;
        }
        g.text(font, "Coming in Stage " + STAGE[tab], rowX, y + TAB_TOP + 4, SOFT);
        for (int i = 0; i < COMING[tab].length; i++) {
            int rowY = y + TAB_TOP + 20 + i * 34;
            g.text(font, COMING[tab][i], rowX, rowY + 10, WHITE);
            // switch drawn as "off": not working yet
            Draw.round(g, rowX + rowWidth - 24, rowY + 7, 24, 13, 6, 0xFF26324D);
            Draw.circle(g, rowX + rowWidth - 22, rowY + 9, 9, SOFT, SOFT);
            g.fill(rowX, rowY + 29, rowX + rowWidth, rowY + 30, 0x1AFFFFFF);
        }
    }

    private int current(int i) {
        if (i == 0) {
            return minecraft.options.renderDistance().get();
        }
        if (i == 1) {
            return minecraft.options.simulationDistance().get();
        }
        return (int) Math.round(minecraft.options.gamma().get() * 100);
    }

    private void drawSlider(GuiGraphicsExtractor g, int i, int x, int y, int w) {
        int value = dragging == i ? dragValue : current(i);
        String text = i == 2 ? value + "%" : value + " chunks";
        g.text(font, SLIDERS[i], x, y + 4, WHITE);
        g.text(font, text, x + w - font.width(text), y + 4, SOFT);
        int fill = (int) Math.round((value - MIN[i]) / (double) (MAX[i] - MIN[i]) * (w - 12));
        fill = Math.max(0, Math.min(w - 12, fill));
        Draw.round(g, x, y + 21, w, 6, 3, 0xFF26324D);
        Draw.round(g, x, y + 21, fill + 6, 6, 3, 0xFF2F74F0);
        Draw.circle(g, x + fill, y + 18, 12, WHITE, 0xFFD6E4FF);
    }

    /** Turns the finger's horizontal place into a slider value. */
    private void slideTo(double mouseX) {
        int trackX = left() + SIDE + 12;
        int trackWidth = PANEL_WIDTH - SIDE - 24;
        double share = Math.max(0, Math.min(1, (mouseX - trackX - 6) / (trackWidth - 12)));
        dragValue = (int) Math.round(MIN[dragging] + share * (MAX[dragging] - MIN[dragging]));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != -1) {
            slideTo(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    /** The setting changes when the finger lifts, so the world reloads only once. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging == -1) {
            return super.mouseReleased(event);
        }
        if (dragging == 0) {
            minecraft.options.renderDistance().set(dragValue);
        } else if (dragging == 1) {
            minecraft.options.simulationDistance().set(dragValue);
        } else {
            minecraft.options.gamma().set(dragValue / 100.0);
        }
        minecraft.options.save();
        dragging = -1;
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double x = event.x() - left();
            double y = event.y() - top();
            // Large touch area around the close button
            if (x >= PANEL_WIDTH - 38 && x < PANEL_WIDTH && y >= 0 && y < 34) {
                onClose();
                return true;
            }
            if (tab == 0 && x >= SIDE + 4 && x < PANEL_WIDTH
                    && y >= TAB_TOP && y < TAB_TOP + SLIDERS.length * ROW) {
                dragging = (int) ((y - TAB_TOP) / ROW);
                slideTo(event.x());
                return true;
            }
            if (x >= 0 && x < SIDE && y >= TAB_TOP && y < TAB_TOP + TABS.length * TAB_STEP) {
                tab = (int) ((y - TAB_TOP) / TAB_STEP);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** The world keeps running behind the menu. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (StaticClient.openKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
