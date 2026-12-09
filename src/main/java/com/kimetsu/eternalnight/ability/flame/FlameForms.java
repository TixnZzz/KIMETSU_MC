package com.kimetsu.eternalnight.ability.flame;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.AbilityRegistry;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.BreathStyle;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.combat.FlameVfx;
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
import net.minecraft.world.phys.AABB;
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
 * Flame Breathing, eleven forms (ids {@link SkillIds#FLAME_BASE} + slot, 301..311).
 *
 * <p>Aggressive style: forward burst, heavy cuts, short windows. Every number
 * lives in {@code kimetsu-eternal-night/ability/flame/*.json}. Each cast sends
 * one {@link AbilityFxPayload}; clients draw the fire themselves
 * ({@code client/vfx/FlameFx}) with the same geometry helpers the server hits
 * with, so the hitbox is the drawn stroke. Multi-hit forms split their total
 * coefficient across hits (never the full value per hit).</p>
 *
 * <p>Not built yet (no shared system to read from): Stamina cost, Mastery
 * unlocks, guard-damage multiplier. Values from the design doc that need them
 * are left out, not faked.</p>
 */
public final class FlameForms {

    public static final int UNKNOWING_FIRE = SkillIds.FLAME_BASE + 1;
    public static final int RISING_SUN = SkillIds.FLAME_BASE + 2;
    public static final int BLAZING_UNIVERSE = SkillIds.FLAME_BASE + 3;
    public static final int UNDULATION = SkillIds.FLAME_BASE + 4;
    public static final int FLAME_TIGER = SkillIds.FLAME_BASE + 5;
    public static final int CINDER_CRESCENT = SkillIds.FLAME_BASE + 6;
    public static final int SCORCHING_CROSS = SkillIds.FLAME_BASE + 7;
    public static final int BLAZING_CYCLONE = SkillIds.FLAME_BASE + 8;
    public static final int RENGOKU = SkillIds.FLAME_BASE + 9;
    public static final int BLAZING_STEP = SkillIds.FLAME_BASE + 10;
    public static final int SEARING_PARRY = SkillIds.FLAME_BASE + 11;

    /** Extra fx event (not a skill): a counter fired. power 0 = parry, 1 = perfect parry, 2 = undulation. */
    public static final int FX_COUNTER = SkillIds.FLAME_BASE + 90;

    private static final double FX_SEND_DISTANCE_SQR = 96.0D * 96.0D;
    /** Seconds a flame hit sets the target on fire. */
    static final float BURN_SECONDS = 4.0F;
    static final float BURN_SECONDS_ULT = 7.0F;

    private static final Map<Integer, BreathForm> FORMS = new LinkedHashMap<>();

    public static final BreathStyle STYLE = new BreathStyle() {
        @Override
        public String id() {
            return "flame";
        }

        @Override
        public String nameKey() {
            return "kimetsu.style.flame";
        }

        @Override
        public int formCount() {
            return FORMS.size();
        }

        @Override
        public List<BreathForm> forms() {
            return new ArrayList<>(FORMS.values());
        }

        @Override
        public BreathForm getForm(int formId) {
            return get(formId);
        }
    };

    static {
        register(FlameData.D1.get(), FlameForms::unknowingFire);
        register(FlameData.D2.get(), FlameForms::risingScorchingSun);
        register(FlameData.D3.get(), FlameForms::blazingUniverse);
        register(FlameData.D4.get(), FlameForms::bloomingFlameUndulation);
        register(FlameData.D5.get(), FlameForms::flameTiger);
        register(FlameData.D6.get(), FlameForms::cinderCrescent);
        register(FlameData.D7.get(), FlameForms::scorchingCross);
        register(FlameData.D8.get(), FlameForms::blazingCyclone);
        register(FlameData.D9.get(), FlameForms::rengoku);
        register(FlameData.D10.get(), FlameForms::blazingStep);
        register(FlameData.D11.get(), FlameForms::searingParry);
        AbilityRegistry.register(STYLE);
    }

    private FlameForms() {
    }

    /** Form by full skill id (301..311), or null. */
    public static BreathForm get(int id) {
        return FORMS.get(id);
    }

    public static Map<Integer, BreathForm> all() {
        return Collections.unmodifiableMap(FORMS);
    }

    private static void register(AbilityDefinition def, BiConsumer<ServerLevel, ServerPlayer> action) {
        if (def == null || !SkillIds.isFlame(def.form())) {
            return;
        }
        FORMS.put(def.form(), new Form(def.form(), SkillIds.nameKey(def.form()), def.cooldownTicks(), action));
    }

    private record Form(int id, String nameKey, int cooldownTicks,
                        BiConsumer<ServerLevel, ServerPlayer> action) implements BreathForm {
        @Override
        public void cast(ServerLevel level, ServerPlayer player) {
            action.accept(level, player);
        }
    }

    // ================================================================== shared geometry (client + server)

    /** Chest-high point {@code forward} blocks ahead of the feet. */
    public static Vec3 chest(Vec3 feet, Vec3 look, double forward, double height) {
        return feet.add(look.scale(forward)).add(0.0D, height, 0.0D);
    }

    /** Form 5: where the tiger's head is {@code t} ticks after launch (0..travel), eased out. */
    public static Vec3 tigerAt(AbilityDefinition def, Vec3 feet, Vec3 look, double t) {
        double travel = Math.max(1.0D, def.num("travel_ticks"));
        double s = Math.max(0.0D, Math.min(1.0D, t / travel));
        double eased = 1.0D - (1.0D - s) * (1.0D - s);
        Vec3 start = chest(feet, look, def.num("start_distance"), def.num("height"));
        // A low pounce: rises a little in the middle of the leap.
        return start.add(look.scale(def.num("range") * eased)).add(0.0D, Math.sin(s * Math.PI) * 0.6D, 0.0D);
    }

    /** Form 6: centre of the crescent wave at step {@code index}. */
    public static Vec3 cinderWave(AbilityDefinition def, Vec3 feet, Vec3 look, int index) {
        int steps = Math.max(2, def.ticks("wave.steps"));
        double start = def.num("wave.start_distance");
        double d = start + (def.num("wave.range") - start) * index / (steps - 1.0D);
        return chest(feet, look, d, def.num("wave.height"));
    }

    /** Form 7: one diagonal cut, side +1 = top right to bottom left, -1 mirrored. */
    public static List<Vec3> crossCut(AbilityDefinition def, Vec3 feet, Vec3 look, int side) {
        Vec3 center = chest(feet, look, def.num("cut.forward"), def.num("cut.height"));
        return FlameVfx.verticalArc(center, look, def.num("cut.radius"),
                def.num("cut.from_deg"), def.num("cut.to_deg"), def.num("cut.roll_deg") * side, 16);
    }

    /** Distance from point {@code p} to the segment a..b. */
    public static double toSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        double t = len < 1.0E-6D ? 0.0D : Math.max(0.0D, Math.min(1.0D, p.subtract(a).dot(ab) / len));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    // ================================================================== server helpers

    /** Every later step goes through here, so a stagger can cut it (pvp FormStepCutMixin). */
    static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                step.run();
            }
        });
    }

    static void sendFx(ServerLevel level, ServerPlayer player, int form, float power) {
        Vec3 look = HitShape.horizontalLook(player);
        sendEvent(level, form, player.getId(), player.position(), look, power, FX_SEND_DISTANCE_SQR);
    }

    static void sendEvent(ServerLevel level, int event, int id, Vec3 at, Vec3 look, float power, double distanceSqr) {
        AbilityFxPayload fx = new AbilityFxPayload(event, id, (float) at.x, (float) at.y, (float) at.z,
                (float) look.x, (float) look.z, level.getRandom().nextLong(), power);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(at) <= distanceSqr) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }
    }

    /** One validated hit: central damage pipeline, knockback, flame impact on the target. */
    static void hit(ServerLevel level, ServerPlayer player, LivingEntity target, double coefficient, Vec3 knockback,
                    boolean ultimate) {
        float damage = DamagePipeline.breathing(player, target, coefficient, ultimate, false);
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        // Every flame cut sets the target burning (stacks with lingering FlameZone ground).
        target.igniteForSeconds(ultimate ? BURN_SECONDS_ULT : BURN_SECONDS);
        if (knockback != null) {
            target.push(knockback.x, knockback.y, knockback.z);
            target.hurtMarked = true;
        }
        FlameVfx.impact(level, target);
    }

    /**
     * Fire burst at {@code center}: everyone inside {@code radius} not in {@code skip}
     * takes {@code coefficient}, is thrown out and set burning. Server sends the VFX.
     */
    static void explode(ServerLevel level, ServerPlayer player, Vec3 center, double radius, double coefficient,
                        double knockback, Set<UUID> skip, boolean ultimate) {
        com.kimetsu.eternalnight.combat.VfxSink sink = new com.kimetsu.eternalnight.combat.ServerVfxSink(level);
        FlameVfx.blast(sink, center, radius, 28);
        FlameVfx.groundRing(sink, new Vec3(center.x, center.y - 0.9D, center.z), radius * 1.1D);
        KimetsuSounds.at(level, center, KimetsuSounds.FLAME_IMPACT, 0.9F, 1.1F);
        for (LivingEntity target : HitShape.sphereAt(level, player, center, radius)) {
            if (skip != null && !skip.add(target.getUUID())) {
                continue;
            }
            Vec3 out = target.position().subtract(center);
            out = new Vec3(out.x, 0.0D, out.z);
            out = out.lengthSqr() < 1.0E-4D ? HitShape.horizontalLook(player) : out.normalize();
            hit(level, player, target, coefficient, out.scale(knockback).add(0.0D, 0.35D, 0.0D), ultimate);
        }
    }

    static void lunge(ServerPlayer player, double forward, double up) {
        Vec3 look = HitShape.horizontalLook(player);
        player.push(look.x * forward, up, look.z * forward);
        player.hurtMarked = true;
    }

    static Vec3 middle(LivingEntity target) {
        return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
    }

    static Vec3 away(ServerPlayer player, LivingEntity target) {
        Vec3 away = target.position().subtract(player.position());
        away = new Vec3(away.x, 0.0D, away.z);
        return away.lengthSqr() < 1.0E-4D ? HitShape.horizontalLook(player) : away.normalize();
    }

    /** Living targets whose middle is within {@code radius} of segment a..b, nearest to {@code a} first. */
    static List<LivingEntity> capsule(ServerLevel level, ServerPlayer player, Vec3 a, Vec3 b, double radius) {
        AABB box = new AABB(a, b).inflate(radius + 1.0D);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (HitShape.isValidTarget(player, target)
                    && toSegment(middle(target), a, b) <= radius + target.getBbWidth() * 0.5D) {
                out.add(target);
            }
        }
        out.sort(Comparator.comparingDouble(target -> target.distanceToSqr(a)));
        return out;
    }

    /** Keeps at most {@code max} targets (list is already ordered by priority). */
    static List<LivingEntity> limit(List<LivingEntity> targets, int max) {
        return targets.size() <= max ? targets : new ArrayList<>(targets.subList(0, Math.max(0, max)));
    }

    static List<LivingEntity> nearestFirst(List<LivingEntity> targets, ServerPlayer player) {
        List<LivingEntity> sorted = new ArrayList<>(targets);
        sorted.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        return sorted;
    }

    // ================================================================== 1 Unknowing Fire

    // Dash forward, one decisive horizontal cut along the dash line.
    private static void unknowingFire(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D1.get();
        Vec3 start = player.position();
        sendFx(level, player, UNKNOWING_FIRE, 0.0F);
        lunge(player, def.num("dash.push"), def.num("dash.up"));
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.8F, 1.3F);

        later(level, player, def.ticks("slash.delay_ticks"), () -> {
            Vec3 look = HitShape.horizontalLook(player);
            Vec3 a = start.add(0.0D, 1.0D, 0.0D);
            Vec3 b = player.position().add(look.scale(def.num("hit.reach"))).add(0.0D, 1.0D, 0.0D);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, 1.2F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IGNITE, 0.5F, 1.6F);
            for (LivingEntity target : limit(capsule(level, player, a, b, def.num("hit.radius")), def.ticks("hit.max_targets"))) {
                hit(level, player, target, def.num("coefficient"), look.scale(def.num("knockback")).add(0.0D, 0.1D, 0.0D), false);
            }
            // The dash line keeps burning.
            Vec3 end = player.position();
            FlameZone.spawn(level, player, start.add(end).scale(0.5D), def.num("zone.radius"), def.num("zone.coefficient"), def.ticks("zone.ticks"));
            FlameZone.spawn(level, player, end, def.num("zone.radius"), def.num("zone.coefficient"), def.ticks("zone.ticks"));
        });
    }

    // ================================================================== 2 Rising Scorching Sun

    // Low to high curved cut; small lift on hit (no launch, no air combo).
    private static void risingScorchingSun(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D2.get();
        sendFx(level, player, RISING_SUN, 0.0F);
        lunge(player, def.num("lunge.forward"), 0.0D);
        later(level, player, def.ticks("arc.delay_ticks"), () -> {
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, 1.4F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.6F, 1.5F);
            Vec3 look = HitShape.horizontalLook(player);
            Set<UUID> struck = new HashSet<>();
            for (LivingEntity target : HitShape.sector(level, player, def.num("hit.radius"), def.num("hit.half_angle"), def.num("hit.vertical"))) {
                struck.add(target.getUUID());
                hit(level, player, target, def.num("coefficient"), look.scale(0.15D).add(0.0D, def.num("lift"), 0.0D), false);
            }
            // Rising sun: a flare bursts at the top of the arc.
            later(level, player, def.ticks("blast.delay_ticks"), () -> explode(level, player,
                    chest(player.position(), HitShape.horizontalLook(player), def.num("blast.forward"), def.num("blast.height")),
                    def.num("blast.radius"), def.num("blast.coefficient"), def.num("blast.knockback"), struck, false));
        });
    }

    // ================================================================== 3 Blazing Universe

    // Small leap, sword overhead, heavy downward cut that bursts on the ground ahead.
    private static void blazingUniverse(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D3.get();
        sendFx(level, player, BLAZING_UNIVERSE, 0.0F);
        lunge(player, def.num("leap.forward"), def.num("leap.up"));
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.8F, 0.8F);

        later(level, player, def.ticks("arc.delay_ticks"), () ->
                KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.1F, 0.8F));
        later(level, player, def.ticks("impact.delay_ticks"), () -> {
            Vec3 look = HitShape.horizontalLook(player);
            Vec3 ground = player.position().add(look.scale(def.num("impact.distance")));
            WaterVfx.cameraShake(level, player, (float) def.num("shake"), def.ticks("shake_ticks"));
            KimetsuSounds.play(level, player, KimetsuSounds.SWORD_HIT, 1.1F, 0.7F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IMPACT, 0.5F, 1.5F);
            Set<UUID> struck = new HashSet<>();
            List<LivingEntity> targets = new ArrayList<>(HitShape.sector(level, player, def.num("hit.radius"), def.num("hit.half_angle"), def.num("hit.vertical")));
            targets.addAll(HitShape.sphereAt(level, player, ground, def.num("impact.radius")));
            for (LivingEntity target : targets) {
                if (struck.add(target.getUUID())) {
                    hit(level, player, target, def.num("coefficient"), new Vec3(0.0D, -0.2D, 0.0D), false);
                }
            }
            FlameZone.spawn(level, player, ground, def.num("zone.radius"), def.num("zone.coefficient"), def.ticks("zone.ticks"));
        });
    }

    // ================================================================== 4 Blooming Flame Undulation

    // A turning wall of flame in front. Attacks from the front are turned aside;
    // the first one turned triggers the counter cut (damage only on a real counter).
    private static void bloomingFlameUndulation(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D4.get();
        sendFx(level, player, UNDULATION, 0.0F);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.8F, 1.0F);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 0.8F, 0.7F);
        long now = level.getGameTime();
        FlameCounter.open(player, UNDULATION, now + def.ticks("window.ticks"), now - 1L, def.num("window.arc_deg"),
                def.num("counter.coefficient"), def.num("counter.coefficient"), def.num("counter.radius"));
    }

    // ================================================================== 5 Flame Tiger

    // Wind-up, then a flame tiger pounces along the line; three hits split 2.35x.
    private static void flameTiger(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D5.get();
        sendFx(level, player, FLAME_TIGER, 0.0F);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.9F, 0.7F);
        int windup = def.ticks("windup_ticks");
        int max = def.ticks("hit.max_targets");
        Vec3[] launch = new Vec3[2];
        Set<UUID> allowed = new HashSet<>();

        later(level, player, windup, () -> {
            launch[0] = player.position();
            launch[1] = HitShape.horizontalLook(player);
            lunge(player, def.num("lunge.forward"), 0.0D);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.1F, 0.8F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_ROAR, 0.55F, 1.6F);
        });

        for (int k = 1; k <= 3; k++) {
            final int index = k;
            int tick = def.ticks("hit" + k + ".tick");
            double coefficient = def.num("hit" + k + ".coefficient");
            later(level, player, tick, () -> {
                if (launch[0] == null) {
                    return;
                }
                Vec3 a = tigerAt(def, launch[0], launch[1], 0.0D);
                Vec3 head = tigerAt(def, launch[0], launch[1], tick - windup);
                if (index == 3) {
                    WaterVfx.cameraShake(level, player, (float) def.num("shake"), def.ticks("shake_ticks"));
                    KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IMPACT, 0.5F, 1.4F);
                }
                Set<UUID> bitten = new HashSet<>();
                for (LivingEntity target : capsule(level, player, a, head, def.num("hit.radius"))) {
                    // Target cap: the first three distinct targets of the cast, each once per hit event.
                    if (!allowed.contains(target.getUUID())) {
                        if (allowed.size() >= max) {
                            continue;
                        }
                        allowed.add(target.getUUID());
                    }
                    bitten.add(target.getUUID());
                    hit(level, player, target, coefficient, launch[1].scale(index == 3 ? 0.8D : 0.25D).add(0.0D, 0.15D, 0.0D), false);
                }
                if (index == 3) {
                    // The tiger lands: a fire blast where it bites, the ground keeps burning.
                    explode(level, player, head, def.num("blast.radius"), def.num("blast.coefficient"), def.num("blast.knockback"), bitten, false);
                    FlameZone.spawn(level, player, head.add(0.0D, -def.num("height"), 0.0D), def.num("zone.radius"),
                            def.num("zone.coefficient"), def.ticks("zone.ticks"));
                }
            });
        }
    }

    // ================================================================== 6 Cinder Crescent

    // Low sweep, a crescent of embers rolls forward along the ground (max 3 targets).
    private static void cinderCrescent(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D6.get();
        sendFx(level, player, CINDER_CRESCENT, 0.0F);
        Vec3 feet = player.position();
        Vec3 look = HitShape.horizontalLook(player);
        Set<UUID> struck = new HashSet<>();
        int steps = def.ticks("wave.steps");
        int max = def.ticks("hit.max_targets");
        int first = def.ticks("sweep.delay_ticks");

        later(level, player, first, () -> {
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, 0.7F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IGNITE, 0.6F, 0.6F);
        });
        for (int i = 0; i < steps; i++) {
            final int index = i;
            later(level, player, first + index * def.ticks("wave.interval_ticks"), () -> {
                Vec3 center = cinderWave(def, feet, look, index);
                for (LivingEntity target : nearestFirst(HitShape.sphereAt(level, player, center,
                        def.num("wave.radius") * def.num("wave.hit_radius_factor")), player)) {
                    if (struck.size() >= max && !struck.contains(target.getUUID())) {
                        continue;
                    }
                    if (struck.add(target.getUUID())) {
                        hit(level, player, target, def.num("coefficient"), look.scale(def.num("knockback")).add(0.0D, 0.1D, 0.0D), false);
                    }
                }
                if (index == steps - 1) {
                    FlameZone.spawn(level, player, center.add(0.0D, -def.num("wave.height"), 0.0D), def.num("zone.radius"),
                            def.num("zone.coefficient"), def.ticks("zone.ticks"));
                }
            });
        }
    }

    // ================================================================== 7 Scorching Cross

    // Two diagonal cuts (0.95x each), the second crossing the first into an X.
    private static void scorchingCross(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D7.get();
        sendFx(level, player, SCORCHING_CROSS, 0.0F);
        for (int k = 1; k <= 2; k++) {
            final int index = k;
            later(level, player, def.ticks("cut" + k + ".tick"), () -> {
                lunge(player, def.num("lunge.forward"), 0.0D);
                KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, index == 1 ? 1.1F : 1.35F);
                KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.5F, index == 1 ? 1.2F : 1.5F);
                Vec3 look = HitShape.horizontalLook(player);
                for (LivingEntity target : HitShape.sector(level, player, def.num("hit.radius"), def.num("hit.half_angle"), def.num("hit.vertical"))) {
                    hit(level, player, target, def.num("coefficient"), look.scale(def.num("knockback")), false);
                }
                if (index == 2) {
                    // The X detonates where the two cuts cross.
                    later(level, player, def.ticks("blast.delay_ticks"), () -> explode(level, player,
                            chest(player.position(), HitShape.horizontalLook(player), def.num("cut.forward"), def.num("cut.height")),
                            def.num("blast.radius"), def.num("blast.coefficient"), def.num("blast.knockback"), null, false));
                }
            });
        }
    }

    // ================================================================== 8 Blazing Cyclone

    // Three spins, each a ring of fire around the user; max 4 distinct targets.
    private static void blazingCyclone(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D8.get();
        sendFx(level, player, BLAZING_CYCLONE, 0.0F);
        Set<UUID> allowed = new HashSet<>();
        int max = def.ticks("hit.max_targets");
        int count = def.ticks("spin.count");
        for (int k = 0; k < count; k++) {
            final int index = k;
            later(level, player, k * def.ticks("spin.interval_ticks"), () -> {
                lunge(player, def.num("drift.forward"), 0.0D);
                KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, 0.9F + index * 0.15F);
                if (index == 0) {
                    KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IGNITE, 0.6F, 0.7F);
                }
                double coefficient = def.num("hit" + Math.min(3, index + 1) + ".coefficient");
                for (LivingEntity target : nearestFirst(HitShape.sphere(level, player, def.num("spin.radius")), player)) {
                    if (!allowed.contains(target.getUUID())) {
                        if (allowed.size() >= max) {
                            continue;
                        }
                        allowed.add(target.getUUID());
                    }
                    hit(level, player, target, coefficient, away(player, target).scale(def.num("knockback")), false);
                }
                if (index == count - 1) {
                    // Finale: the cyclone blows out into a fire ring and leaves the ground burning.
                    explode(level, player, player.position().add(0.0D, 1.0D, 0.0D), def.num("blast.radius"),
                            def.num("blast.coefficient"), def.num("blast.knockback"), null, false);
                    FlameZone.spawn(level, player, player.position(), def.num("zone.radius"), def.num("zone.coefficient"), def.ticks("zone.ticks"));
                }
            });
        }
    }

    // ================================================================== 9 Rengoku (ultimate, hold to charge)

    // Charge (visible + audible), then a committed dash; a flame dragon runs the
    // dash line and one strike lands at its end. Ultimate damage cap.
    private static void rengoku(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D9.get();
        ChargeSpec spec = ChargeSpec.isChargeable(def) ? ChargeSpec.from(def) : null;
        int held = ChargeServer.heldTicks(player);
        double power = spec == null ? 0.0D : spec.power(held);
        Vec3 start = player.position();

        sendFx(level, player, RENGOKU, (float) power);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IGNITE, 1.2F, 0.5F);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_ROAR, 0.35F, 1.6F);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, def.ticks("resistance.ticks"), 1, false, false, true));

        later(level, player, def.ticks("dash.push1_tick"), () -> lunge(player, def.num("dash.push"), def.num("dash.up")));
        later(level, player, def.ticks("dash.push2_tick"), () -> lunge(player, def.num("dash.push") * 0.6D, 0.0D));
        later(level, player, def.ticks("strike.tick"), () -> {
            Vec3 look = HitShape.horizontalLook(player);
            Vec3 a = start.add(0.0D, 1.0D, 0.0D);
            Vec3 b = player.position().add(look.scale(def.num("strike.reach"))).add(0.0D, 1.0D, 0.0D);
            double radius = def.num("strike.radius") + def.num("strike.radius_charged") * power;
            double coefficient = ChargeSpec.lerp(def.num("coefficient.min"), def.num("coefficient.max"), power);
            float shake = (float) ChargeSpec.lerp(def.num("shake.min"), def.num("shake.max"), power);
            WaterVfx.cameraShake(level, player, shake, def.ticks("shake_ticks"));
            KimetsuSounds.play(level, player, KimetsuSounds.SWORD_HIT, 1.3F, 0.6F);
            KimetsuSounds.play(level, player, KimetsuSounds.FLAME_IMPACT, 0.8F, 0.9F);
            Set<UUID> struck = new HashSet<>();
            for (LivingEntity target : limit(capsule(level, player, a, b, radius), def.ticks("hit.max_targets"))) {
                struck.add(target.getUUID());
                hit(level, player, target, coefficient,
                        look.scale(def.num("knockback")).add(0.0D, def.num("knockback_up"), 0.0D), true);
            }
            // The dragon detonates at the end of the dash; the whole line burns.
            explode(level, player, b, def.num("blast.radius") + def.num("blast.radius_charged") * power,
                    ChargeSpec.lerp(def.num("blast.coefficient.min"), def.num("blast.coefficient.max"), power),
                    def.num("blast.knockback"), struck, true);
            double zr = def.num("zone.radius") + def.num("zone.radius_charged") * power;
            int zt = def.ticks("zone.ticks");
            FlameZone.spawn(level, player, new Vec3(b.x, player.getY(), b.z), zr, def.num("zone.coefficient"), zt);
            FlameZone.spawn(level, player, start.add(new Vec3(b.x, start.y, b.z)).scale(0.5D), zr * 0.8D, def.num("zone.coefficient"), zt);
        });
    }

    // ================================================================== 10 Blazing Step

    // Short dash with an ember trail; a light contact cut only on a validated touch.
    private static void blazingStep(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D10.get();
        Vec3 start = player.position();
        sendFx(level, player, BLAZING_STEP, 0.0F);
        lunge(player, def.num("dash.push"), def.num("dash.up"));
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.5F, 1.8F);
        later(level, player, def.ticks("hit.tick"), () -> {
            Vec3 look = HitShape.horizontalLook(player);
            Vec3 a = start.add(0.0D, 1.0D, 0.0D);
            Vec3 b = player.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : limit(capsule(level, player, a, b, def.num("hit.radius")), def.ticks("hit.max_targets"))) {
                hit(level, player, target, def.num("coefficient"), look.scale(def.num("knockback")), false);
            }
            FlameZone.spawn(level, player, start.add(player.position()).scale(0.5D), def.num("zone.radius"),
                    def.num("zone.coefficient"), def.ticks("zone.ticks"));
        });
    }

    // ================================================================== 11 Searing Parry

    // Timed parry: an eligible hit inside the window is stopped and answered.
    private static void searingParry(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = FlameData.D11.get();
        sendFx(level, player, SEARING_PARRY, 0.0F);
        KimetsuSounds.play(level, player, KimetsuSounds.GUARD_RAISE, 0.8F, 1.4F);
        long now = level.getGameTime();
        FlameCounter.open(player, SEARING_PARRY, now + def.ticks("window.ticks"), now + def.ticks("window.perfect_ticks"),
                def.num("window.arc_deg"), def.num("counter.coefficient"), def.num("counter.coefficient_perfect"),
                def.num("counter.radius"));
    }
}
