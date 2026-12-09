package com.kimetsu.eternalnight.pvp.mixin;

import com.kimetsu.eternalnight.guard.GuardConfig;
import com.kimetsu.eternalnight.guard.GuardServer;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guard and action lock together, without editing the guard code:
 * no guard while locked in a skill or a stagger, and a perfect-block stagger
 * on a player cuts their running skill.
 */
@Mixin(GuardServer.class)
public abstract class GuardServerActionMixin {

    @Inject(method = "canGuard", at = @At("RETURN"), cancellable = true)
    private static void kimetsu$noGuardWhileLocked(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && ActionServer.isLocked(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "stagger", at = @At(value = "INVOKE",
            target = "Lcom/kimetsu/eternalnight/anim/PlayerAnimSync;playOnce(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)V"))
    private static void kimetsu$staggerCuts(ServerLevel level, ServerPlayer defender, DamageSource source,
                                            GuardConfig cfg, CallbackInfo ci) {
        if (source.getEntity() instanceof ServerPlayer attacker) {
            ActionServer.onStaggered(attacker);
        }
    }
}
