package com.kimetsu.eternalnight.ability.water;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.combat.BreathDamage;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Water Form 11, Dead Calm, as a hold-to-charge form.
 *
 * <p>Hold the key: the player stands in the calm, a ring of still water grows
 * on the ground around them and turns projectiles aside. Release: the calm
 * breaks into a ring of water as wide as the charge, hitting everything
 * inside. Radius, damage coefficient and knockback grow linearly from
 * {@code charge.min_ticks} to {@code charge.max_ticks} and stop there (cap).
 * Numbers in {@code kimetsu-eternal-night/ability/water/dead_calm.json};
 * damage through {@link DamagePipeline}; one {@link AbilityFxPayload} per
 * release ({@code power} = charge 0..1).</p>
 */
public final class DeadCalm {

    public static final int FORM = 11;
    public static final String FILE = "kimetsu-eternal-night/ability/water/dead_calm.json";

    static final String[] REQUIRED = {
            "charge.min_ticks", "charge.max_ticks", "charge.hold_limit_ticks", "charge.move_slow",
            "charge.hit_penalty_ticks", "charge.deflect", "charge.deflect_radius_factor",
            "radius.min", "radius.max", "coefficient.min", "coefficient.max",
            "knockback.min", "knockback.max", "knockback_up",
            "release.delay_ticks", "release.shake_min", "release.shake_max", "release.slow_ticks"
    };

    private static final double FX_SEND_DISTANCE_SQR = 80.0D * 80.0D;

    private static AbilityDefinition definition;

    private DeadCalm() {
    }

    public static synchronized AbilityDefinition definition() {
        if (definition == null) {
            try {
                definition = AbilityDefinition.load(FILE, REQUIRED);
            } catch (Exception exception) {
                KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU ability data invalid, Dead Calm disabled: {}", exception.getMessage());
                return null;
            }
        }
        return definition;
    }

    /** Ring radius for a charge power 0..1 (capped). Client and server share it. */
    public static double radius(AbilityDefinition def, double power) {
        return ChargeSpec.lerp(def.num("radius.min"), def.num("radius.max"), power);
    }

    // ------------------------------------------------------------------ server

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        ChargeSpec spec = ChargeRules.spec(FORM);
        int held = ChargeServer.heldTicks(player);
        double power = spec == null ? 0.0D : spec.power(held);
        double radius = radius(def, power);
        Vec3 center = player.position();
        Vec3 look = HitShape.horizontalLook(player);

        AbilityFxPayload fx = new AbilityFxPayload(FORM, player.getId(),
                (float) center.x, (float) center.y, (float) center.z,
                (float) look.x, (float) look.z, level.getRandom().nextLong(), (float) power);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= FX_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.1F, 0.75F + 0.25F * (float) power);

        later(level, player, def.ticks("release.delay_ticks"), () -> {
            float shake = (float) ChargeSpec.lerp(def.num("release.shake_min"), def.num("release.shake_max"), power);
            WaterVfx.cameraShake(level, player, shake, 8 + (int) Math.round(4 * power));
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.2F + 0.4F * (float) power, 0.7F - 0.15F * (float) power);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.0F, 0.8F);
            if (power >= 1.0D) {
                KimetsuSounds.play(level, player, KimetsuSounds.WATER_IMPACT, 0.5F, 1.5F);
            }

            double coefficient = ChargeSpec.lerp(def.num("coefficient.min"), def.num("coefficient.max"), power);
            double knockback = ChargeSpec.lerp(def.num("knockback.min"), def.num("knockback.max"), power);
            for (LivingEntity target : HitShape.sphereAt(level, player, center, radius)) {
                float damage = DamagePipeline.breathing(player, target, coefficient);
                BreathDamage.apply(level, player, target, damage,
                        away(center, target, look).scale(knockback).add(0.0D, def.num("knockback_up"), 0.0D));
                if (def.ticks("release.slow_ticks") > 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, def.ticks("release.slow_ticks"), 1));
                }
            }
        });
    }

    /** Every server tick while the key is held. */
    public static void chargeTick(ServerLevel level, ServerPlayer player, ChargeSpec spec, int held) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        if (held % 10 == 5) {
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_RIPPLE, 0.4F, 1.4F);
        }
        if (def.num("charge.deflect") != 0.0D && held % 2 == 0) {
            double radius = radius(def, spec.power(held)) * def.num("charge.deflect_radius_factor");
            deflectProjectiles(level, player, radius);
        }
    }

    private static void deflectProjectiles(ServerLevel level, ServerPlayer player, double radius) {
        List<Projectile> projectiles = level.getEntitiesOfClass(
                Projectile.class,
                player.getBoundingBox().inflate(radius),
                projectile -> projectile.getOwner() != player
        );
        for (Projectile projectile : projectiles) {
            Vec3 velocity = projectile.getDeltaMovement();
            projectile.setDeltaMovement(velocity.scale(-0.6D));
            projectile.setOwner(player);
            projectile.hurtMarked = true;
            WaterVfx.ripple(level, projectile.position(), 0.6D);
        }
        if (!projectiles.isEmpty()) {
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 0.6F, 1.6F);
        }
    }

    // ------------------------------------------------------------------ client drawing

    /**
     * The release, drawn by every client from the one fx event. The ring is
     * as wide as the hit (same {@link #radius}).
     */
    public static void drawRelease(AbilityDefinition def, VfxSink sink, Vec3 position, double power,
                                   SurfaceSlash.Scheduler schedule) {
        double radius = radius(def, power);
        WaterVfx.ripple(sink, position, radius * 0.4D);
        schedule.later(def.ticks("release.delay_ticks"), () -> WaterVfx.deadCalmShatter(sink, position, radius));
    }

    // ------------------------------------------------------------------ helpers

    private static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        Runnable guarded = ActionServer.guardStep(player, step);
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                guarded.run();
            }
        });
    }

    private static Vec3 away(Vec3 center, LivingEntity target, Vec3 fallback) {
        Vec3 away = target.position().subtract(center);
        away = new Vec3(away.x, 0.0D, away.z);
        if (away.lengthSqr() < 1.0E-4D) {
            return fallback;
        }
        return away.normalize();
    }
}
