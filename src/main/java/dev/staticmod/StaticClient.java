package dev.staticmod;

import dev.staticmod.ui.BallMenu;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;

public class StaticClient implements ClientModInitializer {
    static KeyMapping openKey;
    public static PlayTouch controls;
    static FloatingBall ball;
    private static String notice = "";
    private static long noticeUntil;
    private static Screen lastScreen;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("static", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.static.open", InputConstants.KEY_RSHIFT, category));

        Touch.start();
        // read the launcher settings now, while they still match the window
        LookSpeed.measure(0, 0, 0);
        ball = new FloatingBall();
        controls = new PlayTouch(ball);

        // Keybind while playing
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.gui.screen() != lastScreen) {
                lastScreen = client.gui.screen();
                ball.cancelPress();
            }
            if (ball.holdDue()) {
                holdAction(client, client.gui.screen());
            }
            if (controls.takeTap() && client.gui.screen() == null) {
                openMenu(client, null);
            }
            while (openKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    openMenu(client, null);
                }
            }
        });

        // Ball while playing (menus draw their own copy)
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("static", "ball"), (graphics, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.gui.screen() == null) {
                GameHud.draw(client, graphics);
                controls.followBall(graphics.guiWidth(), graphics.guiHeight());
                ball.draw(graphics, graphics.guiWidth(), graphics.guiHeight(), true);
                drawNotice(graphics, graphics.guiWidth());
            }
        });

        // Floating ball on every menu screen
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof StaticScreen || screen instanceof HudEditScreen
                    || screen instanceof BallMenuScreen) {
                return;
            }
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                ball.draw(graphics, s.width, s.height, false);
                drawNotice(graphics, s.width);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) ->
                    !ball.press(event, s.width, s.height));
            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) ->
                    !ball.drag(event, s.width, s.height));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                FloatingBall.Release result = ball.release(event);
                if (result == FloatingBall.Release.TAP) {
                    openMenu(client, s);
                }
                return result == FloatingBall.Release.NOT_OURS;
            });
        });
    }

    /** Runs what holding the ball is set to: 1 Screenshot, 2 Keybind, 3 the small menu. */
    private static void holdAction(Minecraft client, Screen parent) {
        int action = (int) Settings.INSTANCE.get("ball.hold", 0);
        if (action != 3) {
            comingSoon(client, action);
            return;
        }
        if (parent instanceof AbstractContainerScreen && client.player != null) {
            client.player.closeContainer();
            parent = null;
        }
        client.gui.setScreen(new BallMenuScreen(parent));
    }

    /** The actions themselves are added in later versions. */
    static void comingSoon(Minecraft client, int action) {
        notice = (action == 1 ? "Screenshot" : "Press " + KeyActions.label(client)) + ": not added yet";
        noticeUntil = System.currentTimeMillis() + 1500;
    }

    private static void drawNotice(GuiGraphicsExtractor graphics, int width) {
        if (System.currentTimeMillis() < noticeUntil) {
            BallMenu.notice(new McCanvas(graphics), notice, width);
        }
    }

    static void openMenu(Minecraft client, Screen parent) {
        // Chests and the inventory must be closed properly, not reopened later
        if (parent instanceof AbstractContainerScreen && client.player != null) {
            client.player.closeContainer();
            parent = null;
        }
        client.gui.setScreen(new StaticScreen(parent));
    }
}
