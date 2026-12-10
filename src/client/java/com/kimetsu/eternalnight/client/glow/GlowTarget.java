package com.kimetsu.eternalnight.client.glow;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

import java.util.OptionalInt;

/**
 * In-mod glow (bloom) for VFX, no Iris needed.
 *
 * <p>During the world render, callers draw glow geometry with any RenderType through
 * {@link #SOURCE}. It lands in a 1/{@value #SCALE} size offscreen target. At the end of
 * END_MAIN the target is blurred (dual Kawase: one down pass, one up pass) and added onto
 * the main frame. Nothing submitted this frame = no pass runs.</p>
 *
 * <p>See Context/evidence/glow-adr.md.</p>
 */
public final class GlowTarget {

    /** Screen size divisor of the glow target (quality knob: 4 = Low). */
    public static final int SCALE = 4;

    private static final String NS = "kimetsu-eternal-night";
    private static final ResourceLocation SCREENQUAD = ResourceLocation.withDefaultNamespace("core/screenquad");

    private static final RenderPipeline DOWN = blurPipeline("glow_down", ResourceLocation.fromNamespaceAndPath(NS, "core/glow_down"), null);
    private static final RenderPipeline UP = blurPipeline("glow_up", ResourceLocation.fromNamespaceAndPath(NS, "core/glow_up"), null);
    private static final RenderPipeline COMPOSITE = blurPipeline("glow_composite",
            ResourceLocation.withDefaultNamespace("core/blit_screen"), new BlendFunction(SourceFactor.ONE, DestFactor.ONE));

    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 16));

    private static TextureTarget glow;
    private static TextureTarget half;
    private static boolean pending;

    /**
     * Glow buffers. Use like any {@link MultiBufferSource} during the world render
     * (END_MAIN or earlier); every draw goes into the glow target, never the main frame.
     */
    public static final MultiBufferSource SOURCE = type -> {
        if (!pending) {
            begin();
        }
        // A type switch makes BufferSource flush the previous batch right here, so redirect it too.
        GpuTextureView oldColor = RenderSystem.outputColorTextureOverride;
        GpuTextureView oldDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = glow.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = glow.getDepthTextureView();
        try {
            return BUFFERS.getBuffer(type);
        } finally {
            RenderSystem.outputColorTextureOverride = oldColor;
            RenderSystem.outputDepthTextureOverride = oldDepth;
        }
    };

    private GlowTarget() {
    }

    public static void register() {
        GpuTimer.register("screenfx"); // dev only (-Dkimetsu.gputime=true): times light + glow + screen fx
        ResourceLocation phase = ResourceLocation.fromNamespaceAndPath(NS, "glow_composite");
        // Run after every default-phase END_MAIN listener, so all glow of the frame is in.
        WorldRenderEvents.END_MAIN.addPhaseOrdering(Event.DEFAULT_PHASE, phase);
        WorldRenderEvents.END_MAIN.register(phase, context -> flush());
    }

    private static RenderPipeline blurPipeline(String name, ResourceLocation fragment, BlendFunction blend) {
        RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(ResourceLocation.fromNamespaceAndPath(NS, "pipeline/" + name))
                .withVertexShader(SCREENQUAD)
                .withFragmentShader(fragment)
                .withSampler("InSampler")
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withColorWrite(true, false)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        return (blend == null ? b.withoutBlend() : b.withBlend(blend)).build();
    }

    /** First glow submission of the frame: size the targets to the window and clear. */
    private static void begin() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        int w = Math.max(1, main.width / SCALE);
        int h = Math.max(1, main.height / SCALE);

        if (glow == null) {
            glow = new TextureTarget("kimetsu glow", w, h, true);
            half = new TextureTarget("kimetsu glow half", Math.max(1, w / 2), Math.max(1, h / 2), false);
        } else if (glow.width != w || glow.height != h) {
            glow.resize(w, h);
            half.resize(Math.max(1, w / 2), Math.max(1, h / 2));
        }
        glow.setFilterMode(FilterMode.LINEAR);
        half.setFilterMode(FilterMode.LINEAR);

        RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(glow.getColorTexture(), 0, glow.getDepthTexture(), 1.0D);
        pending = true;
    }

    private static void flush() {
        if (!pending) {
            return;
        }
        pending = false;

        GpuTextureView oldColor = RenderSystem.outputColorTextureOverride;
        GpuTextureView oldDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = glow.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = glow.getDepthTextureView();
        try {
            BUFFERS.endBatch();
        } finally {
            RenderSystem.outputColorTextureOverride = oldColor;
            RenderSystem.outputDepthTextureOverride = oldDepth;
        }

        if (!GfxConfig.active()) {
            return; // Iris shaderpack on: buffers drained above, no blur/composite
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        pass(encoder, "kimetsu glow down", DOWN, glow.getColorTextureView(), half.getColorTextureView(), OptionalInt.of(0));
        pass(encoder, "kimetsu glow up", UP, half.getColorTextureView(), glow.getColorTextureView(), OptionalInt.empty());
        pass(encoder, "kimetsu glow composite", COMPOSITE, glow.getColorTextureView(),
                Minecraft.getInstance().getMainRenderTarget().getColorTextureView(), OptionalInt.empty());
    }

    private static void pass(CommandEncoder encoder, String label, RenderPipeline pipeline,
                             GpuTextureView in, GpuTextureView out, OptionalInt clear) {
        try (RenderPass pass = encoder.createRenderPass(() -> label, out, clear)) {
            pass.setPipeline(pipeline);
            pass.bindSampler("InSampler", in);
            pass.draw(0, 3);
        }
    }
}
