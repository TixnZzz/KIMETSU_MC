package com.kimetsu.eternalnight.client.guard.mixin;

import com.kimetsu.eternalnight.client.guard.GuardClient;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No swing while the guard is up (the server also refuses the damage). */
@Mixin(Minecraft.class)
public abstract class MinecraftGuardMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kimetsu$noAttackWhileGuarding(CallbackInfoReturnable<Boolean> cir) {
        if (GuardClient.localGuarding()) {
            cir.setReturnValue(false);
        }
    }
}
