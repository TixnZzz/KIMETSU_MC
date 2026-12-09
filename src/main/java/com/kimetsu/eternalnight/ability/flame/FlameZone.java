package com.kimetsu.eternalnight.ability.flame;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ServerVfxSink;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.particle.ModParticles;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Burning ground left by heavy Flame forms. A zone pulses every {@link #PULSE}
 * ticks: small hit (central pipeline, sets burning) on everyone the caster may
 * hit inside the radius, plus a ring of fire cubes and rising embers. No fire
 * blocks are placed (no griefing). At most {@link #MAX_PER_PLAYER} per caster.
 */
public final class FlameZone {

    static final int PULSE = 10;
    private static final int MAX_PER_PLAYER = 4;
    private static final List<Zone> ZONES = new ArrayList<>();

    private FlameZone() {
    }

    private static final class Zone {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 center;
        final double radius;
        final double coefficient;
        final int life;
        int age;

        Zone(ServerLevel level, ServerPlayer owner, Vec3 center, double radius, double coefficient, int life) {
            this.level = level;
            this.owner = owner;
            this.center = center;
            this.radius = radius;
            this.coefficient = coefficient;
            this.life = life;
        }
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FlameZone::tick);
    }

    /** Burning ground at {@code feetLevel} (ground height) for {@code ticks}. */
    public static void spawn(ServerLevel level, ServerPlayer owner, Vec3 feetLevel, double radius, double coefficient,
                             int ticks) {
        int mine = 0;
        for (Iterator<Zone> it = ZONES.iterator(); it.hasNext(); ) {
            Zone zone = it.next();
            if (zone.owner == owner && ++mine >= MAX_PER_PLAYER) {
                it.remove(); // oldest goes first
                mine--;
            }
        }
        ZONES.add(new Zone(level, owner, feetLevel, radius, coefficient, ticks));
        KimetsuSounds.at(level, null, feetLevel.x, feetLevel.y, feetLevel.z, KimetsuSounds.FLAME_IGNITE, 0.7F, 0.8F);
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Zone> it = ZONES.iterator(); it.hasNext(); ) {
            Zone zone = it.next();
            if (zone.age++ >= zone.life || zone.owner.isRemoved() || zone.owner.level() != zone.level) {
                it.remove();
                continue;
            }
            VfxSink sink = new ServerVfxSink(zone.level);
            Vec3 c = zone.center;
            if (zone.age % 5 == 1) {
                // Fire rim + tongues licking up inside.
                FlameVfx.groundRing(sink, c, zone.radius);
                double a = zone.age * 0.9D;
                for (int i = 0; i < 3; i++) {
                    double ang = a + i * 2.094D;
                    double r = zone.radius * (0.3D + 0.5D * ((zone.age + i) % 3) / 2.0D);
                    Vec3 at = c.add(Math.cos(ang) * r, 0.2D, Math.sin(ang) * r);
                    FlameVfx.embers(sink, at, 3, 0.25D);
                    zone.level.sendParticles(ModParticles.FLAME_CURL, at.x, at.y + 0.3D, at.z, 1, 0.1D, 0.2D, 0.1D, 0.02D);
                }
            }
            if (zone.age % PULSE == 0) {
                for (LivingEntity target : HitShape.sphereAt(zone.level, zone.owner, c.add(0.0D, 0.8D, 0.0D), zone.radius)) {
                    FlameForms.hit(zone.level, zone.owner, target, zone.coefficient, null, false);
                }
                if (zone.age % (PULSE * 2) == 0) {
                    KimetsuSounds.at(zone.level, null, c.x, c.y, c.z, KimetsuSounds.FLAME_CRACKLE, 0.8F, 1.0F);
                }
            }
        }
    }
}
