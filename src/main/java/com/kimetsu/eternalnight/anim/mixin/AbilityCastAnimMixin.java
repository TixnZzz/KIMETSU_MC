package com.kimetsu.eternalnight.anim.mixin;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.anim.PlayerAnimSync;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Plays the form's animation the moment a breathing form really casts (after
 * the sword, faction and cooldown checks), so the body moves on the same tick
 * as the water and the damage. Hooked from outside so the ability code stays
 * untouched; when forms carry their own animation id this can go.
 */
@Mixin(AbilityHandler.class)
public abstract class AbilityCastAnimMixin {

    @Inject(method = "use", at = @At(value = "INVOKE",
            target = "Lcom/kimetsu/eternalnight/ability/BreathForm;cast(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;)V"))
    private static void kimetsu$playFormAnimation(ServerPlayer player, int formId, CallbackInfo ci) {
        PlayerAnimSync.playOnce(player, com.kimetsu.eternalnight.ability.SkillIds.clip(formId));
    }
}
