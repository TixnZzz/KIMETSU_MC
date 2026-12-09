package com.kimetsu.eternalnight.client.particle;

import com.kimetsu.eternalnight.particle.ModParticles;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Thread (Rui) particle set, Silk / Blood palette, full bright, translucent:
 * <ul>
 *   <li>{@code thread_snip}: a snapped thread end that curls up (4 frames), 6-10 ticks</li>
 *   <li>{@code silk_fleck}: tiny white cross spark, 6-9 ticks</li>
 *   <li>{@code blood_bead}: red bead that falls, 14-20 ticks</li>
 * </ul>
 */
public final class ThreadParticles {

    private ThreadParticles() {
    }

    public static void register() {
        ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
        registry.register(ModParticles.THREAD_SNIP, sprites -> new Factory(sprites, Kind.SNIP));
        registry.register(ModParticles.SILK_FLECK, sprites -> new Factory(sprites, Kind.FLECK));
        registry.register(ModParticles.BLOOD_BEAD, sprites -> new Factory(sprites, Kind.BEAD));
    }

    private enum Kind { SNIP, FLECK, BEAD }

    private static final class ThreadParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final Kind kind;
        private final float startSize;
        private final float spin;

        ThreadParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                       SpriteSet sprites, Kind kind) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.kind = kind;
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 1.0F;
            switch (kind) {
                case SNIP -> {
                    this.lifetime = 6 + this.random.nextInt(5);
                    this.startSize = 0.28F + this.random.nextFloat() * 0.18F;
                }
                case FLECK -> {
                    this.lifetime = 6 + this.random.nextInt(4);
                    this.startSize = 0.14F + this.random.nextFloat() * 0.08F;
                }
                default -> {
                    this.lifetime = 14 + this.random.nextInt(7);
                    this.startSize = 0.13F + this.random.nextFloat() * 0.08F;
                }
            }
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.spin = (this.random.nextFloat() - 0.5F) * 0.6F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public int getLightColor(float partialTick) {
            return 15728880;
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.move(this.xd, this.yd, this.zd);
            float progress = (float) this.age / (float) this.lifetime;
            switch (kind) {
                case SNIP -> {
                    // Flies out, slows, curls (frames) and sinks.
                    this.xd *= 0.82D;
                    this.yd = this.yd * 0.82D - 0.012D;
                    this.zd *= 0.82D;
                    this.roll += this.spin;
                    this.quadSize = this.startSize * (1.0F - 0.35F * progress);
                }
                case FLECK -> {
                    this.xd *= 0.8D;
                    this.yd *= 0.8D;
                    this.zd *= 0.8D;
                    this.quadSize = this.startSize * (1.0F - progress);
                }
                default -> {
                    this.xd *= 0.94D;
                    this.yd = this.yd * 0.94D - 0.035D;
                    this.zd *= 0.94D;
                    this.quadSize = this.startSize * (progress < 0.8F ? 1.0F : (1.0F - progress) * 5.0F);
                }
            }
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }
    }

    private record Factory(SpriteSet sprites, Kind kind) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz, RandomSource random) {
            return new ThreadParticle(level, x, y, z, vx, vy, vz, sprites, kind);
        }
    }
}
