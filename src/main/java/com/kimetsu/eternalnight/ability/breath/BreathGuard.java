package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.breath.BreathData.Spec;
import com.kimetsu.eternalnight.ability.breath.BreathData.Step;
import com.kimetsu.eternalnight.combat.ElementVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ServerVfxSink;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Defensive windows of the data-driven breathings, server only, checked from the
 * damage hook ({@code LivingEntityGuardMixin}) before guard and armour.
 *
 * <ul>
 * <li>evade: a dodge step's short window, every eligible hit is stopped (no long immunity);</li>
 * <li>guard: hits from the front arc lose {@code red} of their damage;</li>
 * <li>counter: the first eligible hit from the arc is stopped (or reduced by {@code red})
 * and answered once with a cut at the attacker if it is within reach.</li>
 * </ul>
 * Not eligible (like Flame's counters): hits with no attacker, explosions, fire,
 * anything that bypasses invulnerability.
 */
public final class BreathGuard {

    private static final class Window {
        long evadeUntil = -1L;
        long guardUntil = -1L;
        double guardRed;
        double guardCos;
        long counterUntil = -1L;
        double counterCos;
        double counterRed;
        double counterCoef;
        double counterReach;
        boolean countered;
        Spec spec;
    }

    private static final Map<UUID, Window> WINDOWS = new HashMap<>();

    private BreathGuard() {
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WINDOWS.remove(handler.player.getUUID()));
    }

    private static Window of(ServerPlayer player) {
        return WINDOWS.computeIfAbsent(player.getUUID(), id -> new Window());
    }

    static void evade(ServerPlayer player, long until) {
        Window w = of(player);
        w.evadeUntil = Math.max(w.evadeUntil, until);
    }

    static void guard(ServerPlayer player, Spec spec, Step step, long now) {
        Window w = of(player);
        w.guardUntil = now + Math.max(1, step.i("win"));
        w.guardRed = Math.max(0.0D, Math.min(1.0D, step.d("red")));
        w.guardCos = cosOf(step.d("arc"));
        w.spec = spec;
    }

    static void counter(ServerPlayer player, Spec spec, Step step, long now) {
        Window w = of(player);
        w.counterUntil = now + Math.max(1, step.i("win"));
        w.counterCos = cosOf(step.d("arc"));
        w.counterRed = step.d("red");
        w.counterCoef = step.d("coef");
        w.counterReach = Math.max(1.5D, step.d("r"));
        w.countered = false;
        w.spec = spec;
        KimetsuSounds.play(player.level(), player, KimetsuSounds.GUARD_RAISE, 0.6F, 1.3F);
    }

    private static double cosOf(double arcDeg) {
        return arcDeg >= 359.0D ? -2.0D : Math.cos(Math.toRadians(Math.max(1.0D, arcDeg) * 0.5D));
    }

    /**
     * @return damage absorbed by a breath window (0 = none; {@code >= amount} = the hit is stopped)
     */
    public static float onIncomingHit(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (WINDOWS.isEmpty() || !(victim instanceof ServerPlayer player)) {
            return 0.0F;
        }
        Window w = WINDOWS.get(player.getUUID());
        if (w == null || !eligible(source)) {
            return 0.0F;
        }
        long now = level.getGameTime();
        if (now > w.evadeUntil && now > w.guardUntil && now > w.counterUntil) {
            return 0.0F;
        }
        Entity direct = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        Vec3 from = direct.position().subtract(player.position());
        Vec3 flat = new Vec3(from.x, 0.0D, from.z);
        Vec3 look = HitShape.horizontalLook(player);
        double dot = flat.lengthSqr() < 1.0E-4D ? 1.0D : flat.normalize().dot(look);
        Vec3 contact = player.position().add(0.0D, 1.2D, 0.0D)
                .add((flat.lengthSqr() > 1.0E-4D ? flat.normalize() : look).scale(0.7D));
        BreathElement el = w.spec != null ? w.spec.element() : BreathElement.WIND;

        if (now <= w.evadeUntil) {
            ElementVfx.motifs(new ServerVfxSink(level), el, player.position().add(0.0D, 1.0D, 0.0D), 4, 0.4D);
            return amount;
        }
        if (now <= w.counterUntil && !w.countered && dot >= w.counterCos) {
            w.countered = true;
            ElementVfx.contact(new ServerVfxSink(level), el, contact);
            KimetsuSounds.play(level, player, KimetsuSounds.GUARD_PARRY, 0.6F, 1.6F);
            answer(level, player, w, source, contact);
            return w.counterRed > 0.0D ? (float) (amount * w.counterRed) : amount;
        }
        if (now <= w.guardUntil && dot >= w.guardCos && w.guardRed > 0.0D) {
            ElementVfx.contact(new ServerVfxSink(level), el, contact);
            KimetsuSounds.play(level, player, KimetsuSounds.GUARD_BLOCK, 0.5F, 1.2F);
            return (float) (amount * w.guardRed);
        }
        return 0.0F;
    }

    private static void answer(ServerLevel level, ServerPlayer player, Window w, DamageSource source, Vec3 contact) {
        Entity attacker = source.getEntity();
        Vec3 toward = HitShape.horizontalLook(player);
        if (w.spec != null && w.counterCoef > 0.0D && attacker instanceof LivingEntity living && living != player
                && living.isAlive() && living.distanceTo(player) <= w.counterReach && HitShape.isValidTarget(player, living)) {
            Vec3 d = living.position().subtract(player.position());
            if (d.x * d.x + d.z * d.z > 1.0E-4D) {
                toward = new Vec3(d.x, 0.0D, d.z).normalize();
            }
            BreathEngine.Cast cast = new BreathEngine.Cast(w.spec);
            Step step = counterStep(w.spec);
            if (step != null) {
                BreathEngine.hit(level, player, cast, step, living, toward.scale(0.45D).add(0.0D, 0.1D, 0.0D));
            }
        }
        BreathElement el = w.spec.element();
        KimetsuSounds.play(level, player, el.slash, 1.0F, 1.1F);
        BreathEngine.sendEvent(level, el.fxCounter(), player.getId(), contact, toward, 0.0F);
    }

    private static Step counterStep(Spec spec) {
        for (Step step : spec.steps()) {
            if (step.kind == BreathData.COUNTER) {
                return step;
            }
        }
        return null;
    }

    private static boolean eligible(DamageSource source) {
        if (source.getEntity() == null && source.getDirectEntity() == null) {
            return false;
        }
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.IS_FIRE);
    }
}
