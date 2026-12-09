package com.kimetsu.eternalnight.dash.mixin;

import com.kimetsu.eternalnight.dash.DashServer;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dash and the action lock together, without editing the PvP code: while
 * the dash body lock runs no skill starts, no hold begins and no swing lands.
 * (The other way round, DashServer refuses a dash while a skill is locked.)
 */
@Mixin(value = ActionServer.class, remap = false)
public abstract class DashActionMixin {

    @Inject(method = "gateSkill", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$noSkillWhileDashing(ServerPlayer player, int formId, CallbackInfoReturnable<Boolean> cir) {
        if (DashServer.isDashing(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "beginCharge", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$noHoldWhileDashing(ServerPlayer player, int formId, int holdLimitTicks,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (DashServer.isDashing(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "gateMelee", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$noSwingWhileDashing(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (!player.isSpectator() && DashServer.isDashing(player)) {
            cir.setReturnValue(false);
        }
    }
}
