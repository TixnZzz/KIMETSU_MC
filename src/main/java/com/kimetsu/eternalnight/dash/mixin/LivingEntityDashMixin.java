package com.kimetsu.eternalnight.dash.mixin;

import com.kimetsu.eternalnight.dash.DashServer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage pipeline step 0 (dash i-frames): a hit from an entity during the
 * dodge window is ignored before anything else (no guard, no knockback,
 * no hurt flash).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDashMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void kimetsu$dashIframes(ServerLevel level, DamageSource source, float amount,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (DashServer.dodges(level, (LivingEntity) (Object) this, source)) {
            cir.setReturnValue(false);
        }
    }
}
