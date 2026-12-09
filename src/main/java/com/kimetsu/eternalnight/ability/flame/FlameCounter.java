package com.kimetsu.eternalnight.ability.flame;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ServerVfxSink;
import com.kimetsu.eternalnight.combat.WaterVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Defensive windows of Flame 4 (Blooming Flame Undulation) and Flame 11
 * (Searing Parry). Server only, called from the damage pipeline
 * ({@code LivingEntityGuardMixin}) before guard and armor.
 *
 * <p>Inside the window, an eligible hit from the front arc is stopped. The
 * first one stopped fires one counter cut at its attacker (if close enough);
 * later hits in the same window are only stopped, so several attackers cannot
 * farm counter damage. Not eligible: hits with no attacker or projectile
 * (fall, fire, lava, magic over time), explosions, and anything that bypasses
 * invulnerability. Outside the window there is no protection at all.</p>
 */
public final class FlameCounter {

    private static final class Window {
        final int form;
        final long until;
        final long perfectUntil;
        final double halfArcCos;
        final double coefficient;
        final double coefficientPerfect;
        final double radius;
        boolean countered;

        Window(int form, long until, long perfectUntil, double arcDeg, double coefficient,
               double coefficientPerfect, double radius) {
            this.form = form;
            this.until = until;
            this.perfectUntil = perfectUntil;
            this.halfArcCos = Math.cos(Math.toRadians(Math.min(360.0D, arcDeg) * 0.5D));
            this.coefficient = coefficient;
            this.coefficientPerfect = coefficientPerfect;
            this.radius = radius;
        }
    }

    private static final Map<UUID, Window> WINDOWS = new HashMap<>();

    private FlameCounter() {
    }

    /** Opens (replaces) the caster's window, open until game time {@code until} inclusive. */
    static void open(ServerPlayer player, int form, long until, long perfectUntil, double arcDeg,
                     double coefficient, double coefficientPerfect, double radius) {
        WINDOWS.put(player.getUUID(), new Window(form, until, perfectUntil, arcDeg, coefficient, coefficientPerfect, radius));
    }

    public static boolean isOpen(LivingEntity entity, long now) {
        Window window = WINDOWS.get(entity.getUUID());
        return window != null && now <= window.until;
    }

    /**
     * @return true when the hit is stopped (deflected or parried)
     */
    public static boolean onIncomingHit(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (WINDOWS.isEmpty() || !(victim instanceof ServerPlayer player)) {
            return false;
        }
        Window window = WINDOWS.get(player.getUUID());
        if (window == null) {
            return false;
        }
        long now = level.getGameTime();
        if (now > window.until) {
            WINDOWS.remove(player.getUUID());
            return false;
        }
        if (!eligible(source)) {
            return false;
        }
        Entity direct = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        Vec3 from = direct.position().subtract(player.position());
        Vec3 flat = new Vec3(from.x, 0.0D, from.z);
        Vec3 look = HitShape.horizontalLook(player);
        if (flat.lengthSqr() > 1.0E-4D && flat.normalize().dot(look) < window.halfArcCos) {
            return false; // from behind / outside the arc: it lands
        }

        Vec3 contact = player.position().add(0.0D, 1.2D, 0.0D)
                .add((flat.lengthSqr() > 1.0E-4D ? flat.normalize() : look).scale(0.7D));
        boolean perfect = window.form == FlameForms.SEARING_PARRY && now <= window.perfectUntil;
        FlameVfx.contact(new ServerVfxSink(level), contact);
        KimetsuSounds.play(level, player, KimetsuSounds.GUARD_PARRY, perfect ? 0.6F : 0.4F, perfect ? 1.9F : 1.6F);
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_BURST, 0.6F, 1.6F);

        if (!window.countered) {
            window.countered = true;
            counter(level, player, window, source, contact, perfect);
        }
        return true;
    }

    private static void counter(ServerLevel level, ServerPlayer player, Window window, DamageSource source,
                                Vec3 contact, boolean perfect) {
        float kind = window.form == FlameForms.UNDULATION ? 2.0F : perfect ? 1.0F : 0.0F;
        Entity attacker = source.getEntity();
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 toward = look;
        if (attacker instanceof LivingEntity living && living != player && living.isAlive()
                && living.distanceTo(player) <= window.radius && HitShape.isValidTarget(player, living)) {
            Vec3 d = living.position().subtract(player.position());
            if (d.x * d.x + d.z * d.z > 1.0E-4D) {
                toward = new Vec3(d.x, 0.0D, d.z).normalize();
            }
            double coefficient = perfect ? window.coefficientPerfect : window.coefficient;
            FlameForms.hit(level, player, living, coefficient, toward.scale(0.5D).add(0.0D, 0.15D, 0.0D), false);
        }
        KimetsuSounds.play(level, player, KimetsuSounds.FLAME_SLASH, 1.0F, perfect ? 1.5F : 1.2F);
        FlameForms.sendEvent(level, FlameForms.FX_COUNTER, player.getId(), contact, toward, kind, 64.0D * 64.0D);
    }

    private static boolean eligible(DamageSource source) {
        if (source.getEntity() == null && source.getDirectEntity() == null) {
            return false;
        }
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.IS_FIRE);
    }

    public static void clear() {
        WINDOWS.clear();
    }
}
