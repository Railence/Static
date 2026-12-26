package dev.staticmod.mixin;

import dev.staticmod.PlayTouch;
import dev.staticmod.StaticClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    /**
     * Puts finger movement into the normal mouse movement, so the game's own camera code
     * (sensitivity, invert, cinematic camera, spyglass) handles it.
     */
    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
    private void static$readFingers(CallbackInfo ci) {
        PlayTouch controls = StaticClient.controls;
        if (controls == null) {
            return;
        }
        controls.frame(Minecraft.getInstance());
        if (controls.ownsCamera() && Minecraft.getInstance().gui.screen() == null) {
            accumulatedDX = controls.takeMoveX();
            accumulatedDY = controls.takeMoveY();
        }
    }
}
