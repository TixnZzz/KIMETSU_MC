package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Thread 5, Thread Pull (left hand): one taut thread shoots where the caster
 * looks. A living target is yanked in (stops {@code pull.stop_distance} in
 * front, light cut); a block pulls the caster to it (escape / chase). A miss
 * does nothing. fx power: 1 = target, 0.5 = block, 0 = miss.
 * Numbers: {@code thread/thread_pull.json}.
 */
public final class ThreadPull {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("thread_pull");

    private ThreadPull() {
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 eye = player.getEyePosition();
        Vec3 aim = player.getLookAngle().normalize();
        Vec3 end = eye.add(aim.scale(def.num("range")));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean hitBlock = block.getType() == HitResult.Type.BLOCK;
        if (hitBlock) {
            end = block.getLocation();
        }
        LivingEntity struck = null;
        double best = Double.MAX_VALUE;
        double r = def.num("hit_radius");
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(r + 1.0D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            var clip = target.getBoundingBox().inflate(r).clip(eye, end);
            if (clip.isPresent() && clip.get().distanceTo(eye) < best) {
                best = clip.get().distanceTo(eye);
                struck = target;
            }
        }

        ThreadVfx.castSound(level, player);
        if (struck != null) {
            Vec3 point = ThreadArts.middle(struck);
            ThreadArts.sendFx(level, player, def.form(), point, look, 1.0F);
            Vec3 toward = player.position().subtract(struck.position());
            double distance = toward.length();
            Vec3 flat = new Vec3(toward.x, 0.0D, toward.z).normalize();
            double strength = Math.min(def.num("pull.strength"),
                    Math.max(0.0D, distance - def.num("pull.stop_distance")) * 0.22D + 0.3D);
            final LivingEntity victim = struck;
            ThreadArts.later(level, player, def.ticks("line.grow_ticks"), () -> {
                if (victim.isAlive()) {
                    ThreadArts.hit(level, player, victim, def.num("coefficient"), flat.scale(strength).add(0.0D, 0.3D, 0.0D));
                    ThreadVfx.cutSound(level, player);
                }
            });
        } else if (hitBlock) {
            Vec3 point = end;
            ThreadArts.sendFx(level, player, def.form(), point, look, 0.5F);
            ThreadArts.later(level, player, def.ticks("line.grow_ticks"), () -> {
                Vec3 dir = point.subtract(player.getEyePosition()).normalize();
                player.push(dir.x * def.num("self.strength"), dir.y * def.num("self.strength") + 0.25D,
                        dir.z * def.num("self.strength"));
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
            });
        } else {
            ThreadArts.sendFx(level, player, def.form(), end, look, 0.0F);
        }
    }
}
