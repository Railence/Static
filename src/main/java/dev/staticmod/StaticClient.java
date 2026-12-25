package dev.staticmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Stage 1: only proves that Static loads. It adds one button to the title screen. */
public class StaticClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                Screens.getWidgets(screen).add(Button.builder(
                                Component.literal("Static"),
                                button -> button.setMessage(Component.literal("It works!")))
                        .bounds(4, 4, 80, 20)
                        .build());
            }
        });
    }
}
