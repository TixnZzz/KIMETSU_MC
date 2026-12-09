package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.breath.BreathData.Step;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hit extras of the Blood Demon Arts on the breath step engine (all optional
 * JSON keys, written by {@code tools/bda/gen_bda_data.py}):
 * <ul>
 * <li>{@code vp, vy, vup}: vector arrow, the target is thrown {@code vp} blocks/tick toward
 * the caster's facing turned {@code vy} degrees, {@code vup} up (negative slams down).</li>
 * <li>{@code tpup}: spatial door, the target drops out of a door {@code tpup} blocks above.</li>
 * <li>{@code swap}: spatial, caster and target trade places.</li>
 * </ul>
 * Movement only: damage stays in the pipeline. No fall damage from these throws.
 */
public final class BloodArtHits {

    private BloodArtHits() {
    }

    static void apply(ServerLevel level, ServerPlayer player, Vec3 aim, Step step, LivingEntity target) {
        if (!target.isAlive() || target.getBbHeight() > 3.6F) {
            return;
        }
        double vp = step.d("vp");
        if (vp > 0.0D || step.d("vup") != 0.0D) {
            Vec3 dir = BreathGeometry.yaw(aim == null ? player.getLookAngle() : aim, step.d("vy"));
            Vec3 flat = new Vec3(dir.x, 0.0D, dir.z);
            flat = flat.lengthSqr() < 1.0E-4D ? flat : flat.normalize().scale(vp);
            target.setDeltaMovement(flat.x, step.d("vup"), flat.z);
            target.hurtMarked = true;
            noFall(level, target, 50);
        }
        double up = step.d("tpup");
        if (up > 0.0D) {
            Vec3 at = target.position();
            for (double h = up; h >= 2.0D; h -= 1.0D) {
                Vec3 to = at.add(0.0D, h, 0.0D);
                if (free(level, target, to)) {
                    target.teleportTo(to.x, to.y, to.z);
                    target.setDeltaMovement(0.0D, -0.4D, 0.0D);
                    target.hurtMarked = true;
                    noFall(level, target, 60);
                    KimetsuSounds.at(level, to, KimetsuSounds.SCROLL_OPEN, 0.8F, 1.5F);
                    break;
                }
            }
        }
        if (step.i("swap") == 1 && target != player) {
            Vec3 mine = player.position();
            Vec3 theirs = target.position();
            if (free(level, player, theirs) && free(level, target, mine)) {
                player.teleportTo(theirs.x, theirs.y, theirs.z);
                target.teleportTo(mine.x, mine.y, mine.z);
                target.hurtMarked = true;
            }
        }
    }

    /** Spatial door step: the caster is at {@code to} at once (or as close as fits). */
    static void warp(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to, int iframe) {
        Vec3 spot = null;
        for (int k = 0; k <= 8 && spot == null; k++) {
            Vec3 tryAt = from.add(to.subtract(from).scale(1.0D - k / 8.0D));
            for (double h = 0.0D; h <= 2.0D; h += 1.0D) {
                Vec3 p = tryAt.add(0.0D, h, 0.0D);
                if (free(level, player, p)) {
                    spot = p;
                    break;
                }
            }
        }
        if (spot == null) {
            return;
        }
        KimetsuSounds.at(level, from, KimetsuSounds.SCROLL_OPEN, 0.9F, 1.3F);
        player.teleportTo(spot.x, spot.y, spot.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        noFall(level, player, 20);
        if (iframe > 0) {
            BreathGuard.evade(player, level.getGameTime() + iframe);
        }
        KimetsuSounds.at(level, spot, KimetsuSounds.GUARD_BLOCK, 0.8F, 1.4F);
    }

    private static boolean free(ServerLevel level, LivingEntity entity, Vec3 feet) {
        AABB box = entity.getBoundingBox().move(feet.subtract(entity.position()));
        return level.noCollision(entity, box);
    }

    private static void noFall(ServerLevel level, LivingEntity entity, int ticks) {
        entity.fallDistance = 0.0D;
        for (int t = 1; t <= ticks; t++) {
            AbilityScheduler.schedule(level.getServer(), t, () -> entity.fallDistance = 0.0D);
        }
    }
}
