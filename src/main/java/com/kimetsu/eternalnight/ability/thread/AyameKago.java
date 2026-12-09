package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;
import com.kimetsu.eternalnight.combat.WaterVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thread 11, ULTIMATE: Cage of Death (殺目籠 Ayame Kago), both hands, hold to charge.
 *
 * <p>Key down: a tall cage of threads springs up around the aimed spot (fixed
 * where the hold began) at {@code cage.radius_max}. Holding shrinks it toward
 * {@code cage.radius_min} and turns it blood red; anyone inside is slowed and
 * anyone touching the wall is cut a little every {@code wall.interval_ticks}.
 * Release (or the hold limit): every thread snaps to the middle and cuts all
 * inside {@code cut.count} times ({@code coefficient.min..max} by charge each,
 * ultimate damage cap per cut, so a full charge can kill).
 * Escape: get out before the radius reaches you, or hit the caster (charge
 * loss on hit, stagger cancels). Numbers: {@code thread/ayame_kago.json}.</p>
 */
public final class AyameKago {

    public static final int FORM = 111;
    public static final ThreadArts.Data DATA = new ThreadArts.Data("ayame_kago");

    private record Pin(Vec3 center, long at) {
    }

    private static final Map<UUID, Pin> CENTERS = new HashMap<>();

    private AyameKago() {
    }

    /** Cage radius for a charge power 0..1 (client and server). */
    public static double radius(AbilityDefinition def, double power) {
        return ChargeSpec.lerp(def.num("cage.radius_max"), def.num("cage.radius_min"), power);
    }

    public static Vec3 aim(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity caster, AbilityDefinition def) {
        return ThreadArts.aim(level, caster, def.num("aim.range"), def.num("aim.min_distance"), def.num("aim.drop"));
    }

    /** Called every server tick while the ult is held (ChargeServer). */
    public static void chargeTick(ServerLevel level, ServerPlayer player, ChargeSpec spec, int held) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Pin pin = CENTERS.get(player.getUUID());
        if (held <= 1 || pin == null || level.getGameTime() - pin.at > spec.holdLimitTicks() + 5) {
            pin = new Pin(aim(level, player, def), level.getGameTime());
            CENTERS.put(player.getUUID(), pin);
            ThreadVfx.cageRise(level, pin.center);
        }
        int every = Math.max(1, def.ticks("wall.interval_ticks"));
        if (held % every != 0) {
            return;
        }
        double r = radius(def, spec.power(held));
        Vec3 c = pin.center;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(c, c).inflate(r + 1.5D, 0.0D, r + 1.5D).expandTowards(0.0D, def.num("cage.height"), 0.0D).move(0.0D, -1.0D, 0.0D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            double d = Math.hypot(target.getX() - c.x, target.getZ() - c.z);
            if (d > r + 1.0D) {
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, every + 4, def.ticks("slow.amplifier"), false, true, true));
            if (Math.abs(d - r) <= 0.9D) {
                ThreadArts.hit(level, player, target, def.num("wall.coefficient"), null);
            }
        }
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        ChargeSpec spec = ChargeRules.spec(FORM);
        double power = spec == null ? 0.0D : spec.power(ChargeServer.heldTicks(player));
        Pin pin = CENTERS.remove(player.getUUID());
        Vec3 c = pin != null && level.getGameTime() - pin.at <= (spec == null ? 80 : spec.holdLimitTicks()) + 10
                ? pin.center : aim(level, player, def);
        Vec3 look = HitShape.horizontalLook(player);
        ThreadArts.sendFx(level, player, def.form(), c, look, (float) power);
        KimetsuSounds.play(level, player, KimetsuSounds.THREAD_HISS, 1.2F, 0.5F);
        ThreadVfx.castSound(level, player);

        double r = radius(def, power);
        int cuts = def.ticks("cut.count");
        for (int k = 0; k < cuts; k++) {
        final boolean first = k == 0;
        ThreadArts.later(level, player, def.ticks("cut.delay_ticks") + k * def.ticks("cut.interval_ticks"), () -> {
            double coefficient = ChargeSpec.lerp(def.num("coefficient.min"), def.num("coefficient.max"), power);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(c, c).inflate(r + 1.0D, 0.0D, r + 1.0D).expandTowards(0.0D, def.num("cage.height"), 0.0D).move(0.0D, -1.0D, 0.0D))) {
                if (!HitShape.isValidTarget(player, target)) {
                    continue;
                }
                if (Math.hypot(target.getX() - c.x, target.getZ() - c.z) <= r + target.getBbWidth() * 0.5D) {
                    ThreadArts.hit(level, player, target, coefficient, new Vec3(0.0D, def.num("knockback_up"), 0.0D), true);
                }
            }
            ThreadVfx.cageCut(level, c);
            if (first) {
                ThreadVfx.cageCut(level, c.add(0.0D, 2.0D, 0.0D));
                WaterVfx.cameraShake(level, player, (float) ChargeSpec.lerp(def.num("shake.min"), def.num("shake.max"), power),
                        10 + (int) Math.round(4 * power));
                KimetsuSounds.play(level, player, KimetsuSounds.THREAD_CAGE_SNAP, 0.6F, 1.6F);
            }
        });
        }
    }
}
