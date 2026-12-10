package com.kimetsu.eternalnight.client.screenfx;

import com.kimetsu.eternalnight.client.glow.GfxConfig;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

import java.util.OptionalInt;

/**
 * One full-screen overlay pass after the glow composite (END_MAIN): breath vignette,
 * hit flash with chromatic split, time-of-day grading (Overworld) and sun/moon bloom (Mid/High).
 * Output is premultiplied and blended ONE, ONE_MINUS_SRC_ALPHA onto the main target, so the
 * frame is read only through blending (no copy) except during a hit flash.
 * Particles, clouds and weather draw after END_MAIN and are not affected.
 */
public final class ScreenFx {

    private static final String NS = "kimetsu-eternal-night";
    private static final int UBO_SIZE = 5 * 16;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(NS, "pipeline/screenfx"))
            .withVertexShader(ResourceLocation.fromNamespaceAndPath(NS, "core/screenfx"))
            .withFragmentShader(ResourceLocation.fromNamespaceAndPath(NS, "core/screenfx"))
            .withSampler("DepthSampler")
            .withSampler("SceneSampler")
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("ScreenFxData", UniformType.UNIFORM_BUFFER)
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withColorWrite(true, false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))
            .build();

    private static int vignetteRgb = 0xFFFFFF;
    private static long vignetteHoldUntil;
    private static float vignette, flash;
    private static long lastNanos;
    private static GpuBuffer ubo;
    private static TextureTarget sceneCopy;

    private ScreenFx() {
    }

    /** Darken and tint the screen edges toward {@code rgb} for {@code ticks} (eases in 0.3 s, out 0.6 s). */
    public static void vignette(int rgb, int ticks) {
        vignetteRgb = rgb;
        vignetteHoldUntil = Math.max(vignetteHoldUntil, System.nanoTime() + ticks * 50_000_000L);
    }

    /** Short white-ish flash with a light chromatic split, 0..1. Lasts ~3 frames. */
    public static void hitFlash(float strength) {
        flash = Math.max(flash, Math.min(1f, strength));
    }

    public static void register() {
        ResourceLocation phase = ResourceLocation.fromNamespaceAndPath(NS, "screenfx");
        ResourceLocation glowPhase = ResourceLocation.fromNamespaceAndPath(NS, "glow_composite");
        WorldRenderEvents.END_MAIN.addPhaseOrdering(Event.DEFAULT_PHASE, phase);
        WorldRenderEvents.END_MAIN.addPhaseOrdering(glowPhase, phase);
        WorldRenderEvents.END_MAIN.register(phase, context -> render());
    }

    private static void render() {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !GfxConfig.active()) {
            flash = 0f;
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        pollSkillLights(mc, mc.player != null ? mc.player.position() : camera.getPosition(), pt); // from the player: works in third person

        // Vignette: linear ramp toward the target, smoothstep on output.
        float target = now < vignetteHoldUntil ? 1f : 0f;
        vignette = target > vignette ? Math.min(1f, vignette + dt / 0.3f) : Math.max(0f, vignette - dt / 0.6f);
        float vig = vignette * vignette * (3f - 2f * vignette);
        float fl = flash;
        flash = Math.max(0f, flash - 0.4f); // per frame: 1 -> 0.6 -> 0.2 -> 0

        // Grading and bloom from the sun direction (sky: Ry(-90°) * Rx(sunAngle) * up), Overworld only.
        float gr = 0f, gg = 0f, gb = 0f, ga = 0f, bloom = 0f;
        float sr = 0f, sg = 0f, sb = 0f;
        Vector3f view = new Vector3f();
        if (mc.level.dimension() == Level.OVERWORLD) {
            Vector3f sun = new Quaternionf().rotationY((float) (-Math.PI / 2)).rotateX(mc.level.getSunAngle(pt))
                    .transform(new Vector3f(0f, 1f, 0f));
            float y = sun.y;
            float dusk = 1f - smooth(0.05f, 0.35f, Math.abs(y + 0.05f)); // horizon band
            float night = smooth(-0.05f, -0.3f, y);
            // Premultiplied overlays: warm orange at dawn/dusk, cool moonlight blue at night, none at noon.
            float aDusk = 0.07f * dusk, aNight = 0.10f * night;
            gr = 1.0f * aDusk + 0.10f * aNight;
            gg = 0.55f * aDusk + 0.18f * aNight;
            gb = 0.25f * aDusk + 0.40f * aNight;
            ga = aDusk + aNight;

            if (GfxConfig.quality() != GfxConfig.Quality.LOW) {
                float clear = 1f - mc.level.getRainLevel(pt);
                boolean isSun = y >= 0f;
                Vector3f dir = isSun ? sun : sun.negate();
                float up = smooth(-0.05f, 0.1f, dir.y);
                if (isSun) {
                    float noon = smooth(0f, 0.4f, y);
                    sr = 1f;
                    sg = 0.6f + 0.3f * noon;
                    sb = 0.3f + 0.4f * noon;
                    bloom = 0.35f * up * clear;
                } else {
                    sr = 0.55f;
                    sg = 0.65f;
                    sb = 0.9f;
                    bloom = 0.15f * up * clear;
                }
                // View is rotation(conj(camera rotation)), same as GameRenderer.
                new Quaternionf(camera.rotation()).conjugate().transform(dir, view);
            }
        }

        if (vig < 0.002f && fl <= 0f && ga < 0.003f && bloom < 0.01f) {
            return;
        }

        RenderTarget main = mc.getMainRenderTarget();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        if (ubo == null) {
            ubo = RenderSystem.getDevice().createBuffer(() -> "kimetsu screenfx UBO",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UBO_SIZE);
        }
        // shortcut: SceneSampler gets the depth view until the first flash allocates the copy; the shader never reads it then.
        GpuTextureView scene = main.getDepthTextureView();
        if (fl > 0f) {
            if (sceneCopy == null) {
                sceneCopy = new TextureTarget("kimetsu screenfx scene", main.width, main.height, false);
            } else if (sceneCopy.width != main.width || sceneCopy.height != main.height) {
                sceneCopy.resize(main.width, main.height);
            }
            encoder.copyTextureToTexture(main.getColorTexture(), sceneCopy.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);
            scene = sceneCopy.getColorTextureView();
        } else if (sceneCopy != null) {
            scene = sceneCopy.getColorTextureView();
        }

        int r = (vignetteRgb >> 16) & 0xFF, g = (vignetteRgb >> 8) & 0xFF, b = vignetteRgb & 0xFF;
        float aspect = (float) main.width / Math.max(1, main.height);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            encoder.writeToBuffer(ubo.slice(), Std140Builder.onStack(stack, UBO_SIZE)
                    .putVec4(view.x, view.y, view.z, bloom)
                    .putVec4(sr, sg, sb, aspect)
                    .putVec4(gr, gg, gb, ga)
                    .putVec4(r / 255f, g / 255f, b / 255f, vig)
                    .putVec4(fl, 0.006f * fl, 0f, 0f)
                    .get());
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "kimetsu screenfx", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindSampler("DepthSampler", main.getDepthTextureView());
            pass.bindSampler("SceneSampler", scene);
            // Still the level's perspective during END_MAIN (see ColoredLightPass).
            pass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
            pass.setUniform("ScreenFxData", ubo);
            pass.draw(0, 3);
        }
    }

    /** Skill lights within 4 blocks of the player keep the vignette on, in the strongest light's colour. */
    private static void pollSkillLights(Minecraft mc, Vec3 cam, float pt) {
        if (SkillLights.isEmpty()) return;
        float best = 0.05f;
        int rgb = -1;
        for (SkillLights.Light l : SkillLights.pick(cam, 4)) {
            if (l.pos.distanceToSqr(cam) > 16.0) break; // nearest first
            float s = l.strength(pt) / l.intensity;
            if (s > best) {
                best = s;
                rgb = l.rgb;
            }
        }
        if (rgb != -1) vignette(rgb, 2);
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.clamp((x - e0) / (e1 - e0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
