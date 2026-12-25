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
        // dim the background, then shadow, border and panel
        g.fill(0, 0, width, height, 0x66050A18);
        Draw.round(g, x - 4, y - 2, PANEL_WIDTH + 8, PANEL_HEIGHT + 8, 14, 0x55000000);
        Draw.round(g, x - 1, y - 1, PANEL_WIDTH + 2, PANEL_HEIGHT + 2, 11, 0xFFDCE8FF, 0xFF2F7BFF);
        Draw.round(g, x, y, PANEL_WIDTH, PANEL_HEIGHT, 10, 0xFA132447, 0xFA0A1228);

        // header
        Draw.round(g, x + 6, y + 6, PANEL_WIDTH - 12, 26, 8, 0xFF4C97FF, 0xFF1F55D6);
        Draw.circle(g, x + 12, y + 11, 16, WHITE, WHITE);
        g.centeredText(font, "S", x + 21, y + 15, 0xFF1F55D6);
        g.text(font, "Static", x + 34, y + 15, WHITE);
        Draw.circle(g, x + PANEL_WIDTH - 30, y + 10, 18, 0x40FFFFFF, 0x40FFFFFF);
        g.centeredText(font, "x", x + PANEL_WIDTH - 21, y + 14, WHITE);

        // tabs on the left
        for (int i = 0; i < TABS.length; i++) {
            int tabY = y + TAB_TOP + i * TAB_STEP;
            if (i == tab) {
                Draw.round(g, x + 6, tabY, SIDE - 8, 28, 7, 0xFF2F7BFF, 0xFF2462E0);
                Draw.round(g, x + 9, tabY + 7, 3, 14, 1, WHITE);
            } else {
                Draw.round(g, x + 6, tabY, SIDE - 8, 28, 7, 0x22FFFFFF);
            }
            g.text(font, TABS[i], x + 17, tabY + 10, i == tab ? WHITE : SOFT);
        }

        // preview cards on the right
        int cardX = x + SIDE + 6;
        int cardWidth = PANEL_WIDTH - SIDE - 12;
        g.text(font, TABS[tab] + " - coming in Stage " + STAGE[tab], cardX + 2, y + TAB_TOP + 2, SOFT);
        for (int i = 0; i < COMING[tab].length; i++) {
            int cardY = y + TAB_TOP + 16 + i * 36;
            Draw.round(g, cardX, cardY, cardWidth, 31, 8, 0x26FFFFFF, 0x14FFFFFF);
            g.text(font, COMING[tab][i], cardX + 10, cardY + 12, WHITE);
            Draw.round(g, cardX + cardWidth - 40, cardY + 10, 30, 11, 5, 0x33FFFFFF);
            g.text(font, "Soon", cardX + cardWidth - 36, cardY + 12, SOFT);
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
            if (x >= 0 && x < SIDE && y >= TAB_TOP && y < TAB_TOP + TABS.length * TAB_STEP) {
                tab = (int) ((y - TAB_TOP) / TAB_STEP);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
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
