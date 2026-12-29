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
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

public class StaticClient implements ClientModInitializer {
    static KeyMapping openKey;
    public static PlayTouch controls;
    static FloatingBall ball;
    private static final long NOTICE_MS = 2000;
    private static String notice = "";
    private static long noticeFrom;
    private static long noticeUntil;
    /** Above 0 while waiting for a frame without the ball, to take a clean screenshot. */
    private static int shotIn;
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
            KeyActions.tick();
            if (shotIn > 0 && --shotIn == 0) {
                // the answer arrives from the thread that saved the file
                Screenshot.grab(client.gameDirectory, client.gameRenderer.mainRenderTarget(),
                        message -> client.execute(() -> saved(client, message)));
            }
            if (ball.holdDue()) {
                holdAction(client, client.gui.screen());
            }
            if (controls.takeTap() && client.gui.screen() == null) {
                openMenu(client, null);
            }
            int button = controls.takeButton();
            if (button >= 0 && client.gui.screen() == null) {
                ShortcutActions.run(client, button);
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
                if (shotIn == 0) {
                    ball.draw(graphics, graphics.guiWidth(), graphics.guiHeight(), true);
                    drawNotice(graphics, graphics.guiWidth());
                }
            }
        });

        // The virtual mouse's arrow goes over every menu, Static's own too
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
                ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) ->
                        VirtualMouse.INSTANCE.draw(client, graphics, s.width, s.height)));

        // Floating ball on every menu screen
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof StaticScreen || screen instanceof HudEditScreen
                    || screen instanceof BallMenuScreen || screen instanceof ShortcutScreen
                    || screen instanceof ShortcutEditScreen) {
                return;
            }
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                if (shotIn == 0) {
                    ball.draw(graphics, s.width, s.height, false);
                    drawNotice(graphics, s.width);
                }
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
            run(client, action);
            return;
        }
        if (parent instanceof AbstractContainerScreen && client.player != null) {
            client.player.closeContainer();
            parent = null;
        }
        client.gui.setScreen(new BallMenuScreen(parent));
    }

    /** 1 takes a screenshot, 2 presses the chosen key. */
    static void run(Minecraft client, int action) {
        if (action == 1) {
            noticeUntil = 0;
            shotIn = 3;
        } else {
            String problem = KeyActions.press(client);
            if (problem != null) {
                say(problem);
                Sounds.play(client, "error");
            }
        }
    }

    private static void saved(Minecraft client, Component message) {
        say(message.getString());
        boolean failed = message.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("screenshot.failure");
        Sounds.play(client, failed ? "error" : "notify");
    }

    static void say(String text) {
        notice = text;
        noticeFrom = System.currentTimeMillis();
        noticeUntil = noticeFrom + NOTICE_MS;
    }

    private static void drawNotice(GuiGraphicsExtractor graphics, int width) {
        long now = System.currentTimeMillis();
        if (now < noticeUntil) {
            boolean still = Settings.INSTANCE.get("ui.motion", 1) <= 0;
            BallMenu.notice(new McCanvas(graphics), notice, width,
                    still ? 1000 : now - noticeFrom, still ? 1000 : noticeUntil - now);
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
