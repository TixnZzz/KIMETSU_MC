package com.kimetsu.eternalnight.client.particle;

import com.kimetsu.eternalnight.particle.ModParticles;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Client renderers for the Water Breathing particle set.
 *
 * <p>Each renderer animates size, opacity and roll so a few textured quads read
 * as flowing water instead of static sprites.</p>
 */
public final class WaterParticles {

    private WaterParticles() {
    }

    public static void register() {
        ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
        registry.register(ModParticles.WATER_ARC, WaterArcParticle.Provider::new);
        registry.register(ModParticles.WATER_SLASH, WaterSlashParticle.Provider::new);
        registry.register(ModParticles.WATER_RIPPLE, WaterRippleParticle.Provider::new);
        registry.register(ModParticles.WATER_MIST, WaterMistParticle.Provider::new);
        registry.register(ModParticles.WATER_DROPLET, WaterDropletParticle.Provider::new);
        registry.register(ModParticles.WATER_GLOW, WaterGlowParticle.Provider::new);
        registry.register(ModParticles.WATER_SPARK, WaterSparkParticle.Provider::new);
        registry.register(ModParticles.WATER_BODY, WaterBodyParticle.Provider::new);
        registry.register(ModParticles.WATER_FOAM, WaterFoamParticle.Provider::new);
        registry.register(ModParticles.WATER_CURL, WaterCurlParticle.Provider::new);
        registry.register(ModParticles.WATER_BUBBLE, WaterBubbleParticle.Provider::new);
        registry.register(ModParticles.WATER_STREAK, WaterStreakParticle.Provider::new);
    }

    private static float fade(float progress, float power) {
        float remain = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        return (float) Math.pow(remain, power);
    }

    // -------------------------------------------------------------------------
    // Thick water body
    // -------------------------------------------------------------------------
    public static class WaterBodyParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;
        private final float spin;

        protected WaterBodyParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 13 + this.random.nextInt(9);
            this.startSize = 0.62F + this.random.nextFloat() * 0.40F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.spin = (this.random.nextFloat() - 0.5F) * 1.1F;
            this.rCol = 0.72F;
            this.gCol = 0.93F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.93D;
            this.yd *= 0.93D;
            this.zd *= 0.93D;

            float progress = (float) this.age / (float) this.lifetime;
            float appear = Mth.clamp(this.age / 2.0F, 0.0F, 1.0F);

