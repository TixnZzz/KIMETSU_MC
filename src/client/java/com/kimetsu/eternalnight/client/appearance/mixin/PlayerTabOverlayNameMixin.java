package com.kimetsu.eternalnight.client.appearance.mixin;

import com.kimetsu.eternalnight.character.AppearanceSync;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The tab list shows character names too. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayNameMixin {

    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void kimetsu$characterName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        String name = AppearanceSync.clientNames.apply(info.getProfile().id());
        if (name != null) {
            cir.setReturnValue(Component.literal(name).withStyle(cir.getReturnValue().getStyle()));
        }
    }
}
