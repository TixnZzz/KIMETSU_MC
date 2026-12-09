package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.book.CharacterBookScreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The character book draws its own ink hover frame, so skip the vanilla white one there. */
@Mixin(AbstractContainerScreen.class)
public abstract class BookSlotHighlightMixin {

    @Inject(method = "renderSlotHighlightBack", at = @At("HEAD"), cancellable = true)
    private void kimetsu$skipBack(GuiGraphics g, CallbackInfo ci) {
        if ((Object) this instanceof CharacterBookScreen) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSlotHighlightFront", at = @At("HEAD"), cancellable = true)
    private void kimetsu$skipFront(GuiGraphics g, CallbackInfo ci) {
        if ((Object) this instanceof CharacterBookScreen) {
            ci.cancel();
        }
    }
}
