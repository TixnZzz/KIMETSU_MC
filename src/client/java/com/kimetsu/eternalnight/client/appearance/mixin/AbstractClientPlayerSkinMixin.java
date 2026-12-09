package com.kimetsu.eternalnight.client.appearance.mixin;

import com.kimetsu.eternalnight.client.appearance.ClientAppearance;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players with a created character wear their painted character skin, not their own. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerSkinMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void kimetsu$characterSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        PlayerSkin skin = ClientAppearance.skinOf(((AbstractClientPlayer) (Object) this).getUUID());
        if (skin != null) {
            cir.setReturnValue(skin);
        }
    }
}
