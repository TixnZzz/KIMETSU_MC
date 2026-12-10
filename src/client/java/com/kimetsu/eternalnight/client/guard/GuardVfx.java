package com.kimetsu.eternalnight.client.guard;

import com.kimetsu.eternalnight.guard.GuardFxPayload;
import com.kimetsu.eternalnight.guard.GuardStatePayload;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Block and perfect-block VFX, built on the client from one
 * {@link GuardFxPayload}. Style: docs/art/VFX_STYLE_GUIDE.md section 8 (Guard).
 *
 * <ul>
 *   <li>Block (sword): small hot sparks, 2-cube streaks, a tiny flash cube.</li>
 *   <li>Block (fist): heavier dull chips, slower, short flash.</li>
 *   <li>Perfect: white core cube that pops big, a 4-arm pixel star facing the
 *       attacker, an expanding ring of cubes, fast sparks, vanilla CRIT.</li>
 * </ul>
 * Every piece is a real cube (opaque cutout) with an additive glow twin, so
 * the core burns and the scene never gets darker.
 */
public final class GuardVfx {

    private static final ResourceLocation VOXEL = ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/water_voxel.png");
    private static final RenderType SOLID = RenderType.entityCutoutNoCull(VOXEL);
    private static final RenderType GLOW = RenderType.energySwirl(VOXEL, 0.0F, 0.0F);

    // Guard palettes: core, light, mid, dark, outline.
    static final int[] SPARK = {0xFFFFFF, 0xFFF1B8, 0xFFC23C, 0xE07A10, 0x3A1E04};
    static final int[] CHIP = {0xFFFFFF, 0xF4EFE6, 0xD6CBB8, 0xA89478, 0x241A12};
    static final int[] PERFECT = {0xFFFFFF, 0xFFF8D6, 0xFFE066, 0xFFB020, 0x3A2400};

    private static final int MAX_CUBES = 420;
    private static final float GRAVITY = 10.0F;

    private static final class Bit {
        Vec3 pos;
        Vec3 vel;
        long born;
        float life;
        float size;
        float grow;      // size multiplier at end of life
        int rgb;
        boolean glow;    // additive twin
        boolean solid = true;
        float gravity = GRAVITY;
        boolean streak;  // second smaller cube trailing along the velocity
    }

    private static final List<Bit> BITS = new ArrayList<>();
    private static final Matrix4f MATRIX = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;