            this.alpha = 0.97F * appear * fade(progress, 1.15F);
            this.quadSize = this.startSize * (0.95F + 0.22F * progress);
            this.oRoll = this.roll;
            this.roll += this.spin;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterBodyParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // White foam crest
    // -------------------------------------------------------------------------
    public static class WaterFoamParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterFoamParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 7 + this.random.nextInt(7);
            this.startSize = 0.75F + this.random.nextFloat() * 0.55F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd + 0.006D, this.zd);
            this.xd *= 0.88D;
            this.yd *= 0.90D;
            this.zd *= 0.88D;

            float progress = (float) this.age / (float) this.lifetime;
            float appear = Mth.clamp(this.age / 1.5F, 0.0F, 1.0F);

            this.alpha = 0.99F * appear * fade(progress, 1.8F);
            this.quadSize = this.startSize * (1.0F + 0.55F * progress);
            this.oRoll = this.roll;
            this.roll += (this.random.nextFloat() - 0.5F) * 0.6F;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterFoamParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Water curl
    // -------------------------------------------------------------------------
    public static class WaterCurlParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;
        private final float spin;

        protected WaterCurlParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 10 + this.random.nextInt(7);
            this.startSize = 1.30F + this.random.nextFloat() * 0.9F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.spin = (this.random.nextFloat() - 0.5F) * 1.6F;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.90D;
            this.yd *= 0.90D;
            this.zd *= 0.90D;

            float progress = (float) this.age / (float) this.lifetime;
            float appear = Mth.clamp(this.age / 2.0F, 0.0F, 1.0F);

            this.alpha = appear * fade(progress, 1.6F);
            this.quadSize = this.startSize * (1.0F + 0.4F * progress);
            this.oRoll = this.roll;
            this.roll += this.spin;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterCurlParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Soap bubble
    // -------------------------------------------------------------------------
    public static class WaterBubbleParticle extends SingleQuadParticle {
        private final SpriteSet sprites;

        protected WaterBubbleParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 16 + this.random.nextInt(10);
            this.quadSize = 0.26F + this.random.nextFloat() * 0.26F;
            this.rCol = 0.86F;
            this.gCol = 0.97F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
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

            if (this.age++ >= this.lifetime) {
                this.pop();
                this.remove();
                return;
            }

            this.move(this.xd, this.yd + 0.012D, this.zd);
            this.xd *= 0.95D;
            this.yd *= 0.97D;
            this.zd *= 0.95D;

            float progress = (float) this.age / (float) this.lifetime;
            float appear = Mth.clamp(this.age / 3.0F, 0.0F, 1.0F);

            this.alpha = 0.72F * appear * fade(progress, 1.1F);
            this.quadSize = this.quadSize * (1.0F + 0.012F);
            this.setSpriteFromAge(this.sprites);
        }

        private void pop() {
            this.level.addParticle(
                    ModParticles.WATER_SPARK,
                    this.x, this.y, this.z,
                    0.0D, 0.02D, 0.0D
            );

            if (this.random.nextBoolean()) {
                this.level.addParticle(
                        ModParticles.WATER_FOAM,
                        this.x, this.y, this.z,
                        0.0D, 0.01D, 0.0D
                );
            }
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterBubbleParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Anime speed-line sash
    // -------------------------------------------------------------------------
    public static class WaterStreakParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterStreakParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 6 + this.random.nextInt(5);
            this.startSize = 0.55F + this.random.nextFloat() * 0.40F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 0.92F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.84D;
            this.yd *= 0.84D;
            this.zd *= 0.84D;

            float progress = (float) this.age / (float) this.lifetime;

            // Snaps on, then stretches and vanishes: reads as a flash of light.
            float appear = Mth.clamp(this.age / 1.0F, 0.0F, 1.0F);
            this.alpha = 0.95F * appear * fade(progress, 1.6F);
            this.quadSize = this.startSize * (1.0F + 1.1F * progress);
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterStreakParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Crescent ribbon
    // -------------------------------------------------------------------------
    public static class WaterArcParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;
        private final float spin;

        protected WaterArcParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 10 + this.random.nextInt(5);
            this.startSize = 0.85F + this.random.nextFloat() * 0.35F;
            this.quadSize = this.startSize;
            this.spin = (this.random.nextFloat() - 0.5F) * 3.0F;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.86D;
            this.yd *= 0.86D;
            this.zd *= 0.86D;

            float progress = (float) this.age / (float) this.lifetime;

            // Flash in over two frames, then stretch and fade.
            float appear = Mth.clamp(this.age / 1.5F, 0.0F, 1.0F);
            this.alpha = 0.92F * appear * fade(progress, 1.0F);
            this.quadSize = this.startSize * (0.9F + 0.75F * progress);
            this.oRoll = this.roll;
            this.roll += this.spin;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterArcParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Bright blade streak
    // -------------------------------------------------------------------------
    public static class WaterSlashParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterSlashParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 5 + this.random.nextInt(4);
            this.startSize = 1.1F + this.random.nextFloat() * 0.7F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 0.92F;
            this.gCol = 0.99F;
            this.bCol = 1.0F;
            this.alpha = 0.95F;
            this.hasPhysics = false;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.82D;
            this.yd *= 0.82D;
            this.zd *= 0.82D;

            float progress = (float) this.age / (float) this.lifetime;
            this.alpha = 0.95F * fade(progress, 1.0F);
            this.quadSize = this.startSize * (1.0F + 0.9F * progress);
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterSlashParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Ground ring
    // -------------------------------------------------------------------------
    public static class WaterRippleParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterRippleParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 16 + this.random.nextInt(6);
            this.startSize = 0.5F + this.random.nextFloat() * 0.45F;
            this.quadSize = this.startSize;
            this.xd = 0.0D;
            this.yd = 0.0D;
            this.zd = 0.0D;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public FacingCameraMode getFacingCameraMode() {
            return (quaternion, camera, partialTick) ->
                    quaternion.setAngleAxis((float) (Math.PI / 2.0D), 1.0F, 0.0F, 0.0F);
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            float progress = (float) this.age / (float) this.lifetime;
            this.quadSize = this.startSize * (1.0F + 4.2F * progress);
            this.alpha = 0.85F * fade(progress, 1.0F);
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterRippleParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Mist
    // -------------------------------------------------------------------------
    public static class WaterMistParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterMistParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 26 + this.random.nextInt(14);
            this.startSize = 0.55F + this.random.nextFloat() * 0.5F;
            this.quadSize = this.startSize;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 0.78F;
            this.gCol = 0.93F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96D;
            this.yd = this.yd * 0.96D + 0.002D;
            this.zd *= 0.96D;

            float progress = (float) this.age / (float) this.lifetime;
            float appear = Mth.clamp(this.age / 4.0F, 0.0F, 1.0F);
            this.alpha = 0.38F * appear * fade(progress, 1.0F);
            this.quadSize = this.startSize * (1.0F + 1.7F * progress);
            this.oRoll = this.roll;
            this.roll += 0.22F;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterMistParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Droplet
    // -------------------------------------------------------------------------
    public static class WaterDropletParticle extends SingleQuadParticle {
        private final SpriteSet sprites;

        protected WaterDropletParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 18 + this.random.nextInt(10);
            this.quadSize = 0.16F + this.random.nextFloat() * 0.1F;
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.gravity = 0.045F;
            this.hasPhysics = true;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.yd -= this.gravity;
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.94D;
            this.zd *= 0.94D;

            if (this.onGround) {
                this.splash();
                this.remove();
                return;
            }

            float progress = (float) this.age / (float) this.lifetime;
            this.alpha = 0.92F * fade(progress, 1.0F);
            this.setSpriteFromAge(this.sprites);
        }

        private void splash() {
            this.level.addParticle(
                    ParticleTypes.SPLASH,
                    this.x, this.y + 0.02D, this.z,
                    0.0D, 0.02D, 0.0D
            );

            if (this.random.nextInt(3) == 0) {
                this.level.addParticle(
                        ModParticles.WATER_RIPPLE,
                        this.x, this.y + 0.02D, this.z,
                        0.35D, 0.0D, 0.0D
                );
            }
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterDropletParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Glow
    // -------------------------------------------------------------------------
    public static class WaterGlowParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        protected WaterGlowParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 8 + this.random.nextInt(7);
            this.startSize = 0.4F + this.random.nextFloat() * 0.35F;
            this.quadSize = this.startSize;
            this.rCol = 0.8F;
            this.gCol = 0.95F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.hasPhysics = false;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.9D;
            this.yd = this.yd * 0.9D + 0.004D;
            this.zd *= 0.9D;

            float progress = (float) this.age / (float) this.lifetime;
            this.alpha = 0.95F * fade(progress, 1.0F);
            this.quadSize = this.startSize * (1.0F - 0.55F * progress);
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterGlowParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Sparkle
    // -------------------------------------------------------------------------
    public static class WaterSparkParticle extends SingleQuadParticle {
        private final SpriteSet sprites;

        protected WaterSparkParticle(
                ClientLevel level,
                double x, double y, double z,
                double vx, double vy, double vz,
                SpriteSet sprites
        ) {
            super(level, x, y, z, vx, vy, vz, sprites.first());
            this.sprites = sprites;
            this.lifetime = 7 + this.random.nextInt(5);
            this.quadSize = 0.16F + this.random.nextFloat() * 0.12F;
            this.roll = this.random.nextFloat() * 360.0F;
            this.oRoll = this.roll;
            this.rCol = 0.95F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
            this.alpha = 0.0F;
            this.gravity = 0.03F;
            this.hasPhysics = false;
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

            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }

            this.yd -= this.gravity;
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.9D;
            this.zd *= 0.9D;

            float progress = (float) this.age / (float) this.lifetime;
            this.alpha = fade(progress, 1.0F);
            this.quadSize = this.quadSize * 0.96F;
            this.oRoll = this.roll;
            this.roll += 5.0F;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(
                    SimpleParticleType type,
                    ClientLevel level,
                    double x, double y, double z,
                    double vx, double vy, double vz,
                    RandomSource random
            ) {
                return new WaterSparkParticle(level, x, y, z, vx, vy, vz, this.sprites);
            }
        }
    }
}
