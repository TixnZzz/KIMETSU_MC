package com.kimetsu.eternalnight.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Big textured signatures of the Blood Demon Arts: ground sigils (Akaza's
 * Compass Needle snowflake, Doma's frost mandala ...) and standing set pieces
 * (ice Bodhisattva, shoji doors, giant eye ...). Textures from
 * {@code tools/bda/make_sigils.py}, namespace {@code kimetsu}.
 * <p>
 * Same layer rule as the strokes (VFX guide sec. 3): a cutout core at full
 * bright, plus an additive twin (energySwirl) that pops bigger on spawn and
 * carries the fade, so the scene never gets darker. Quads pop in with a small
 * overshoot, can spin, and the core drops out at 75 % of the life while the
 * glow fades.
 */
public final class SigilFx {

    /** Texture, and its width / height (standing pieces keep their shape). */
    public enum Sigil {
        COMPASS("compass_sigil", 1.0F), COMPASS_SHOCK("compass_shock", 1.0F),
        CRYO("cryo_sigil", 1.0F), CRYO_LOTUS("cryo_lotus", 1.0F), CRYO_STATUE("cryo_statue", 128.0F / 192.0F),
        SICKLE("sickle_sigil", 1.0F), SICKLE_BLADE("sickle_blade", 1.0F),
        OBI("obi_sigil", 1.0F),
        EMOTION("emotion_sigil", 1.0F),
        SPATIAL("spatial_sigil", 1.0F), SPATIAL_DOOR("spatial_door", 128.0F / 160.0F),
        BLOODFIRE("bloodfire_sigil", 1.0F),
        VECTOR("vector_sigil", 1.0F), VECTOR_ARROW("vector_arrow", 64.0F / 160.0F),
        DREAM("dream_sigil", 1.0F), DREAM_EYE("dream_eye", 160.0F / 96.0F);

        final RenderType core;
        final RenderType glow;
        final float aspect;

        Sigil(String name, float aspect) {
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/" + name + ".png");
            this.core = RenderType.entityCutoutNoCull(tex);
            this.glow = RenderType.energySwirl(tex, 0.0F, 0.0F);
            this.aspect = aspect;
        }
    }

    private static final int MAX = 48;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final class Decal {
        Sigil sigil;
        Vec3 center;
        /** null = lies on the ground; else the way a standing piece faces. */
        Vec3 facing;
        double size;
        double spin;
        double yaw;
        double rise;
        long born;
        float life;
        float lift;
    }

    private static final List<Decal> ACTIVE = new ArrayList<>();
    private static final Matrix4f MATRIX = new Matrix4f();
    private static int serial;

    private SigilFx() {
    }

    /**
     * A sigil lying on the ground.
     *
     * @param radius half its width in blocks
     * @param life   seconds
     * @param spin   radians per second (0 = still)
     */
    public static void ground(Sigil sigil, Vec3 center, double radius, float life, double spin, double yaw) {
        Decal d = new Decal();
        d.sigil = sigil;
        d.center = onTop(center);
        d.size = radius;
        d.life = life;
        d.spin = spin;
        d.yaw = yaw;
        d.lift = 0.05F + (serial++ % 6) * 0.025F; // apart enough not to z-fight at range
        add(d);
    }

    /**
     * A standing piece whose bottom edge sits at {@code base}, turned to face {@code facing}.
     *
     * @param height blocks
     * @param rise   blocks per second it floats up (0 = planted)
     */
    public static void stand(Sigil sigil, Vec3 base, Vec3 facing, double height, float life, double rise) {
        Decal d = new Decal();
        d.sigil = sigil;
        d.center = onTop(base);
        Vec3 flat = new Vec3(facing.x, 0.0D, facing.z);
        d.facing = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        d.size = height;
        d.life = life;
        d.rise = rise;
        add(d);
    }

    /**
     * Lift a ground point onto what is drawn there: a snow layer or carpet has
     * no (or a lower) collision box, so feet stand inside it and a decal at the
     * feet would be hidden under the snow.
     */
    private static Vec3 onTop(Vec3 p) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return p;
        }
        double top = p.y;
        for (int dy = 0; dy >= -1; dy--) {
            BlockPos pos = BlockPos.containing(p.x, p.y + 0.01D + dy, p.z);
            BlockState state = client.level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            VoxelShape shape = state.getShape(client.level, pos);
            if (!shape.isEmpty()) {
                top = Math.max(top, pos.getY() + shape.max(Direction.Axis.Y));
            }
        }
        return top - p.y > 1.2D ? p : new Vec3(p.x, top, p.z);
    }

    private static void add(Decal d) {
        d.born = Util.getMillis();
        if (ACTIVE.size() >= MAX) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(d);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (ACTIVE.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft client = Minecraft.getInstance();
            if (consumers == null || client.level == null) {
                ACTIVE.clear();
                return;
            }
            Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
            MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
            long now = Util.getMillis();
            Iterator<Decal> it = ACTIVE.iterator();
            while (it.hasNext()) {
                Decal d = it.next();
                float t = (now - d.born) / 1000.0F;
                if (t >= d.life) {
                    it.remove();
                    continue;
                }
                float k = t / d.life;
                // Pop: 0 -> 1.08 -> 1 in the first 0.18 s.
                double pop = t < 0.12F ? t / 0.12F * 1.08D : t < 0.18F ? 1.08D - (t - 0.12F) / 0.06F * 0.08D : 1.0D;
                double size = d.size * pop;
                float fade = k < 0.6F ? 1.0F : 1.0F - (k - 0.6F) / 0.4F;
                float flash = t < 0.25F ? 1.0F + (0.25F - t) * 2.4F : 1.0F;
                // Third-person lens fade: cutout core hidden, additive glow dimmed (see CameraFade).
                float lens = com.kimetsu.eternalnight.client.camera.CameraFade.alphaAt(d.center);
                if (k < 0.75F && lens > 0.5F) {
                    draw(consumers.getBuffer(d.sigil.core), d, t, size, 1.0F, 0.0D);
                }
                draw(consumers.getBuffer(d.sigil.glow), d, t, size * (1.04D + (flash - 1.0F) * 0.15D),
                        Math.min(1.0F, 0.75F * fade * flash) * lens, 0.012D);
            }
        });
    }

    private static void draw(VertexConsumer buf, Decal d, float t, double size, float bright, double up) {
        if (d.facing == null) {
            double a = d.yaw + d.spin * t;
            Vec3 u = new Vec3(Math.cos(a), 0.0D, Math.sin(a)).scale(size);
            Vec3 v = new Vec3(-Math.sin(a), 0.0D, Math.cos(a)).scale(size);
            Vec3 c = d.center.add(0.0D, d.lift + up, 0.0D);
            quad(buf, c.subtract(u).subtract(v), c.add(u).subtract(v), c.add(u).add(v), c.subtract(u).add(v), bright);
        } else {
            Vec3 right = new Vec3(-d.facing.z, 0.0D, d.facing.x).scale(size * d.sigil.aspect * 0.5D);
            Vec3 base = d.center.add(0.0D, d.rise * t, 0.0D);
            Vec3 top = base.add(UP.scale(size));
            // UV v=0 is the top row of the texture.
            quad(buf, top.subtract(right), top.add(right), base.add(right), base.subtract(right), bright);
        }
    }

    /** Corners in texture order: (0,0) (1,0) (1,1) (0,1). */
    private static void quad(VertexConsumer buf, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float bright) {
        vertex(buf, a, 0.0F, 0.0F, bright);
        vertex(buf, b, 1.0F, 0.0F, bright);
        vertex(buf, c, 1.0F, 1.0F, bright);
        vertex(buf, d, 0.0F, 1.0F, bright);
    }

    private static void vertex(VertexConsumer buf, Vec3 p, float u, float v, float bright) {
        buf.addVertex(MATRIX, (float) p.x, (float) p.y, (float) p.z)
                .setColor(bright, bright, bright, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
