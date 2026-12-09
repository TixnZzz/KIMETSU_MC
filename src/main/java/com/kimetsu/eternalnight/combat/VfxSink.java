package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;

/**
 * Where VFX shapes go. The server sink sends packets (old path); the client
 * sink draws locally from a semantic event (new path, see
 * {@code docs/art/VFX_EVENT_GRAMMAR.md}). Same shape code, same look.
 */
public interface VfxSink {

    /** One ribbon or shape for {@code WaterRibbonRenderer}. */
    void ribbon(WaterRibbonPayload payload, Vec3 anchor);

    /** Same meaning as {@code ServerLevel.sendParticles}. */
    void particles(ParticleOptions type, double x, double y, double z,
                   int count, double dx, double dy, double dz, double speed);
}
