package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;
import com.kimetsu.eternalnight.combat.WaterVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Thread 4, Cutting Thread Cage (刻糸牢): a dome of threads rises around the
 * aimed spot, trembles tighter for {@code cage.warn_ticks} (walk out = safe),
 * then every thread snaps to the middle and cuts once.
 * Numbers: {@code thread/thread_cage.json}.
 */
public final class ThreadCage {

    public static final String FILE = "kimetsu-eternal-night/ability/thread/thread_cage.json";

    static final String[] REQUIRED = {
            "hand.height", "aim.range", "aim.min_distance", "aim.drop",
            "cage.radius", "cage.height", "cage.meridians", "cage.rings",
            "cage.rise_ticks", "cage.warn_ticks", "cage.cut_ticks", "cage.break_ticks",
            "coefficient", "knockback_up", "shake.intensity", "shake.ticks"
    };

    private static AbilityDefinition definition;
    private static boolean loaded;

    private ThreadCage() {
    }

    public static synchronized AbilityDefinition definition() {
        if (!loaded) {
            loaded = true;
            definition = ThreadArts.load(FILE, "Cutting Thread Cage", REQUIRED);
        }
        return definition;
    }

    // ------------------------------------------------------------------ shared geometry

    /**
     * Ground point the caster aims at: the block the eyes look at (up to
     * {@code aim.range}), else the end of the look; then dropped to the ground.
     * The client calls this too, for the warning ring while the key is held.
     */
    public static Vec3 aim(Level level, Entity caster, AbilityDefinition def) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        double range = def.num("aim.range");
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 point = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(range));

        // Never on top of the caster.
        Vec3 flat = new Vec3(point.x - caster.getX(), 0.0D, point.z - caster.getZ());
        double min = def.num("aim.min_distance");
        if (flat.length() < min) {
            Vec3 dir = Vec3.directionFromRotation(0.0F, caster.getYRot());
            point = new Vec3(caster.getX() + dir.x * min, point.y, caster.getZ() + dir.z * min);
        }

        Vec3 from = point.add(0.0D, 0.5D, 0.0D);
        BlockHitResult ground = level.clip(new ClipContext(from, from.add(0.0D, -def.num("aim.drop") - 0.5D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double y = ground.getType() == HitResult.Type.BLOCK ? ground.getLocation().y : caster.getY();
        return new Vec3(point.x, y, point.z);
    }

    /** Ticks from the cast to the cut. */
    public static int cutTick(AbilityDefinition def) {
        return def.ticks("cage.warn_ticks");
    }

    // ------------------------------------------------------------------ server

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 center = aim(level, player, def);
        ThreadArts.sendFx(level, player, def.form(), center, look);
        ThreadVfx.castSound(level, player);
        ThreadVfx.cageRise(level, center);

        int cuts = def.values().containsKey("cage.cuts") ? def.ticks("cage.cuts") : 1;
        for (int k = 0; k < cuts; k++) {
        final boolean first = k == 0;
        ThreadArts.later(level, player, cutTick(def) + k * (def.values().containsKey("cage.cut_interval_ticks") ? def.ticks("cage.cut_interval_ticks") : 3), () -> {
            double radius = def.num("cage.radius");
            double height = def.num("cage.height");
            AABB area = new AABB(center.x - radius - 1, center.y - 1.0D, center.z - radius - 1,
                    center.x + radius + 1, center.y + height, center.z + radius + 1);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (!HitShape.isValidTarget(player, target)) {
                    continue;
                }
                double dx = target.getX() - center.x;
                double dz = target.getZ() - center.z;
                if (Math.sqrt(dx * dx + dz * dz) > radius + target.getBbWidth() * 0.5D) {
                    continue;
                }
                ThreadArts.hit(level, player, target, def.num("coefficient"), new Vec3(0.0D, def.num("knockback_up"), 0.0D));
            }
            ThreadVfx.cageCut(level, center);
            if (first) {
                WaterVfx.cameraShake(level, player, (float) def.num("shake.intensity"), def.ticks("shake.ticks"));
            }
        });
        }
    }
}
