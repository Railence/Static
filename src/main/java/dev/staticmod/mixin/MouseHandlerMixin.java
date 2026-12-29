package dev.staticmod.mixin;

import dev.staticmod.PlayTouch;
import dev.staticmod.StaticClient;
import dev.staticmod.VirtualMouse;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;
    @Shadow private double xpos;
    @Shadow private double ypos;

    @Shadow public abstract void onMove(long window, double x, double y, double dx, double dy);

    @Shadow public abstract void onButton(long window, MouseButtonInfo button, int action);

    /** The window the game's mouse events name; learned from the events themselves. */
    @Unique private long static$window;

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void static$move(long window, double x, double y, double dx, double dy, CallbackInfo ci) {
        static$window = window;
        if (VirtualMouse.INSTANCE.blocks()) {
            ci.cancel();
        } else {
            VirtualMouse.INSTANCE.follow(x, y);
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void static$button(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        static$window = window;
        if (VirtualMouse.INSTANCE.blocks()) {
            ci.cancel();
        }
    }

    /**
     * Puts finger movement into the normal mouse movement, so the game's own camera code
     * (sensitivity, invert, cinematic camera, spyglass) handles it.
     */
    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
    private void static$readFingers(CallbackInfo ci) {
        long window = static$window != 0 ? static$window : Minecraft.getInstance().getWindow().handle();
        VirtualMouse.INSTANCE.frame(Minecraft.getInstance(), new VirtualMouse.Game() {
            @Override
            public void move(double x, double y) {
                onMove(window, x, y, x - xpos, y - ypos);
            }

            @Override
            public void button(boolean down) {
                onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0),
                        down ? InputConstants.PRESS : InputConstants.RELEASE);
            }
        });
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
