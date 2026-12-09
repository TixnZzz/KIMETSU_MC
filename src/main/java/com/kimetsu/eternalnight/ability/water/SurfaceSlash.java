package com.kimetsu.eternalnight.ability.water;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.BreathDamage;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Water Form 1, Water Surface Slash: the VS-1 vertical slice.
 *
 * <p>Numbers come from {@code kimetsu-eternal-night/ability/water/surface_slash.json}.
 * Damage goes through {@link DamagePipeline}. The server sends one
 * {@link AbilityFxPayload}; clients draw the strokes with {@link #drawCast}
 * and {@link #drawLater} (same shape code as before, so the look is the same).</p>
 */
public final class SurfaceSlash {

    public static final String FILE = "kimetsu-eternal-night/ability/water/surface_slash.json";

    static final String[] REQUIRED = {
            "size", "lunge.forward", "lunge.up",
            "slash.vfx_radius", "slash.hit_radius", "slash.hit_angle", "slash.coefficient",
            "slash.knockback", "slash.knockback_up",
            "afterimage.delay_ticks", "afterimage.vfx_radius",
            "wave.delay_ticks", "wave.steps", "wave.interval_ticks", "wave.start_distance", "wave.range",
            "wave.radius", "wave.width", "wave.hit_radius_factor", "wave.coefficient",
            "wave.knockback", "wave.knockback_up"
    };

    /** Players further than this get no fx event (same as the old ribbon range). */
    private static final double FX_SEND_DISTANCE_SQR = 80.0D * 80.0D;

    private static AbilityDefinition definition;

    private SurfaceSlash() {
    }

    /** Loaded once; null (and logged) when the file is broken, then form 1 is not registered. */
    public static synchronized AbilityDefinition definition() {
        if (definition == null) {
            try {
                definition = AbilityDefinition.load(FILE, REQUIRED);
            } catch (Exception exception) {
                KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU ability data invalid, Water Form 1 disabled: {}", exception.getMessage());
                return null;
            }
        }
        return definition;
    }

    // ------------------------------------------------------------------ server

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        double size = def.num("size");
        Vec3 look = HitShape.horizontalLook(player);

        player.push(look.x * def.num("lunge.forward"), def.num("lunge.up"), look.z * def.num("lunge.forward"));
        player.hurtMarked = true;

        AbilityFxPayload fx = new AbilityFxPayload(def.form(), player.getId(),
                (float) player.getX(), (float) player.getY(), (float) player.getZ(),
                (float) look.x, (float) look.z, level.getRandom().nextLong());
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= FX_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.2F, 1.0F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 0.8F, 1.2F);

        for (LivingEntity target : HitShape.arc(level, player, def.num("slash.hit_radius") * size, def.num("slash.hit_angle"))) {
            float damage = DamagePipeline.breathing(player, target, def.num("slash.coefficient"));
            BreathDamage.apply(level, player, target, damage,
                    away(player, target).scale(def.num("slash.knockback")).add(0.0D, def.num("slash.knockback_up"), 0.0D));
        }

        Vec3 origin = player.position().add(0.0D, 1.1D, 0.0D);
        Set<UUID> struck = new HashSet<>();
        int steps = def.ticks("wave.steps");

        for (int i = 0; i < steps; i++) {
            final Vec3 center = waveCenter(def, origin, look, i);
            later(level, player, def.ticks("wave.delay_ticks") + i * def.ticks("wave.interval_ticks"), () -> {
                double hitRadius = def.num("wave.radius") * size * def.num("wave.hit_radius_factor");
                for (LivingEntity target : HitShape.sphereAt(level, player, center, hitRadius)) {
                    if (struck.add(target.getUUID())) {
                        float damage = DamagePipeline.breathing(player, target, def.num("wave.coefficient"));
                        BreathDamage.apply(level, player, target, damage,
                                look.scale(def.num("wave.knockback")).add(0.0D, def.num("wave.knockback_up"), 0.0D));
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------ shared drawing (client calls these)

    /** Tick 0 stroke. */
    public static void drawCast(AbilityDefinition def, VfxSink sink, Vec3 position, Vec3 look) {
        WaterVfx.surfaceSlash(sink, position, look, def.num("slash.vfx_radius") * def.num("size"), 1, false);
    }

    /**
     * Later strokes. {@code schedule(delay, step)} runs a step later on the
     * client; {@code caster} gives the caster's current position and facing
     * (the afterimage follows the player, like the old server code).
     */
    public static void drawLater(AbilityDefinition def, VfxSink sink, Vec3 position, Vec3 look,
                                 Supplier<Vec3[]> caster, Scheduler schedule) {
        double size = def.num("size");

        schedule.later(def.ticks("afterimage.delay_ticks"), () -> {
            Vec3[] now = caster.get();
            WaterVfx.surfaceSlash(sink, now[0], now[1], def.num("afterimage.vfx_radius") * size, 1, true);
        });

        Vec3 origin = position.add(0.0D, 1.1D, 0.0D);
        int steps = def.ticks("wave.steps");
        for (int i = 0; i < steps; i++) {
            final int index = i;
            schedule.later(def.ticks("wave.delay_ticks") + i * def.ticks("wave.interval_ticks"), () ->
                    WaterVfx.flyingCrescent(sink, waveCenter(def, origin, look, index), look,
                            def.num("wave.radius") * size, def.num("wave.width") * size, index % 2 == 1));
        }
    }

    @FunctionalInterface
    public interface Scheduler {
        void later(int delayTicks, Runnable step);
    }

    private static Vec3 waveCenter(AbilityDefinition def, Vec3 origin, Vec3 look, int index) {
        double size = def.num("size");
        double start = def.num("wave.start_distance") * size;
        double range = def.num("wave.range") * size;
        int steps = def.ticks("wave.steps");
        double distance = start + (range - start) * index / Math.max(1.0D, steps - 1.0D);
        return origin.add(look.scale(distance));
    }

    private static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                step.run();
            }
        });
    }

    private static Vec3 away(ServerPlayer player, LivingEntity target) {
        Vec3 away = target.position().subtract(player.position());
        away = new Vec3(away.x, 0.0D, away.z);
        if (away.lengthSqr() < 1.0E-4D) {
            away = HitShape.horizontalLook(player);
        }
        return away.normalize();
    }
}
