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
        if (tab == 1) {
            int top = y + TAB_TOP;
            g.text(font, "Look speed", rowX, top + 14, WHITE);
            Draw.round(g, rowX + rowWidth - 100, top + 6, 26, 24, 7, 0xFF2F74F0);
            g.centeredText(font, "-", rowX + rowWidth - 87, top + 14, WHITE);
            g.centeredText(font, LookSpeed.percent() + "%", rowX + rowWidth - 50, top + 14, WHITE);
            Draw.round(g, rowX + rowWidth - 26, top + 6, 26, 24, 7, 0xFF2F74F0);
            g.centeredText(font, "+", rowX + rowWidth - 13, top + 14, WHITE);
            g.text(font, "More ball settings come later", rowX, top + 48, SOFT);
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
            if (tab == 1 && y >= TAB_TOP && y < TAB_TOP + 36) {
                double right = PANEL_WIDTH - 12;
                if (x >= right - 106 && x < right - 70) {
                    LookSpeed.change(-10);
                    return true;
                }
                if (x >= right - 30 && x <= right + 6) {
                    LookSpeed.change(10);
                    return true;
                }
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
