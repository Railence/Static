package dev.staticmod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.staticmod.ui.Menu;
import dev.staticmod.ui.Shortcuts;
import dev.staticmod.ui.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Connects the Static menu to the game. */
class StaticScreen extends Screen implements Menu.Host {
    private final Screen parent;
    private final Menu menu;

    StaticScreen(Screen parent) {
        super(Component.literal("Static"));
        this.parent = parent;
        this.menu = new Menu(this, Settings.INSTANCE, (int) Settings.INSTANCE.get("menu.tab", 0));
    }

    /** No blur or darkening: what is behind stays visible through the glass menu. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // outside a world there is nothing behind the menu, so show the title screen's scenery
        if (minecraft.level == null) {
            extractPanorama(g, delta);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        menu.draw(new McCanvas(g), width, height, System.currentTimeMillis());
    }

    /** Leaves once the closing animation is over. */
    @Override
    public void tick() {
        if (menu.closeDue(System.currentTimeMillis())) {
            minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public void sound(String name) {
        Sounds.play(minecraft, name);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            menu.down(event.x(), event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        menu.move(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            menu.up(event.x(), event.y());
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        menu.wheel(vertical);
        return true;
    }

    @Override
    public int value(String id) {
        return GameOptions.value(minecraft, id);
    }

    /** Called when the finger lifts, so the world reloads only once. */
    @Override
    public void change(String id, int value) {
        GameOptions.change(minecraft, id, value);
    }

    @Override
    public String info(String id) {
        return switch (id) {
            case "ball.key" -> KeyActions.label(minecraft);
            case "slot.1", "slot.2", "slot.3", "slot.4", "slot.5", "slot.6", "slot.7", "slot.8" ->
                    Shortcuts.about(Settings.INSTANCE, id.charAt(5) - '1');
            case "version" -> FabricLoader.getInstance().getModContainer("static")
                    .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
            case "fps" -> Integer.toString(minecraft.getFps());
            case "ping" -> GameHud.ping(minecraft);
            case "time" -> GameHud.time();
            default -> "";
        };
    }

    @Override
    public void press(String id) {
        if (id.startsWith("slot.")) {
            minecraft.gui.setScreen(new ShortcutEditScreen(this, id.charAt(5) - '1'));
        } else if (id.equals("short_list")) {
            minecraft.gui.setScreen(new ShortcutScreen(this));
        } else if (id.equals("edit_hud") || id.equals("short_move")) {
            minecraft.gui.setScreen(new HudEditScreen(this));
        } else if (id.equals("ball_reset")) {
            StaticClient.ball.resetPosition();
        } else if (id.equals("reset_colors")) {
            Settings.INSTANCE.color(0, Theme.DEFAULT_PRIMARY);
            Settings.INSTANCE.color(1, Theme.DEFAULT_SECONDARY);
            Settings.INSTANCE.save();
        }
    }

    @Override
    public void tabChanged(int tab) {
        Settings.INSTANCE.set("menu.tab", tab);
        Settings.INSTANCE.save();
    }

    @Override
    public int color(int slot) {
        return Settings.INSTANCE.color(slot);
    }

    @Override
    public void color(int slot, int rgb) {
        Settings.INSTANCE.color(slot, rgb);
    }

    @Override
    public void saveColors() {
        Settings.INSTANCE.save();
    }

    @Override
    public java.util.List<String> keys() {
        return KeyActions.labels(minecraft);
    }

    @Override
    public int key() {
        return KeyActions.chosen(minecraft);
    }

    @Override
    public void key(int index) {
        KeyActions.choose(minecraft, index);
    }

    @Override
    public void close() {
        onClose();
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

    /** Esc, the keybind and the X button all fade the menu out first. */
    @Override
    public void onClose() {
        menu.requestClose();
    }
}
