package com.kimetsu.eternalnight.client.inventory.mixin;

import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.world.item.crafting.display.RecipeDisplay;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No crafting in KIMETSU, so no "new recipes unlocked" toasts. */
@Mixin(RecipeToast.class)
public abstract class RecipeToastMixin {

    @Inject(method = "addOrUpdate", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$noRecipeToast(ToastManager manager, RecipeDisplay display, CallbackInfo ci) {
        ci.cancel();
    }
}
