package com.kimetsu.eternalnight.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometric hit shapes for breathing forms:
 * arc, sector, ray, and sphere.
 */
public final class HitShape {

    private HitShape() {
    }

    public static boolean isValidTarget(Player player, LivingEntity target) {
        if (target == player || !target.isAlive() || target.isSpectator()) {
            return false;
        }

        if (target instanceof Player other && other.isCreative()) {
            return false;
        }

        return true;
    }

    public static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);

        if (flat.lengthSqr() < 1.0E-6D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }

        return flat.normalize();
    }

    /**
     * Arc / sweep in front of the player.
     *
     * @param radius radius of the arc
     * @param angleDegrees total arc span in degrees
     */
    public static List<LivingEntity> arc(
            ServerLevel level,
            Player player,
            double radius,
            double angleDegrees
    ) {
        return sector(level, player, radius, angleDegrees / 2.0D, 2.0D);
    }

    /**
     * Horizontal sector / cone in front of the player.
     */
    public static List<LivingEntity> sector(
            ServerLevel level,
            Player player,
            double radius,
            double halfAngleDegrees,
            double verticalRange
    ) {
        Vec3 look = horizontalLook(player);
        double cosLimit = Math.cos(Math.toRadians(halfAngleDegrees));
        AABB box = player.getBoundingBox().inflate(radius, verticalRange, radius);

        List<LivingEntity> result = new ArrayList<>();

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!isValidTarget(player, target)) {
                continue;
            }

            Vec3 offset = target.position().subtract(player.position());

            if (Math.abs(offset.y) > verticalRange) {
                continue;
            }

            Vec3 flat = new Vec3(offset.x, 0.0D, offset.z);
            double distance = flat.length();

            if (distance > radius) {
                continue;
            }

            if (distance < 0.4D) {
                result.add(target);
                continue;
            }

            if (flat.normalize().dot(look) >= cosLimit) {
                result.add(target);
            }
        }

        return result;
    }

    /**
     * Ray / linear thrust along player's look direction.
     */
    public static List<LivingEntity> ray(
            ServerLevel level,
            Player player,
            double range,
            double radius
    ) {
        Vec3 origin = player.getEyePosition();
        Vec3 direction = player.getLookAngle().normalize();

        AABB box = player.getBoundingBox()
                .expandTowards(direction.scale(range))
                .inflate(radius + 1.0D);

        List<LivingEntity> result = new ArrayList<>();

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!isValidTarget(player, target)) {
                continue;
            }

            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            Vec3 offset = center.subtract(origin);

            double along = offset.dot(direction);

            if (along < -0.5D || along > range) {
                continue;
            }

            double perpendicular = offset.subtract(direction.scale(along)).length();

            if (perpendicular <= radius + target.getBbWidth() * 0.5D) {
                result.add(target);
            }
        }

        return result;
    }

    /**
     * Spherical area centered on the player.
     */
    public static List<LivingEntity> sphere(ServerLevel level, Player player, double radius) {
        return sphereAt(level, player, player.position(), radius);
    }

    /**
     * Spherical area centered at a given world position.
     */
    public static List<LivingEntity> sphereAt(
            ServerLevel level,
            Player player,
            Vec3 center,
            double radius
    ) {
        AABB box = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );

        List<LivingEntity> result = new ArrayList<>();

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!isValidTarget(player, target)) {
                continue;
            }

            if (target.position().distanceTo(center) <= radius + 0.5D) {
                result.add(target);
            }
        }

        return result;
    }
}
