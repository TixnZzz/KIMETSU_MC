package com.kimetsu.eternalnight.dash.mixin;

import com.kimetsu.eternalnight.dash.DashServer;
import com.kimetsu.eternalnight.guard.GuardServer;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No guard during the dash lock (a guard held through the dash comes up after it). */
@Mixin(value = GuardServer.class, remap = false)
public abstract class DashGuardMixin {

    @Inject(method = "canGuard", at = @At("RETURN"), cancellable = true)
    private static void kimetsu$noGuardWhileDashing(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && DashServer.isDashing(player)) {
            cir.setReturnValue(false);
        }
    }
}
