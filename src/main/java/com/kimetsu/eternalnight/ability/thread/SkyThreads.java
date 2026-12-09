package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thread 10, Falling Sky Threads (right hand up, both hands down): threads
 * strung high above the aimed spot drop like spears, one by one: the centre,
 * then a ring of {@code fall.count - 1}. Each spike hits around its landing
 * point; a target takes at most {@code hit.max_per_target}. Area denial.
 * Numbers: {@code thread/sky_threads.json}.
 */
public final class SkyThreads {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("sky_threads");

    private SkyThreads() {
    }

    /** Landing point of thread {@code i} (client and server). */
    public static Vec3 point(AbilityDefinition def, Vec3 center, Vec3 look, int i) {
        if (i == 0) {
            return center;
        }
        int ring = def.ticks("fall.count") - 1;
        double a = Math.atan2(look.z, look.x) + Math.PI * 2.0D * (i - 1) / Math.max(1, ring);
        double r = def.num("fall.radius");
        return center.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
    }

    /** Tick (after the cast) thread {@code i} lands. */
    public static int landTick(AbilityDefinition def, int i) {
        return def.ticks("fall.start_ticks") + i * def.ticks("fall.interval_ticks") + def.ticks("fall.drop_ticks");
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 center = ThreadArts.aim(level, player, def.num("aim.range"), def.num("aim.min_distance"), def.num("aim.drop"));
        ThreadArts.sendFx(level, player, def.form(), center, look);
        ThreadVfx.cageRise(level, center);
        Map<UUID, Integer> hits = new HashMap<>();
        for (int i = 0; i < def.ticks("fall.count"); i++) {
            Vec3 p = point(def, center, look, i);
            ThreadArts.later(level, player, landTick(def, i), () -> {
                boolean any = false;
                for (LivingEntity target : HitShape.sphereAt(level, player, p.add(0.0D, 0.9D, 0.0D), def.num("hit.radius"))) {
                    int n = hits.merge(target.getUUID(), 1, Integer::sum);
                    if (n <= def.ticks("hit.max_per_target")) {
                        ThreadArts.hit(level, player, target, def.num("coefficient"), new Vec3(0.0D, 0.2D, 0.0D));
                        any = true;
                    }
                }
                if (any) {
                    ThreadVfx.cutSound(level, player);
                }
            });
        }
    }
}
