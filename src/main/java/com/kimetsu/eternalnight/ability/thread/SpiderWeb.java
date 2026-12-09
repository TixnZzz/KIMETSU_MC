package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Thread 2, Spider Web (two hands): a spinning ball of thread is pushed out
 * from between both palms; what it hits takes a light cut and is slowed, and
 * where it lands a flat web spreads on the ground that slows anyone on it.
 * Control skill, little damage. Numbers: {@code thread/spider_web.json}.
 */
public final class SpiderWeb {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("spider_web");

    private SpiderWeb() {
    }

    /** Ticks the ball flies from {@code start} to {@code impact} (client and server). */
    public static int flightTicks(AbilityDefinition def, Vec3 start, Vec3 impact) {
        return Math.max(1, (int) Math.ceil(start.distanceTo(impact) / def.num("ball.speed")));
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 start = ThreadArts.hand(player.position(), look, def.num("hand.height"), 0);
        Vec3 aim = player.getLookAngle().normalize();
        Vec3 end = start.add(aim.scale(def.num("ball.range")));
        BlockHitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() == HitResult.Type.BLOCK) {
            end = block.getLocation();
        }
        LivingEntity struck = null;
        double best = Double.MAX_VALUE;
        double r = def.num("ball.hit_radius");
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(r + 1.0D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            var clip = target.getBoundingBox().inflate(r).clip(start, end);
            if (clip.isPresent() && clip.get().distanceTo(start) < best) {
                best = clip.get().distanceTo(start);
                struck = target;
            }
        }
        Vec3 impact = struck != null ? start.add(aim.scale(best)) : end;
        ThreadArts.sendFx(level, player, def.form(), impact, look);
        ThreadVfx.castSound(level, player);

        final LivingEntity victim = struck;
        int flight = flightTicks(def, start, impact);
        ThreadArts.later(level, player, flight, () -> {
            if (victim != null && victim.isAlive()) {
                ThreadArts.hit(level, player, victim, def.num("coefficient"), null);
                slow(victim, def);
            }
            Vec3 web = ThreadArts.ground(level, impact, def.num("web.drop"), player);
            ThreadVfx.cageRise(level, web);
            int life = def.ticks("web.life_ticks");
            int every = Math.max(1, def.ticks("web.tick_interval"));
            for (int t = 0; t <= life; t += every) {
                ThreadArts.zone(level, player, t, () -> {
                    double radius = def.num("web.radius");
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(web, web).inflate(radius + 0.5D, 1.5D, radius + 0.5D))) {
                        if (!HitShape.isValidTarget(player, target)) {
                            continue;
                        }
                        double dx = target.getX() - web.x;
                        double dz = target.getZ() - web.z;
                        if (Math.sqrt(dx * dx + dz * dz) <= radius && Math.abs(target.getY() - web.y) < 1.5D) {
                            slow(target, def);
                        }
                    }
                });
            }
        });
    }

    private static void slow(LivingEntity target, AbilityDefinition def) {
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, def.ticks("slow.ticks"),
                def.ticks("slow.amplifier"), false, true, true));
    }
}
