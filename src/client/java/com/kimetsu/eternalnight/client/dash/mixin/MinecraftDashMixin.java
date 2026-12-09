package com.kimetsu.eternalnight.client.dash.mixin;

import com.kimetsu.eternalnight.client.dash.DashClient;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No swing during the dash lock (the server also drops the hit). */
@Mixin(Minecraft.class)
public abstract class MinecraftDashMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kimetsu$noAttackWhileDashing(CallbackInfoReturnable<Boolean> cir) {
        if (DashClient.localDashing()) {
            cir.setReturnValue(false);
        }
    }
}
