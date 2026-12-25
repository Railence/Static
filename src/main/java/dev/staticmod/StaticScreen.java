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
    private static final String[] NOTES = {
        "Video sliders come in Stage 3",
        "Ball settings come in Stage 4",
        "Screen info comes in Stage 5",
        "Comfort features come in Stage 6"
    };
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0xF0101C38;
    private static final int BLUE = 0xFF2F7BFF;
    private static final int DARK_BLUE = 0xFF1D3361;
    private static final int PANEL_WIDTH = 260;
    private static final int PANEL_HEIGHT = 150;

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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        graphics.fill(x - 1, y - 1, x + PANEL_WIDTH + 1, y + PANEL_HEIGHT + 1, WHITE);
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, PANEL);
        graphics.fill(x, y, x + PANEL_WIDTH, y + 24, BLUE);
        graphics.text(font, "Static", x + 8, y + 8, WHITE);
        graphics.text(font, "X", x + PANEL_WIDTH - 15, y + 8, WHITE);

        int tabWidth = PANEL_WIDTH / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tabX = x + i * tabWidth;
            graphics.fill(tabX + 2, y + 28, tabX + tabWidth - 2, y + 48, i == tab ? BLUE : DARK_BLUE);
            graphics.centeredText(font, TABS[i], tabX + tabWidth / 2, y + 34, WHITE);
        }
        graphics.centeredText(font, NOTES[tab], x + PANEL_WIDTH / 2, y + 95, WHITE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double x = event.x() - left();
            double y = event.y() - top();
            // Large touch area around the X
            if (x >= PANEL_WIDTH - 28 && x < PANEL_WIDTH && y >= 0 && y < 24) {
                onClose();
                return true;
            }
            if (x >= 0 && x < PANEL_WIDTH && y >= 28 && y < 48) {
                tab = Math.min(TABS.length - 1, (int) (x / (PANEL_WIDTH / TABS.length)));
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
