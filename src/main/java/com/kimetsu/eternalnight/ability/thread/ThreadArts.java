package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Demon Blood Demon Art: Thread (Rui style), cast bare-handed. Ids are
 * {@link SkillIds#THREAD_BASE} + slot (101..111).
 *
 * <p>Numbers live in {@code kimetsu-eternal-night/ability/thread/*.json}. Each
 * form sends one {@link AbilityFxPayload}; clients draw the threads themselves
 * ({@code client/vfx/ThreadFx}) from the same geometry helpers the server hits
 * with, so the hitbox is the drawn thread. Later happenings send small events
 * ({@link #FX_HIT}, {@link #FX_CLAW}, {@link #FX_SNARE}).</p>
 */
public final class ThreadArts {

    /** Extra fx events (not skills). */
    public static final int FX_SNARE = 197;
    public static final int FX_CLAW = 198;
    public static final int FX_HIT = 199;
    /** A right-click claw swing (hit or miss): power = combo step. */
    public static final int FX_CLAW_SWING = 200;

    /** Players further than this get no fx event. */
    private static final double FX_SEND_DISTANCE_SQR = 96.0D * 96.0D;
    private static final double HIT_SEND_DISTANCE_SQR = 64.0D * 64.0D;

    private static final Map<Integer, BreathForm> FORMS = new LinkedHashMap<>();

    static {
        register(ThreadCut.definition(), ThreadCut::cast);
        register(SpiderWeb.DATA.get(), SpiderWeb::cast);
        register(CuttingWheel.definition(), CuttingWheel::cast);
        register(ThreadCage.definition(), ThreadCage::cast);
        register(ThreadPull.DATA.get(), ThreadPull::cast);
        register(WebWall.DATA.get(), WebWall::cast);
        register(ThreadSnare.DATA.get(), ThreadSnare::cast);
        register(BloodThread.DATA.get(), BloodThread::cast);
        register(ThreadWhip.DATA.get(), ThreadWhip::cast);
        register(SkyThreads.DATA.get(), SkyThreads::cast);
        register(AyameKago.DATA.get(), AyameKago::cast);
    }

    private ThreadArts() {
    }

    /** Form by full skill id (101..111), or null. */
    public static BreathForm get(int id) {
        return FORMS.get(id);
    }

    public static Map<Integer, BreathForm> all() {
        return Collections.unmodifiableMap(FORMS);
    }

    static AbilityDefinition load(String file, String name, String... required) {
        try {
            return AbilityDefinition.load(file, required);
        } catch (Exception exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU thread data invalid, {} disabled: {}", name, exception.getMessage());
            return null;
        }
    }

    /** Lazily loaded JSON of one form (client and server share it). */
    public static final class Data {
        private final String file;
        private AbilityDefinition def;
        private boolean loaded;

        public Data(String name) {
            this.file = "kimetsu-eternal-night/ability/thread/" + name + ".json";
        }

        public synchronized AbilityDefinition get() {
            if (!loaded) {
                loaded = true;
                def = load(file, file);
            }
            return def;
        }
    }

    private static void register(AbilityDefinition def, BiConsumer<ServerLevel, ServerPlayer> action) {
        if (def == null || !SkillIds.isThread(def.form())) {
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

    // ------------------------------------------------------------------ shared geometry

    /** Unit vector to the caster's right on the ground plane. */
    public static Vec3 right(Vec3 look) {
        return new Vec3(-look.z, 0.0D, look.x);
    }

    /** Where threads leave the caster: right hand, chest high, a little forward. */
    public static Vec3 hand(Vec3 feet, Vec3 look, double height) {
        return hand(feet, look, height, 1);
    }

    /** {@code side} +1 = right hand, -1 = left hand, 0 = between both hands. */
    public static Vec3 hand(Vec3 feet, Vec3 look, double height, int side) {
        return feet.add(0.0D, height, 0.0D).add(right(look).scale(0.3D * side)).add(look.scale(0.35D));
    }

    /**
     * Ground point the caster aims at: the block the eyes look at (up to
     * {@code range}), else the end of the look; never closer than {@code min};
     * then dropped up to {@code drop} blocks to the ground. Client and server.
     */
    public static Vec3 aim(Level level, Entity caster, double range, double min, double drop) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 point = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(range));
        Vec3 flat = new Vec3(point.x - caster.getX(), 0.0D, point.z - caster.getZ());
        if (flat.length() < min) {
            Vec3 dir = Vec3.directionFromRotation(0.0F, caster.getYRot());
            point = new Vec3(caster.getX() + dir.x * min, point.y, caster.getZ() + dir.z * min);
        }
        return ground(level, point, drop, caster);
    }

    /** {@code point} dropped to the first ground below (up to {@code drop}); caster feet height if none. */
    public static Vec3 ground(Level level, Vec3 point, double drop, Entity caster) {
        Vec3 from = point.add(0.0D, 0.5D, 0.0D);
        BlockHitResult ground = level.clip(new ClipContext(from, from.add(0.0D, -drop - 0.5D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double y = ground.getType() == HitResult.Type.BLOCK ? ground.getLocation().y : caster.getY();
        return new Vec3(point.x, y, point.z);
    }

    // ------------------------------------------------------------------ server helpers

    /** Every later step goes through here, so a stagger can cut it (pvp FormStepCutMixin). */
    static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                step.run();
            }
        });
    }

    /** Lingering zones (web, wall, snare): keep working after a stagger, stop if the caster leaves. */
    static void zone(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        AbilityScheduler.schedule(level.getServer(), delay, () -> {
            if (!player.isRemoved() && player.level() == level) {
                step.run();
            }
        });
    }

    static void sendFx(ServerLevel level, ServerPlayer player, int form, Vec3 at, Vec3 look) {
        sendFx(level, player, form, at, look, 0.0F);
    }

    /** One fx event per cast. {@code power}: charge (ult) or a form flag; +10 = caster is in Blood Thread. */
    static void sendFx(ServerLevel level, ServerPlayer player, int form, Vec3 at, Vec3 look, float power) {
        float p = power + (BloodThread.active(player) ? 10.0F : 0.0F);
        AbilityFxPayload fx = new AbilityFxPayload(form, player.getId(),
                (float) at.x, (float) at.y, (float) at.z,
                (float) look.x, (float) look.z, level.getRandom().nextLong(), p);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= FX_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }
    }

    /** Small event for things that happen later (hit burst, claw, snare): {@code id} = who did it / got it. */
    static void sendEvent(ServerLevel level, int event, int id, Vec3 at, Vec3 look, float power) {
        AbilityFxPayload fx = new AbilityFxPayload(event, id, (float) at.x, (float) at.y, (float) at.z,
                (float) look.x, (float) look.z, level.getRandom().nextLong(), power);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(at) <= HIT_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }
    }

    static void hit(ServerLevel level, ServerPlayer player, LivingEntity target, double coefficient, Vec3 knockback) {
        hit(level, player, target, coefficient, knockback, false);
    }

    static void hit(ServerLevel level, ServerPlayer player, LivingEntity target, double coefficient, Vec3 knockback,
                    boolean ultimate) {
        double c = coefficient * BloodThread.multiplier(player);
        float damage = DamagePipeline.bloodArt(player, target, c, ultimate);
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        if (knockback != null) {
            target.push(knockback.x, knockback.y, knockback.z);
            target.hurtMarked = true;
        }
        ThreadVfx.impact(level, target);
        Vec3 look = HitShape.horizontalLook(player);
        sendEvent(level, FX_HIT, player.getId(), middle(target), look,
                ultimate ? 2.0F : (BloodThread.active(player) ? 1.0F : 0.0F));
    }

    static Vec3 away(ServerPlayer player, LivingEntity target) {
        Vec3 away = target.position().subtract(player.position());
        away = new Vec3(away.x, 0.0D, away.z);
        if (away.lengthSqr() < 1.0E-4D) {
            away = HitShape.horizontalLook(player);
        }
        return away.normalize();
    }

    static Vec3 middle(LivingEntity target) {
        return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
    }

    /** Distance from point {@code p} to the segment a..b. */
    public static double toSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        double t = len < 1.0E-6D ? 0.0D : Math.max(0.0D, Math.min(1.0D, p.subtract(a).dot(ab) / len));
        return p.distanceTo(a.add(ab.scale(t)));
    }
}
