package com.kimetsu.eternalnight.guard.mixin;

import com.kimetsu.eternalnight.guard.GuardServer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage pipeline step 7b (guard). Runs inside {@code hurtServer} right where
 * vanilla asks the shield ({@code applyItemBlocking}), so the invulnerable,
 * dead and fire checks already passed and armor/i-frames still run after.
 *
 * <ul>
 *   <li>A guarding player cannot deal damage.</li>
 *   <li>Perfect block: the whole hit is cancelled (no flash, no knockback, no i-frames).</li>
 *   <li>Block: the guarded part is handed to vanilla as "blocked by item".</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityGuardMixin {

    @Shadow
    protected float lastHurt;

    @Unique
    private float kimetsu$guardAbsorbed;

    @Inject(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;applyItemBlocking(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)F"),
            cancellable = true)
    private void kimetsu$guard(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        kimetsu$guardAbsorbed = 0.0F;
        if (GuardServer.attackerIsGuarding(source)) {
            cir.setReturnValue(false);
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        // A hit vanilla is about to ignore (i-frames) must not trigger a block.
        if (self.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN) && amount <= lastHurt) {
            return;
        }
        // Flame 4 / 11 defensive window: an eligible hit from the front is stopped (and countered once).
        if (com.kimetsu.eternalnight.ability.flame.FlameCounter.onIncomingHit(level, self, source, amount)) {
            cir.setReturnValue(false);
            return;
        }
        // Breath evade / guard / counter windows (data-driven breathings).
        float breath = com.kimetsu.eternalnight.ability.breath.BreathGuard.onIncomingHit(level, self, source, Math.max(0.0F, amount));
        if (breath >= amount && amount > 0.0F) {
            cir.setReturnValue(false);
            return;
        }
        float absorbed = Math.max(breath, GuardServer.onIncomingHit(level, self, source, Math.max(0.0F, amount)));
        if (absorbed <= 0.0F) {
            return;
        }
        if (absorbed >= amount) {
            cir.setReturnValue(false);
            return;
        }
        kimetsu$guardAbsorbed = absorbed;
    }

    @Inject(method = "applyItemBlocking", at = @At("HEAD"), cancellable = true)
    private void kimetsu$guardBlocked(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (kimetsu$guardAbsorbed > 0.0F) {
            float absorbed = Math.min(amount, kimetsu$guardAbsorbed);
            kimetsu$guardAbsorbed = 0.0F;
            cir.setReturnValue(absorbed);
        }
    }
}
