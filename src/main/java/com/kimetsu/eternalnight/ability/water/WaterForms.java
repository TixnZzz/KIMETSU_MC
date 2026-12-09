package com.kimetsu.eternalnight.ability.water;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.AbilityRegistry;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.BreathStyle;
import com.kimetsu.eternalnight.combat.BreathDamage;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.progression.StatBalance;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Water Breathing, eleven forms.
 *
 * <p>Every form is a short choreography: movement first, then the stroke, then
 * the hit, so the water and the damage land together. Multi-step forms read
 * the player's facing again on every step, so turning mid-form steers it.</p>
 */
public final class WaterForms {

    private static final Map<Integer, BreathForm> FORMS = new LinkedHashMap<>();

    /*
     * Size of each form relative to its first design. Visuals and hitboxes are
     * multiplied by the same factor so what you see is what you hit. Damage,
     * cooldowns and timing do not change with size. (2026-12-01: forms filled
     * the screen, so everything was scaled down by roughly 30 to 35 percent.)
     */
    private static final double SIZE_SLASH = 0.67;      // form 1
    private static final double SIZE_WHEEL = 0.69;      // form 2
    public static final double SIZE_DANCE = 0.70;      // form 3
    private static final double SIZE_TIDE = 0.68;       // form 4
    private static final double SIZE_RAIN = 0.72;       // form 5 (target search range)
    public static final double SIZE_WHIRLPOOL = 0.65;  // form 6
    private static final double SIZE_THRUST = 0.67;     // form 7
    private static final double SIZE_WATERFALL = 0.70;  // form 8
    private static final double SIZE_FLOW = 0.72;       // form 9
    public static final double SIZE_FLUX = 0.68;       // form 10

    public static final BreathStyle STYLE = new BreathStyle() {
        @Override
        public String id() {
            return "water";
        }

        @Override
        public String nameKey() {
            return "kimetsu.style.water";
        }

        @Override
        public int formCount() {
            return FORMS.size();
        }

        @Override
        public List<BreathForm> forms() {
            return all();
        }

        @Override
        public BreathForm getForm(int formId) {
            return get(formId);
        }
    };

    static {
        // Form 1 is data-driven (VS-1): numbers in kimetsu-eternal-night/ability/water/surface_slash.json.
        if (SurfaceSlash.definition() != null) {
            register(1, "kimetsu.form.water.1", SurfaceSlash.definition().cooldownTicks(), SurfaceSlash::cast);
        }
        register(2, "kimetsu.form.water.2", 45, WaterForms::waterWheel);
        register(3, "kimetsu.form.water.3", 60, WaterForms::flowingDance);
        register(4, "kimetsu.form.water.4", 50, WaterForms::strikingTide);
        register(5, "kimetsu.form.water.5", 80, WaterForms::blessedRain);
        register(6, "kimetsu.form.water.6", 100, WaterForms::whirlpool);
        register(7, "kimetsu.form.water.7", 55, WaterForms::dropRippleThrust);
        register(8, "kimetsu.form.water.8", 90, WaterForms::waterfallBasin);
        register(9, "kimetsu.form.water.9", 70, WaterForms::splashingWaterFlow);
        register(10, "kimetsu.form.water.10", 120, WaterForms::constantFlux);
        // Form 11 is hold-to-charge and data-driven: dead_calm.json (DeadCalm + charge/ChargeServer).
        if (DeadCalm.definition() != null) {
            register(11, "kimetsu.form.water.11", DeadCalm.definition().cooldownTicks(), DeadCalm::cast);
        }
        AbilityRegistry.register(STYLE);
    }

    private WaterForms() {
    }

    public static BreathForm get(int formId) {
        return FORMS.get(formId);
    }

    public static List<BreathForm> all() {
        return Collections.unmodifiableList(new ArrayList<>(FORMS.values()));
    }

    private static void register(int id, String nameKey, int cooldownTicks, BiConsumer<ServerLevel, ServerPlayer> action) {
        FORMS.put(id, new SimpleForm(id, nameKey, cooldownTicks, action));
    }

    private record SimpleForm(
            int id,
            String nameKey,
            int cooldownTicks,
            BiConsumer<ServerLevel, ServerPlayer> action
    ) implements BreathForm {

        @Override
        public void cast(ServerLevel level, ServerPlayer player) {
            action.accept(level, player);
        }
    }

    /**
     * Flat hit value (HP at starting stats) to pipeline coefficient. Water 2-10 use this so
     * damage scales with STR/TEC, PvP 0.85, level adjust and the per-hit cap, like the other styles.
     */
    private static float water(ServerPlayer player, LivingEntity target, float flat) {
        double startScale = StatBalance.breathingPower(StatBalance.START_STAT, StatBalance.START_STAT) * StatBalance.MC_DAMAGE_SCALE;
        return DamagePipeline.breathing(player, target, flat / startScale);
    }

