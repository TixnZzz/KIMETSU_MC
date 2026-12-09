package com.kimetsu.eternalnight.client.dash.mixin;

import com.kimetsu.eternalnight.client.dash.DashClient;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Q is the dash, not "drop item". Outside screens the dash key and the
 * vanilla drop key are both taken here, so nothing is thrown by accident
 * (the hand holds the weapon slot). Inside the inventory screen vanilla
 * keeps hover + Q and dragging out of the window, so items can still be dropped.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardDashMixin {

    @Shadow
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void kimetsu$dashKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        Minecraft client = this.minecraft;
        if (client == null || client.player == null || client.screen != null || client.getOverlay() != null) {
            return;
        }
        boolean dash = DashClient.DASH.matches(event);
        if (!dash && !client.options.keyDrop.matches(event)) {
            return;
        }
        ci.cancel();
        if (dash && action == GLFW.GLFW_PRESS) {
            DashClient.press(client);
        }
    }
}
