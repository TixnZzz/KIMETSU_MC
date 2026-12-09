package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Thread 9, Thread Whip (alternating hands): three lashes of thread, left
 * hand, right hand, then both hands crossing, every {@code lash.interval_ticks}.
 * Each lash is a horizontal arc in front (re-reads facing). Close-range combo.
 * Numbers: {@code thread/thread_whip.json}.
 */
public final class ThreadWhip {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("thread_whip");

    private ThreadWhip() {
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        ThreadArts.sendFx(level, player, def.form(), player.position(), HitShape.horizontalLook(player));
        int count = def.ticks("lash.count");
        for (int i = 0; i < count; i++) {
            final boolean last = i == count - 1;
            Runnable lash = () -> {
                ThreadVfx.castSound(level, player);
                boolean any = false;
                for (LivingEntity target : HitShape.arc(level, player, def.num("lash.radius"), def.num("lash.angle"))) {
                    double kb = def.num("knockback") * (last ? 2.0D : 1.0D);
                    ThreadArts.hit(level, player, target, def.num("coefficient") * (last ? 1.3D : 1.0D),
                            ThreadArts.away(player, target).scale(kb).add(0.0D, last ? 0.25D : 0.08D, 0.0D));
                    any = true;
                }
                if (any) {
                    ThreadVfx.cutSound(level, player);
                }
            };
            if (i == 0) {
                lash.run();
            } else {
                ThreadArts.later(level, player, i * def.ticks("lash.interval_ticks"), lash);
            }
        }
    }
}