    /** Players further than this get no fx event. */
    private static final double FX_SEND_DISTANCE_SQR = 96.0D * 96.0D;

    /**
     * One semantic VFX event for the whole cast (forms 3, 6, 10): every client
     * draws the strokes and the water dragon itself, following the caster.
     */
    private static void sendFx(ServerLevel level, ServerPlayer player, int form) {
        Vec3 look = HitShape.horizontalLook(player);
        AbilityFxPayload fx = new AbilityFxPayload(form, player.getId(),
                (float) player.getX(), (float) player.getY(), (float) player.getZ(),
                (float) look.x, (float) look.z, level.getRandom().nextLong());
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= FX_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }
    }

    /** Runs a later step only while the caster is still alive and in the same level. */
    private static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                step.run();
            }
        });
    }

    private static void lunge(ServerPlayer player, double forward, double up) {
        Vec3 direction = HitShape.horizontalLook(player);
        player.push(direction.x * forward, up, direction.z * forward);
        player.hurtMarked = true;
    }

    private static Vec3 away(ServerPlayer player, LivingEntity target) {
        Vec3 away = target.position().subtract(player.position());
        away = new Vec3(away.x, 0.0D, away.z);

        if (away.lengthSqr() < 1.0E-4D) {
            away = HitShape.horizontalLook(player);
        }

        return away.normalize();
    }

    /**
     * A crescent wave that leaves the blade and flies forward, hitting each
     * enemy once on its way.
     */
    private static void flyingWave(
            ServerLevel level,
            ServerPlayer player,
            int startDelay,
            double startDistance,
            double range,
            double radius,
            double width,
            float damage
    ) {
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 origin = player.position().add(0.0D, 1.1D, 0.0D);
        Set<UUID> struck = new HashSet<>();
        int steps = 7;

        for (int i = 0; i < steps; i++) {
            final int index = i;

            later(level, player, startDelay + index * 2, () -> {
                double distance = startDistance + (range - startDistance) * index / (steps - 1.0D);
                Vec3 center = origin.add(look.scale(distance));

                WaterVfx.flyingCrescent(level, center, look, radius, width, index % 2 == 1);

                for (LivingEntity target : HitShape.sphereAt(level, player, center, radius * 0.8D)) {
                    if (struck.add(target.getUUID())) {
                        BreathDamage.apply(level, player, target, water(player, target, damage), look.scale(0.6D).add(0.0D, 0.2D, 0.0D));
                    }
                }
            });
        }
    }

    // 2 — Water Wheel: forward somersault, a giant wheel crashes down then rolls ahead
    private static void waterWheel(ServerLevel level, ServerPlayer player) {
        lunge(player, 0.6D, 0.5D);

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.1F, 0.9F);
        WaterVfx.waterWheel(level, player, 3.2D * SIZE_WHEEL, 1.5D * SIZE_WHEEL);

        later(level, player, 6, () -> {
            WaterVfx.waterWheel(level, player, 3.8D * SIZE_WHEEL, 2.5D * SIZE_WHEEL);
            WaterVfx.cameraShake(level, player, 1.2F, 6);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.2F, 0.9F);
            KimetsuSounds.play(level, player, KimetsuSounds.SWORD_HIT, 1.0F, 0.8F);

            for (LivingEntity target : HitShape.sector(level, player, 6.0D * SIZE_WHEEL, 50.0D, 4.0D * SIZE_WHEEL)) {
                BreathDamage.apply(level, player, target, water(player, target, 7.0F), away(player, target).scale(0.5D).add(0.0D, -0.1D, 0.0D));
            }

            // The wheel keeps rolling forward on its own.
            Vec3 look = HitShape.horizontalLook(player);
            Vec3 start = player.position().add(0.0D, 2.6D * SIZE_WHEEL, 0.0D);
            Set<UUID> struck = new HashSet<>();

            for (int i = 1; i <= 5; i++) {
                final int index = i;

                later(level, player, index * 2, () -> {
                    Vec3 center = start.add(look.scale((2.5D + index * 2.0D) * SIZE_WHEEL));
                    WaterVfx.wheelAt(level, center, look, 2.6D * SIZE_WHEEL, 1.6D * SIZE_WHEEL, 8);

                    for (LivingEntity target : HitShape.sphereAt(level, player, center, 2.8D * SIZE_WHEEL)) {
                        if (struck.add(target.getUUID())) {
                            BreathDamage.apply(level, player, target, water(player, target, 5.0F), look.scale(0.6D).add(0.0D, 0.3D, 0.0D));
                        }
                    }
                });
            }
        });
    }

    // 3 — Flowing Dance: three weaving serpents of water reaching far ahead
    private static void flowingDance(ServerLevel level, ServerPlayer player) {
        sendFx(level, player, 3);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 0.9F, 1.2F);

        for (int step = 0; step < 3; step++) {
            final int index = step;

            later(level, player, index * 5, () -> {
                lunge(player, 0.6D, 0.05D);
                KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.0F, 1.1F + index * 0.1F);

                for (LivingEntity target : HitShape.ray(level, player, (8.0D + index * 1.5D) * SIZE_DANCE, 2.0D * SIZE_DANCE)) {
                    BreathDamage.apply(level, player, target, water(player, target, 5.0F), HitShape.horizontalLook(player).scale(0.3D));
                }
                if (index == 2) {
                    // The water dragon (client fx) runs the last serpent's path.
                    KimetsuSounds.play(level, player, KimetsuSounds.WATER_THRUST, 0.8F, 1.2F);
                }
            });
        }
    }

    // 4 — Striking Tide: three towering rising cuts, each bigger than the last
    private static void strikingTide(ServerLevel level, ServerPlayer player) {
        for (int step = 0; step < 3; step++) {
            final int index = step;

            later(level, player, index * 5, () -> {
                float damage = 5.0F + index * 2.0F;
                double radius = (3.8D + index * 1.0D) * SIZE_TIDE;

                lunge(player, 0.35D, 0.0D);
                WaterVfx.strikingTideArc(level, player, index, radius);
                KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.1F, 0.9F + index * 0.18F);

                if (index == 2) {
                    WaterVfx.cameraShake(level, player, 1.4F, 6);
                    KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.0F, 0.9F);
                }

                for (LivingEntity target : HitShape.sector(level, player, radius + 1.2D * SIZE_TIDE, 55.0D, radius)) {
                    BreathDamage.apply(
                            level,
                            player,
                            target,
                            water(player, target, damage),
                            HitShape.horizontalLook(player).scale(0.35D).add(0.0D, 0.15D * (index + 1), 0.0D)
                    );
                }
            });
        }
    }

    // 5 — Blessed Rain After the Drought: a towering merciful cut on the nearest target
    private static void blessedRain(ServerLevel level, ServerPlayer player) {
        List<LivingEntity> candidates = new ArrayList<>(HitShape.ray(level, player, 9.0D * SIZE_RAIN, 1.5D));
        candidates.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 1.0F, 1.3F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_RAIN, 0.8F, 1.5F);

        if (candidates.isEmpty()) {
            Vec3 point = player.position().add(HitShape.horizontalLook(player).scale(4.0D * SIZE_RAIN)).add(0.0D, 0.9D, 0.0D);
            WaterVfx.blessedRain(level, player, point);
            return;
        }

        LivingEntity target = candidates.get(0);
        Vec3 point = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);

        WaterVfx.blessedRain(level, player, point);
        BreathDamage.apply(level, player, target, water(player, target, 12.0F), null);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
    }

    // 6 — Whirlpool: a giant vortex that drags enemies in, then erupts into a water tower
    private static void whirlpool(ServerLevel level, ServerPlayer player) {
        sendFx(level, player, 6);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 1.3F, 0.6F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 1.2F, 0.8F);

        int steps = 6;

        for (int tick = 0; tick < steps; tick++) {
            final int phase = tick;
            final boolean finale = tick == steps - 1;

            later(level, player, tick * 4, () -> {

                for (LivingEntity target : HitShape.sphere(level, player, 8.0D * SIZE_WHIRLPOOL)) {
                    Vec3 pull = player.position().subtract(target.position());

                    if (finale) {
                        BreathDamage.apply(level, player, target, water(player, target, 6.0F), new Vec3(0.0D, 0.9D, 0.0D));
                        continue;
                    }

                    if (pull.lengthSqr() > 1.4D * 1.4D) {
                        Vec3 swirl = new Vec3(-pull.z, 0.0D, pull.x).normalize().scale(0.18D);
                        Vec3 step = pull.normalize().scale(0.32D).add(swirl);
                        target.push(step.x, 0.04D, step.z);
                        target.hurtMarked = true;
                    }

                    if (phase % 2 == 0) {
                        BreathDamage.apply(level, player, target, water(player, target, 2.0F), null);
                    }
                }

                if (finale) {
                    WaterVfx.cameraShake(level, player, 1.6F, 8);
                    KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.3F, 0.7F);
                }
            });
        }
    }

    // 7 — Drop Ripple Thrust: a lunging thrust that shoots a long water jet
    private static void dropRippleThrust(ServerLevel level, ServerPlayer player) {
        lunge(player, 0.8D, 0.0D);

        WaterVfx.dropRippleThrust(level, player, 12.0D * SIZE_THRUST);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_THRUST, 1.2F, 1.3F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 0.9F, 1.4F);

        Vec3 look = player.getLookAngle();

        for (LivingEntity target : HitShape.ray(level, player, 12.0D * SIZE_THRUST, 1.3D * SIZE_THRUST)) {
            BreathDamage.apply(level, player, target, water(player, target, 11.0F), look.scale(0.7D));
        }
    }

    // 8 — Waterfall Basin: leap high, then bring a towering waterfall down
    private static void waterfallBasin(ServerLevel level, ServerPlayer player) {
        lunge(player, 0.35D, 0.75D);

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.0F, 0.8F);

        later(level, player, 6, () -> {
            Vec3 center = player.position().add(HitShape.horizontalLook(player).scale(3.0D * SIZE_WATERFALL));

            player.setDeltaMovement(player.getDeltaMovement().multiply(0.4D, 0.0D, 0.4D).add(0.0D, -1.0D, 0.0D));
            player.hurtMarked = true;

            WaterVfx.waterfallCurtain(level, player, center, 9.0D * SIZE_WATERFALL);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.4F, 0.6F);
        });

        later(level, player, 10, () -> {
            Vec3 center = player.position().add(HitShape.horizontalLook(player).scale(3.0D * SIZE_WATERFALL));

            WaterVfx.waterfallImpact(level, center, 5.0D * SIZE_WATERFALL);
            WaterVfx.cameraShake(level, player, 2.4F, 10);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.5F, 0.55F);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_IMPACT, 0.6F, 1.4F);

            for (LivingEntity target : HitShape.sphereAt(level, player, center, 5.5D * SIZE_WATERFALL)) {
                BreathDamage.apply(level, player, target, water(player, target, 12.0F), new Vec3(0.0D, -0.2D, 0.0D));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
            }
        });
    }

    // 9 — Splashing Water Flow: a gliding dash leaving a river behind, cutting what it passes
    private static void splashingWaterFlow(ServerLevel level, ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 2, false, false, true));

        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 1.0F, 1.3F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 0.9F, 1.1F);

        Set<UUID> struck = new HashSet<>();

        for (int step = 0; step < 6; step++) {
            final int index = step;

            later(level, player, index * 3, () -> {
                lunge(player, 0.55D, index == 0 ? 0.15D : 0.0D);
                WaterVfx.splashingWaterFlowStep(level, player, index);

                for (LivingEntity target : HitShape.sphere(level, player, 3.2D * SIZE_FLOW)) {
                    if (struck.add(target.getUUID())) {
                        BreathDamage.apply(level, player, target, water(player, target, 9.0F), away(player, target).scale(0.45D));
                        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 0.9F, 1.3F);
                    }
                }
            });
        }
    }

    // 10 — Constant Flux: a water dragon coils higher with every hit, then dives forward
    private static void constantFlux(ServerLevel level, ServerPlayer player) {
        sendFx(level, player, 10);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.2F, 0.85F);
        KimetsuSounds.play(level, player, KimetsuSounds.WATER_SWELL, 1.0F, 0.8F);

        int steps = 6;

        for (int step = 0; step < steps; step++) {
            final int index = step;

            later(level, player, index * 4, () -> {
                float damage = 2.0F + index * 0.8F;
                double radius = (2.8D + index * 0.35D) * SIZE_FLUX;

                lunge(player, 0.25D, 0.0D);
                KimetsuSounds.play(level, player, KimetsuSounds.WATER_SLASH, 1.0F, 0.85F + index * 0.12F);

                for (LivingEntity target : HitShape.sphere(level, player, radius + 1.5D * SIZE_FLUX)) {
                    BreathDamage.apply(level, player, target, water(player, target, damage), HitShape.horizontalLook(player).scale(0.15D * (index + 1)));
                }
            });
        }

        later(level, player, steps * 4 + 2, () -> {
            double range = 11.0D * SIZE_FLUX;
            Vec3 end = player.position().add(HitShape.horizontalLook(player).scale(range));

            WaterVfx.cameraShake(level, player, 2.6F, 12);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_SPLASH, 1.5F, 0.6F);
            KimetsuSounds.play(level, player, KimetsuSounds.WATER_IMPACT, 0.6F, 1.2F);

            for (LivingEntity target : HitShape.ray(level, player, range, 2.0D * SIZE_FLUX)) {
                BreathDamage.apply(level, player, target, water(player, target, 6.0F), HitShape.horizontalLook(player).scale(0.9D).add(0.0D, 0.4D, 0.0D));
            }

            for (LivingEntity target : HitShape.sphereAt(level, player, end, 3.5D * SIZE_FLUX)) {
                BreathDamage.apply(level, player, target, water(player, target, 4.0F), new Vec3(0.0D, 0.6D, 0.0D));
            }
        });
    }
}
