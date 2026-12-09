package com.kimetsu.eternalnight.pvp.mixin;

import com.kimetsu.eternalnight.ability.water.SurfaceSlash;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.pvp.ActionServer;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Interrupt rule: every later step of a form goes through the form's private
 * {@code later(level, player, delay, step)}. The step is wrapped so it does
 * not run if the caster's skill was cut (stagger) after it was queued.
 */
@Mixin({WaterForms.class, SurfaceSlash.class, com.kimetsu.eternalnight.ability.thread.ThreadArts.class,
        com.kimetsu.eternalnight.ability.flame.FlameForms.class})
public abstract class FormStepCutMixin {

    @ModifyVariable(method = "later", at = @At("HEAD"), argsOnly = true)
    private static Runnable kimetsu$cutOnInterrupt(Runnable step, @Local(argsOnly = true) ServerPlayer player) {
        return ActionServer.guardStep(player, step);
    }
}
