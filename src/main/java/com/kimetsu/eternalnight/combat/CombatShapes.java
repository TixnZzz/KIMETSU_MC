package com.kimetsu.eternalnight.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Backward-compatible bridge to {@link HitShape} and {@link BreathDamage}.
 */
public final class CombatShapes {

    private CombatShapes() {
    }

    public static boolean isValidTarget(Player player, LivingEntity target) {
        return HitShape.isValidTarget(player, target);
    }

    public static List<LivingEntity> cone(
            ServerLevel level,
            Player player,
            double range,
            double halfAngleDegrees,
            double verticalRange
    ) {
        return HitShape.sector(level, player, range, halfAngleDegrees, verticalRange);
    }

    public static List<LivingEntity> sphere(ServerLevel level, Player player, double radius) {
        return HitShape.sphere(level, player, radius);
    }

    public static List<LivingEntity> sphereAt(
            ServerLevel level,
            Player player,
            Vec3 center,
            double radius
    ) {
        return HitShape.sphereAt(level, player, center, radius);
    }

    public static List<LivingEntity> line(
            ServerLevel level,
            Player player,
            double range,
            double radius
    ) {
        return HitShape.ray(level, player, range, radius);
    }

    public static void hit(
            ServerLevel level,
            Player player,
            LivingEntity target,
            float damage,
            Vec3 knockback
    ) {
        BreathDamage.apply(level, player, target, damage, knockback);
    }

    public static Vec3 horizontalLook(Player player) {
        return HitShape.horizontalLook(player);
    }
}
