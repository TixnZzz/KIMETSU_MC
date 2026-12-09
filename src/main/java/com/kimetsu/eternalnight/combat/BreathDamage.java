package com.kimetsu.eternalnight.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Handles breathing combat damage calculations and hit feedback.
 */
public final class BreathDamage {

    private BreathDamage() {
    }

    public static void apply(
            ServerLevel level,
            Player player,
            LivingEntity target,
            float damage,
            Vec3 knockback
    ) {
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);

        if (knockback != null) {
            target.push(knockback.x, knockback.y, knockback.z);
            target.hurtMarked = true;
        }

        spawnHitBurst(level, target);
    }

    /**
     * Hit burst: foam, curl, spray and CRIT (see WaterVfx#impact).
     */
    public static void spawnHitBurst(ServerLevel level, LivingEntity target) {
        WaterVfx.impact(level, target);
    }
}
