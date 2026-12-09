package com.kimetsu.eternalnight.pvp.mixin;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skill lock around every breathing form, from outside so the ability code
 * stays untouched. HEAD: locked / buffered / rate-limited requests stop here
 * (before sword, faction and cooldown). Right before {@code cast}: the form
 * really starts, so the lock begins on the same tick as the move.
 */
@Mixin(AbilityHandler.class)
public abstract class AbilityHandlerActionMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$actionGate(ServerPlayer player, int formId, CallbackInfo ci) {
        if (!ActionServer.gateSkill(player, formId)) {
            ci.cancel();
        }
    }

    @Inject(method = "use", at = @At(value = "INVOKE",
            target = "Lcom/kimetsu/eternalnight/ability/BreathForm;cast(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;)V"))
    private static void kimetsu$actionLock(ServerPlayer player, int formId, CallbackInfo ci) {
        ActionServer.onSkillCast(player, formId);
    }
}
