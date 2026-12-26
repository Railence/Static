package dev.staticmod.mixin;

import dev.staticmod.StaticClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
    private void static$readFingers(CallbackInfo ci) {
        if (StaticClient.controls != null) {
            StaticClient.controls.frame(Minecraft.getInstance());
        }
    }

    /** Stops the launcher's own camera movement while a finger is being tracked. */
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void static$ignoreMouse(double time, CallbackInfo ci) {
        if (StaticClient.controls != null && StaticClient.controls.ownsCamera()) {
            ci.cancel();
        }
    }
}
