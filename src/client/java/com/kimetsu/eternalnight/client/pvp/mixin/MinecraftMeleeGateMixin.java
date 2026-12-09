package com.kimetsu.eternalnight.client.pvp.mixin;

import com.kimetsu.eternalnight.client.pvp.ActionClient;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client melee gate: a click the server would drop (locked, too soon, not
 * charged) does not swing; if it would count within the buffer window it is
 * kept and fired on time by {@link ActionClient}.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMeleeGateMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kimetsu$meleeGate(CallbackInfoReturnable<Boolean> cir) {
        if (ActionClient.holdAttack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
