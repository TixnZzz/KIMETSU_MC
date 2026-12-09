package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.client.WaterRibbonRenderer;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Draws VFX locally. Particle spread copies what the client does with a
 * server particle packet (gaussian offset x dx, gaussian velocity x speed), so
 * the look matches the old server path.
 */
public final class ClientVfxSink implements VfxSink {

    private final RandomSource random;

    public ClientVfxSink(long seed) {
        this.random = RandomSource.create(seed);
    }

    @Override
    public void ribbon(WaterRibbonPayload payload, Vec3 anchor) {
        WaterRibbonRenderer.add(payload);
    }

    @Override
    public void particles(ParticleOptions type, double x, double y, double z,
                          int count, double dx, double dy, double dz, double speed) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (count == 0) {
            level.addParticle(type, x, y, z, speed * dx, speed * dy, speed * dz);
            return;
        }
        for (int i = 0; i < count; i++) {
            level.addParticle(type,
                    x + random.nextGaussian() * dx,
                    y + random.nextGaussian() * dy,
                    z + random.nextGaussian() * dz,
                    random.nextGaussian() * speed,
                    random.nextGaussian() * speed,
                    random.nextGaussian() * speed);
        }
    }
}