    private GuardVfx() {
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (BITS.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft client = Minecraft.getInstance();
            if (consumers == null || client.level == null) {
                return;
            }
            camera = client.gameRenderer.getMainCamera().getPosition();
            MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
            long now = Util.getMillis();
            VertexConsumer solid = consumers.getBuffer(SOLID);
            int drawn = 0;
            Iterator<Bit> it = BITS.iterator();
            while (it.hasNext()) {
                Bit b = it.next();
                float t = (now - b.born) / 1000.0F;
                if (t >= b.life) {
                    it.remove();
                    continue;
                }
                if (!b.solid || drawn >= MAX_CUBES) {
                    continue;
                }
                Vec3 p = at(b, t);
                float s = size(b, t);
                cube(solid, p, s, b.rgb, 1.0F);
                drawn++;
                if (b.streak) {
                    Vec3 back = b.vel.add(0, -b.gravity * t, 0).normalize().scale(-s * 1.1F);
                    cube(solid, p.add(back), s * 0.7F, b.rgb, 1.0F);
                    drawn++;
                }
            }
            VertexConsumer glow = consumers.getBuffer(GLOW);
            for (Bit b : BITS) {
                if (!b.glow) {
                    continue;
                }
                float t = (now - b.born) / 1000.0F;
                if (t < 0.0F || t >= b.life) {
                    continue;
                }
                float fade = 1.0F - t / b.life;
                Vec3 at = at(b, t);
                // Third-person lens fade (see CameraFade).
                fade *= com.kimetsu.eternalnight.client.camera.CameraFade.alphaAt(at);
                cube(glow, at, size(b, t) * (b.solid ? 1.7F : 1.0F), b.rgb, fade * 0.8F);
            }
        });
    }

    private static Vec3 at(Bit b, float t) {
        return b.pos.add(b.vel.x * t, b.vel.y * t - 0.5F * b.gravity * t * t, b.vel.z * t);
    }

    private static float size(Bit b, float t) {
        float k = t / b.life;
        return b.size * (1.0F + (b.grow - 1.0F) * k);
    }

    // ------------------------------------------------------------------ spawn

    /**
     * Builds the effect for one event.
     *
     * @param firstPerson the local defender in first person: effect pulled
     *                    in front of the eyes and made smaller so it reads
     *                    without filling the screen
     */
    public static void spawn(GuardFxPayload fx, boolean firstPerson) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        RandomSource r = RandomSource.create(fx.seed());
        Vec3 dir = new Vec3(fx.dirX(), 0.0D, fx.dirZ());
        dir = dir.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        Vec3 at = new Vec3(fx.x(), fx.y(), fx.z());
        float scale = 1.0F;
        if (firstPerson && mc.player != null) {
            Vec3 eye = mc.player.getEyePosition();
            Vec3 look = mc.player.getViewVector(1.0F);
            at = eye.add(look.scale(1.25D)).add(0.0D, -0.15D, 0.0D);
            scale = 0.6F;
        }
        long now = Util.getMillis();
        boolean perfect = fx.kind() == GuardFxPayload.PERFECT;
        boolean sword = fx.stance() == GuardStatePayload.SWORD;
        if (perfect) {
            perfect(r, now, at, dir, side, scale);
            for (int i = 0; i < 8; i++) {
                mc.level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z,
                        dir.x * 0.4 + (r.nextFloat() - 0.5F) * 0.8F, r.nextFloat() * 0.5F,
                        dir.z * 0.4 + (r.nextFloat() - 0.5F) * 0.8F);
            }
        } else if (sword) {
            sparks(r, now, at, dir, side, scale, SPARK, 12, 2.0F, 5.0F, 0.05F, 0.09F);
            flash(now, at, 0.2F * scale, SPARK[1], 0.07F);
        } else {
            chips(r, now, at, dir, side, scale);
            flash(now, at, 0.16F * scale, CHIP[0], 0.06F);
        }
        while (BITS.size() > MAX_CUBES) {
            BITS.remove(0);
        }
    }

    private static void sparks(RandomSource r, long now, Vec3 at, Vec3 dir, Vec3 side, float scale, int[] pal,
                               int count, float minSpeed, float maxSpeed, float minSize, float maxSize) {
        for (int i = 0; i < count; i++) {
            Bit b = new Bit();
            b.pos = at;
            float speed = (minSpeed + r.nextFloat() * (maxSpeed - minSpeed)) * scale;
            b.vel = dir.scale(speed * 0.8F)
                    .add(side.scale((r.nextFloat() - 0.5F) * 2.0F * speed * 0.7F))
                    .add(0.0D, (0.3F + r.nextFloat()) * speed * 0.6F, 0.0D);
            b.born = now;
            b.life = 0.22F + r.nextFloat() * 0.25F;
            b.size = (minSize + r.nextFloat() * (maxSize - minSize)) * scale;
            b.grow = 0.3F;
            b.rgb = pick(r, pal);
            b.glow = b.rgb == pal[0] || b.rgb == pal[1];
            b.streak = true;
            b.gravity = GRAVITY * scale;
            BITS.add(b);
        }
    }

    private static void chips(RandomSource r, long now, Vec3 at, Vec3 dir, Vec3 side, float scale) {
        for (int i = 0; i < 9; i++) {
            Bit b = new Bit();
            b.pos = at;
            float speed = (1.0F + r.nextFloat() * 1.6F) * scale;
            b.vel = dir.scale(speed * 0.6F)
                    .add(side.scale((r.nextFloat() - 0.5F) * 2.0F * speed))
                    .add(0.0D, r.nextFloat() * speed, 0.0D);
            b.born = now;
            b.life = 0.3F + r.nextFloat() * 0.2F;
            b.size = (0.07F + r.nextFloat() * 0.05F) * scale;
            b.grow = 0.4F;
            b.rgb = pick(r, CHIP);
            b.glow = false;
            b.gravity = 12.0F * scale;
            BITS.add(b);
        }
    }

    private static void flash(long now, Vec3 at, float size, int rgb, float life) {
        Bit b = new Bit();
        b.pos = at;
        b.vel = Vec3.ZERO;
        b.born = now;
        b.life = life;
        b.size = size;
        b.grow = 1.4F;
        b.rgb = rgb;
        b.glow = true;
        b.solid = false;
        b.gravity = 0.0F;
        BITS.add(b);
    }

    private static void perfect(RandomSource r, long now, Vec3 at, Vec3 dir, Vec3 side, float scale) {
        // 1. White core: pops big, burns (opaque + additive twin).
        Bit core = new Bit();
        core.pos = at;
        core.vel = Vec3.ZERO;
        core.born = now;
        core.life = 0.16F;
        core.size = 0.22F * scale;
        core.grow = 1.9F;
        core.rgb = PERFECT[0];
        core.glow = true;
        core.gravity = 0.0F;
        BITS.add(core);
        flash(now, at, 0.45F * scale, PERFECT[2], 0.12F);

        // 2. Pixel star: 4 arms in the plane facing the attacker (up, down, left, right).
        Vec3 up = new Vec3(0, 1, 0);
        Vec3[] arms = {up, up.scale(-1), side, side.scale(-1)};
        for (Vec3 arm : arms) {
            for (int k = 1; k <= 5; k++) {
                Bit b = new Bit();
                b.pos = at.add(arm.scale(0.14F * k * scale));
                b.vel = arm.scale(0.6F * scale);
                b.born = now;
                b.life = 0.24F - k * 0.02F;
                b.size = (0.16F - k * 0.022F) * scale;
                b.grow = 0.2F;
                b.rgb = k <= 2 ? PERFECT[0] : k <= 4 ? PERFECT[1] : PERFECT[2];
                b.glow = true;
                b.gravity = 0.0F;
                BITS.add(b);
            }
        }

        // 3. Ring of cubes in the same plane, racing outward.
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n;
            Vec3 out = up.scale(Math.sin(a)).add(side.scale(Math.cos(a)));
            Bit b = new Bit();
            b.pos = at.add(out.scale(0.2F * scale));
            b.vel = out.scale(4.5F * scale).add(dir.scale(0.6F * scale));
            b.born = now;
            b.life = 0.3F;
            b.size = 0.1F * scale;
            b.grow = 0.25F;
            b.rgb = i % 4 == 0 ? PERFECT[4] : i % 2 == 0 ? PERFECT[3] : PERFECT[2];
            b.glow = b.rgb != PERFECT[4];
            b.gravity = 0.0F;
            BITS.add(b);
        }

        // 4. Fast hot sparks.
        sparks(r, now, at, dir, side, scale, PERFECT, 20, 3.5F, 8.0F, 0.05F, 0.1F);
    }

    private static int pick(RandomSource r, int[] pal) {
        float f = r.nextFloat();
        return f < 0.3F ? pal[0] : f < 0.6F ? pal[1] : f < 0.88F ? pal[2] : pal[3];
    }

    public static void clear() {
        BITS.clear();
    }

    // ------------------------------------------------------------------ cubes

    /** Axis-aligned cube, faces towards the camera only, full bright, flat shade. */
    private static void cube(VertexConsumer buf, Vec3 c, float size, int rgb, float alpha) {
        if (size < 0.005F) {
            return;
        }
        float h = size * 0.5F;
        float red = ((rgb >> 16) & 0xFF) / 255.0F * alpha;
        float green = ((rgb >> 8) & 0xFF) / 255.0F * alpha;
        float blue = (rgb & 0xFF) / 255.0F * alpha;
        double x0 = c.x - h, x1 = c.x + h, y0 = c.y - h, y1 = c.y + h, z0 = c.z - h, z1 = c.z + h;
        if (camera.x > x1) face(buf, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, red * 0.85F, green * 0.85F, blue * 0.85F);
        if (camera.x < x0) face(buf, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, red * 0.85F, green * 0.85F, blue * 0.85F);
        if (camera.y > y1) face(buf, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, red, green, blue);
        if (camera.y < y0) face(buf, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, red * 0.65F, green * 0.65F, blue * 0.65F);
        if (camera.z > z1) face(buf, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, red * 0.75F, green * 0.75F, blue * 0.75F);
        if (camera.z < z0) face(buf, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, red * 0.75F, green * 0.75F, blue * 0.75F);
    }

    private static void face(VertexConsumer buf,
                             double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz,
                             float r, float g, float b) {
        // Wind towards the camera: the no-cull pipeline darkens back faces (VFX guide, lighting trick).
        double ux = bx - ax, uy = by - ay, uz = bz - az;
        double vx = cx - ax, vy = cy - ay, vz = cz - az;
        double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        boolean front = nx * (camera.x - ax) + ny * (camera.y - ay) + nz * (camera.z - az) >= 0.0D;
        if (front) {
            vertex(buf, ax, ay, az, 0, 0, r, g, b);
            vertex(buf, bx, by, bz, 0, 1, r, g, b);
            vertex(buf, cx, cy, cz, 1, 1, r, g, b);
            vertex(buf, dx, dy, dz, 1, 0, r, g, b);
        } else {
            vertex(buf, ax, ay, az, 0, 0, r, g, b);
            vertex(buf, dx, dy, dz, 1, 0, r, g, b);
            vertex(buf, cx, cy, cz, 1, 1, r, g, b);
            vertex(buf, bx, by, bz, 0, 1, r, g, b);
        }
    }

    private static void vertex(VertexConsumer buf, double x, double y, double z, float u, float v,
                               float r, float g, float b) {
        buf.addVertex(MATRIX, (float) x, (float) y, (float) z)
                .setColor(r, g, b, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
