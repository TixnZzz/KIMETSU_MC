package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Thread 1, Thread Cut: a flick of the hand fans a wide spread of cutting
 * threads out, left to right (a big fan, easy to land). A target is cut once
 * however many threads cross it. Numbers: {@code thread/thread_cut.json}.
 */
public final class ThreadCut {

    public static final String FILE = "kimetsu-eternal-night/ability/thread/thread_cut.json";

    static final String[] REQUIRED = {
            "hand.height", "line.count", "line.spread_deg", "line.length", "line.width", "line.hit_radius",
            "line.stagger_ticks", "line.grow_ticks", "line.hit_delay_ticks", "line.hold_ticks", "line.break_ticks",
            "coefficient", "knockback"
    };

    private static AbilityDefinition definition;
    private static boolean loaded;

    private ThreadCut() {
    }

    public static synchronized AbilityDefinition definition() {
        if (!loaded) {
            loaded = true;
            definition = ThreadArts.load(FILE, "Thread Cut", REQUIRED);
        }
        return definition;
    }

    // ------------------------------------------------------------------ shared geometry

    /** Direction of thread {@code i}, fanned left (i = 0) to right. */
    public static Vec3 direction(AbilityDefinition def, Vec3 look, int i) {
        int count = def.ticks("line.count");
        double spread = Math.toRadians(def.num("line.spread_deg"));
        double angle = count <= 1 ? 0.0D : -spread + 2.0D * spread * i / (count - 1.0D);
        return look.scale(Math.cos(angle)).add(ThreadArts.right(look).scale(Math.sin(angle))).normalize();
    }

    /** Ticks after the cast thread {@code i} leaves the hand (client and server). */
    public static int delay(AbilityDefinition def, int i) {
        return (int) Math.round(i * def.num("line.stagger_ticks"));
    }

    public static Vec3 start(AbilityDefinition def, Vec3 feet, Vec3 look) {
        return ThreadArts.hand(feet, look, def.num("hand.height"));
    }

    // ------------------------------------------------------------------ server

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = definition();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 feet = player.position();
        ThreadArts.sendFx(level, player, def.form(), feet, look);
        ThreadVfx.castSound(level, player);

        Vec3 start = start(def, feet, look);
        double length = def.num("line.length");
        double radius = def.num("line.hit_radius");
        int count = def.ticks("line.count");
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < count; i++) {
            Vec3 end = start.add(direction(def, look, i).scale(length));
            ThreadArts.later(level, player, delay(def, i) + def.ticks("line.hit_delay_ticks"), () -> {
                boolean any = false;
                for (LivingEntity target : crossing(level, player, start, end, radius)) {
                    if (struck.add(target.getUUID())) {
                        ThreadArts.hit(level, player, target, def.num("coefficient"),
                                ThreadArts.away(player, target).scale(def.num("knockback")).add(0.0D, 0.08D, 0.0D));
                        any = true;
                    }
                }
                if (any) {
                    ThreadVfx.cutSound(level, player);
                }
            });
        }
    }

    /** Living things whose box (grown by {@code radius}) the segment crosses. */
    static Iterable<LivingEntity> crossing(ServerLevel level, ServerPlayer player, Vec3 a, Vec3 b, double radius) {
        AABB area = new AABB(a, b).inflate(radius + 1.0D);
        java.util.List<LivingEntity> out = new java.util.ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            AABB box = target.getBoundingBox().inflate(radius);
            if (box.contains(a) || box.clip(a, b).isPresent()) {
                out.add(target);
            }
        }
        return out;
    }
}
