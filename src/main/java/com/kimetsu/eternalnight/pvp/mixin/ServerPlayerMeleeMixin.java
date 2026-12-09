package com.kimetsu.eternalnight.pvp.mixin;

import com.kimetsu.eternalnight.pvp.ActionServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Melee anti-spam, server side: a hit on a living target is dropped while the
 * player is locked (skill / stagger), too soon after the last hit, or not
 * charged. A hacked client that skips the client gate still gets nothing.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMeleeMixin {

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void kimetsu$meleeGate(Entity target, CallbackInfo ci) {
        if (target instanceof LivingEntity && !ActionServer.gateMelee((ServerPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
