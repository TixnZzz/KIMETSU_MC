package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.particle.ModParticles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the Thread (Rui) VFX: hit feedback and sounds only. The
 * threads themselves are drawn on the client from one {@code ability_fx}
 * event ({@code client/vfx/ThreadFx}). Two layered sounds per hit, palette
 * particles only (VFX_STYLE_GUIDE).
 */
public final class ThreadVfx {

    private ThreadVfx() {
    }

    /** Threads leave the hand. */
    public static void castSound(ServerLevel level, Player player) {
        KimetsuSounds.play(level, player, KimetsuSounds.THREAD_CAST, 0.9F, 1.0F);
    }

    /** A thread bit into something. */
    public static void cutSound(ServerLevel level, Player player) {
        KimetsuSounds.play(level, player, KimetsuSounds.THREAD_CUT, 1.0F, 1.0F);
    }

    /** Hit: snapped thread ends curl away, blood beads, a crit flash. */
    public static void impact(ServerLevel level, LivingEntity target) {
        Vec3 c = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        level.sendParticles(ModParticles.THREAD_SNIP, c.x, c.y, c.z, 4, 0.2D, 0.25D, 0.2D, 0.32D);
        level.sendParticles(ModParticles.BLOOD_BEAD, c.x, c.y, c.z, 5, 0.18D, 0.2D, 0.18D, 0.22D);
        level.sendParticles(ModParticles.SILK_FLECK, c.x, c.y, c.z, 3, 0.25D, 0.3D, 0.25D, 0.05D);
        level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.25D, 0.3D, 0.25D, 0.35D);
    }

    /** Cage threads hiss out of the ground. */
    public static void cageRise(ServerLevel level, Vec3 center) {
        KimetsuSounds.at(level, center, KimetsuSounds.THREAD_CAGE_RISE, 1.0F, 1.0F);
        KimetsuSounds.at(level, center, KimetsuSounds.THREAD_HISS, 0.5F, 0.9F);
    }

    /** Cage snaps shut. */
    public static void cageCut(ServerLevel level, Vec3 center) {
        KimetsuSounds.at(level, center, KimetsuSounds.THREAD_CAGE_SNAP, 1.3F, 1.0F);
        level.sendParticles(ModParticles.THREAD_SNIP, center.x, center.y + 1.0D, center.z, 14, 1.0D, 0.6D, 1.0D, 0.35D);
        level.sendParticles(ModParticles.BLOOD_BEAD, center.x, center.y + 1.0D, center.z, 10, 0.8D, 0.5D, 0.8D, 0.2D);
    }
}
