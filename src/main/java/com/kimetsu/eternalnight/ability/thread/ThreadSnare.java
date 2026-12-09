package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thread 7, Thread Snare (one hand, crouched): a faint thread is laid along the
 * ground in front. The first enemy to step on it is rooted for
 * {@code root.ticks} and cut. At most {@code trap.max} per caster (oldest goes).
 * Seen by everyone (faint, never invisible: fair in PvP).
 * Numbers: {@code thread/thread_snare.json}.
 */
public final class ThreadSnare {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("thread_snare");

    private static final Map<UUID, Deque<boolean[]>> TRAPS = new HashMap<>();

    private ThreadSnare() {
    }

    /** Trap ends on the ground (client and server). */
    public static Vec3[] ends(AbilityDefinition def, Vec3 feet, Vec3 look) {
        Vec3 a = feet.add(look.scale(def.num("trap.start"))).add(0.0D, 0.05D, 0.0D);
        return new Vec3[]{a, a.add(look.scale(def.num("trap.length")))};
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3[] ends = ends(def, player.position(), look);
        ThreadArts.sendFx(level, player, def.form(), player.position(), look);
        ThreadVfx.castSound(level, player);

        boolean[] alive = {true};
        Deque<boolean[]> mine = TRAPS.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        mine.addLast(alive);
        while (mine.size() > def.ticks("trap.max")) {
            mine.removeFirst()[0] = false;
        }

        AABB area = new AABB(ends[0], ends[1]).inflate(def.num("trap.trigger_radius") + 0.5D, 1.0D, def.num("trap.trigger_radius") + 0.5D);
        int life = def.ticks("trap.life_ticks");
        int every = Math.max(1, def.ticks("trap.tick_interval"));
        for (int t = every; t <= life; t += every) {
            final boolean last = t + every > life;
            ThreadArts.zone(level, player, t, () -> {
                if (!alive[0]) {
                    return;
                }
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (!HitShape.isValidTarget(player, target)) {
                        continue;
                    }
                    if (ThreadArts.toSegment(target.position(), ends[0], ends[1]) <= def.num("trap.trigger_radius")
                            && Math.abs(target.getY() - ends[0].y) < 1.0D) {
                        alive[0] = false;
                        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, def.ticks("root.ticks"), 6, false, true, true));
                        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
                        target.hurtMarked = true;
                        ThreadArts.hit(level, player, target, def.num("coefficient"), null);
                        ThreadArts.sendEvent(level, ThreadArts.FX_SNARE, target.getId(), target.position(), look, 0.0F);
                        ThreadVfx.cutSound(level, player);
                        return;
                    }
                }
                if (last) {
                    alive[0] = false;
                }
            });
        }
    }
}
