package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.ArtScrollClient;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Right click on an art scroll in any inventory screen reads it (see ArtScrollClient). */
@Mixin(AbstractContainerScreen.class)
public abstract class ArtScrollClickMixin {

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void kimetsu$readScroll(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        if (ArtScrollClient.tryRead(slot, button, type)) {
            ci.cancel();
        }
    }
}
