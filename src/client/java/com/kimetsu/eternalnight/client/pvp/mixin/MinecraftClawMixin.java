package com.kimetsu.eternalnight.client.pvp.mixin;

import com.kimetsu.eternalnight.client.pvp.ThreadClawClient;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Right click of a bare-handed demon = Thread claw or the Blood Demon Art basic combo instead of the vanilla use. */
@Mixin(Minecraft.class)
public abstract class MinecraftClawMixin {

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void kimetsu$threadClaw(CallbackInfo ci) {
        if (ThreadClawClient.onUse((Minecraft) (Object) this)
                || com.kimetsu.eternalnight.client.pvp.DemonBasicClient.onUse((Minecraft) (Object) this)) {
            ci.cancel();
        }
    }
}
