package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Old path: every shape becomes a packet to players near it. */
public record ServerVfxSink(ServerLevel level) implements VfxSink {

    @Override
    public void ribbon(WaterRibbonPayload payload, Vec3 anchor) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(anchor) <= WaterVfx.RIBBON_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    @Override
    public void particles(ParticleOptions type, double x, double y, double z,
                          int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(type, x, y, z, count, dx, dy, dz, speed);
    }
}
