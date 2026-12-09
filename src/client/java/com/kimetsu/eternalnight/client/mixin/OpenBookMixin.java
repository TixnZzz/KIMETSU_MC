package com.kimetsu.eternalnight.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The vanilla survival inventory (E) is gone: the character book (I) replaces
 * it. Creative keeps E, because vanilla first opens InventoryScreen there and
 * swaps to the creative item picker in its init.
 */
@Mixin(Minecraft.class)
public abstract class OpenBookMixin {

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void kimetsu$blockSurvivalInventory(Screen screen, CallbackInfo ci) {
        Minecraft self = (Minecraft) (Object) this;
        if (screen != null && screen.getClass() == InventoryScreen.class
                && self.player != null
                && !self.player.getAbilities().instabuild) {
            ci.cancel();
        }
    }
}
