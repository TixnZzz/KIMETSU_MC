package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thread 3, Cutting Thread Wheel (刻糸輪転): a spinning wheel of threads forms
 * in front of the caster, facing the target, then flies forward. It cuts every {@code hit.interval_ticks},
 * at most {@code hit.max_per_target} times per target, and stops at a wall.
 * Numbers: {@code thread/cutting_wheel.json}.
 */
public final class CuttingWheel {

    public static final String FILE = "kimetsu-eternal-night/ability/thread/cutting_wheel.json";

    static final String[] REQUIRED = {
            "hand.height", "wheel.radius_start", "wheel.radius", "wheel.form_ticks", "wheel.start_distance",
            "wheel.speed", "wheel.range", "wheel.spokes", "wheel.rim_segments", "wheel.spin_per_second",
            "wheel.thickness", "wheel.unravel_ticks", "hit.interval_ticks", "hit.max_per_target",
            "coefficient", "knockback"
    };

    private static AbilityDefinition definition;
    private static boolean loaded;

    private CuttingWheel() {
    }

    public static synchronized AbilityDefinition definition() {
        if (!loaded) {
            loaded = true;
            definition = ThreadArts.load(FILE, "Cutting Thread Wheel", REQUIRED);
        }
        return definition;
    }

    // ------------------------------------------------------------------ shared geometry

    /** Ticks the wheel flies before it reaches its range. */
    public static int flightTicks(AbilityDefinition def) {
        double travel = def.num("wheel.range") - def.num("wheel.start_distance");
        return (int) Math.ceil(travel / def.num("wheel.speed"));
    }

    /** Wheel centre at tick {@code t} after the cast (fractional ok). */
    public static Vec3 center(AbilityDefinition def, Vec3 feet, Vec3 look, double t) {
        double flown = Math.max(0.0D, t - def.num("wheel.form_ticks")) * def.num("wheel.speed");
        double distance = Math.min(def.num("wheel.start_distance") + flown, def.num("wheel.range"));
        return feet.add(0.0D, def.num("hand.height"), 0.0D).add(look.scale(distance));
    }

    public static double radius(AbilityDefinition def, double t) {
        double grow = Math.min(1.0D, Math.max(0.0D, t / def.num("wheel.form_ticks")));
        double eased = 1.0D - Math.pow(1.0D - grow, 3.0D);
        return def.num("wheel.radius_start") + (def.num("wheel.radius") - def.num("wheel.radius_start")) * eased;
    }

    /** True when the wheel centre is inside a block (client and server use the same rule). */
    public static boolean blocked(BlockGetter level, Vec3 center) {
        BlockPos pos = BlockPos.containing(center);
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    // ------------------------------------------------------------------ server

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 feet = player.position();
        ThreadArts.sendFx(level, player, def.form(), feet, look);
        ThreadVfx.castSound(level, player);

        Map<UUID, int[]> hits = new HashMap<>(); // uuid -> {count, last tick}
        boolean[] stopped = {false};
        int last = def.ticks("wheel.form_ticks") + flightTicks(def);
        for (int t = 1; t <= last; t++) {
            final int tick = t;
            ThreadArts.later(level, player, t, () -> {
                if (stopped[0]) {
                    return;
                }
                Vec3 center = center(def, feet, look, tick);
                if (tick > def.ticks("wheel.form_ticks") && blocked(level, center)) {
                    stopped[0] = true;
                    return;
                }
                cutAt(level, player, def, center, look, radius(def, tick), tick, hits);
            });
        }
    }

    private static void cutAt(ServerLevel level, ServerPlayer player, AbilityDefinition def, Vec3 center, Vec3 look,
                              double radius, int tick, Map<UUID, int[]> hits) {
        // The wheel faces its flight: thin along the look, a disc across it.
        double half = def.num("wheel.thickness") * 0.5D;
        boolean any = false;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 1.5D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            Vec3 offset = ThreadArts.middle(target).subtract(center);
            double side = Math.abs(offset.dot(look));
            double inPlane = offset.subtract(look.scale(offset.dot(look))).length();
            double grow = target.getBbWidth() * 0.5D;
            if (side > half + grow || inPlane > radius + grow + target.getBbHeight() * 0.25D) {
                continue;
            }
            int[] state = hits.computeIfAbsent(target.getUUID(), k -> new int[]{0, -1000});
            if (state[0] >= def.ticks("hit.max_per_target") || tick - state[1] < def.ticks("hit.interval_ticks")) {
                continue;
            }
            state[0]++;
            state[1] = tick;
            ThreadArts.hit(level, player, target, def.num("coefficient"),
                    look.scale(def.num("knockback")).add(0.0D, 0.05D, 0.0D));
            any = true;
        }
        if (any) {
            ThreadVfx.cutSound(level, player);
        }
    }
}
