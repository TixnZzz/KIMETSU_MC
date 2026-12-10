package com.kimetsu.eternalnight.client.light;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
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
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;

import com.kimetsu.eternalnight.client.glow.GfxConfig;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.util.List;
import java.util.OptionalInt;

/**
 * Screen-space coloured point lights for skills ({@link SkillLights}), as a post pass:
 * depth of the main target → camera-relative position → sum of lights at low res →
 * added onto the main colour, weighted towards dark pixels. Runs in END_MAIN after the
 * default phase and before the glow composite. No lights = nothing runs.
 *
 * <p>See Context/evidence/glow-adr.md, section "ColoredLight pass".</p>
 */
public final class ColoredLightPass {

    /** Screen divisor and max lights per GfxConfig quality: Low 1/4 + 4, Mid 1/2 + 6, High 1/2 + 8 (≤ SLOTS). */
    private static int scale() {
        return GfxConfig.quality() == GfxConfig.Quality.LOW ? 4 : 2;
    }

    private static int maxLights() {
        return switch (GfxConfig.quality()) { case LOW -> 4; case MID -> 6; case HIGH -> 8; };
    }

    private static final String NS = "kimetsu-eternal-night";
    /** Array size in the shader's SkillLightData block. */
    private static final int SLOTS = 8;
    private static final int UBO_SIZE;

    static {
        Std140SizeCalculator calc = new Std140SizeCalculator().putMat4f().putVec4();
        for (int i = 0; i < SLOTS * 2; i++) calc.putVec4();
        UBO_SIZE = calc.get();
    }

    private static final RenderPipeline LIGHT = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(NS, "pipeline/skill_light"))
            .withVertexShader(ResourceLocation.fromNamespaceAndPath(NS, "core/skill_light"))
            .withFragmentShader(ResourceLocation.fromNamespaceAndPath(NS, "core/skill_light"))
            .withSampler("ColorSampler")
            .withSampler("DepthSampler")
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("SkillLightData", UniformType.UNIFORM_BUFFER)
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withColorWrite(true, false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withoutBlend()
            .build();

    private static final RenderPipeline COMPOSITE = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath(NS, "pipeline/skill_light_composite"))
            .withVertexShader(ResourceLocation.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(ResourceLocation.withDefaultNamespace("core/blit_screen"))
            .withSampler("InSampler")
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withColorWrite(true, false)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ONE))
            .build();

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("kimetsu-light");
    /** Colour gain: lights must read clearly in the dark (tuned after in-game test). */
    private static final float GAIN = 2.5f;
    private static boolean loggedOnce;
    private static TextureTarget target;
    private static GpuBuffer ubo;

    private ColoredLightPass() {
    }

    public static void register() {
        ResourceLocation phase = ResourceLocation.fromNamespaceAndPath(NS, "colored_light");
        // Must equal the phase id in GlowTarget.register(): lights go in before the glow is added.
        ResourceLocation glowPhase = ResourceLocation.fromNamespaceAndPath(NS, "glow_composite");
        WorldRenderEvents.END_MAIN.addPhaseOrdering(Event.DEFAULT_PHASE, phase);
        WorldRenderEvents.END_MAIN.addPhaseOrdering(phase, glowPhase);
        WorldRenderEvents.END_MAIN.register(phase, context -> render());
        ClientTickEvents.END_CLIENT_TICK.register(client -> SkillLights.tick());
        // Debug: /klight test = strong light 10 s where the player looks. Own root: a client "kimetsu" node would swallow the server /kimetsu commands.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("klight")
                        .then(ClientCommandManager.literal("quality")
                                .then(ClientCommandManager.argument("level", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, sb) -> { for (GfxConfig.Quality q : GfxConfig.Quality.values()) sb.suggest(q.name().toLowerCase(java.util.Locale.ROOT)); return sb.buildFuture(); })
                                        .executes(ctx -> {
                                            try {
                                                GfxConfig.setQuality(GfxConfig.Quality.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "level").toUpperCase(java.util.Locale.ROOT)));
                                            } catch (IllegalArgumentException e) {
                                                ctx.getSource().sendError(Component.literal("low | mid | high"));
                                                return 0;
                                            }
                                            ctx.getSource().sendFeedback(Component.literal("KIMETSU effects: " + GfxConfig.quality()));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("test").executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            Vec3 at = mc.hitResult != null ? mc.hitResult.getLocation() : ctx.getSource().getPosition();
                            Vec3 pos = at.add(0, 1.0, 0);
                            SkillLights.spawn(pos, 0xFF3A30, 8f, 2.0f, 200);
                            SkillLights.spawn(pos.add(3, 0, 0), 0x2FA8E0, 7f, 2.0f, 200);
                            ctx.getSource().sendFeedback(Component.literal("kimetsu light test: 2 lights 10 s at " + pos));
                            return 1;
                        }))));
    }

    /** 1 = dark (night / cave), ~0.15 = bright day, from sky and block light at the camera. */
    private static float sceneDarkness(Minecraft mc, Vec3 cam, float pt) {
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(cam);
        float day = Math.clamp((mc.level.getSkyDarken(pt) - 0.2f) / 0.8f, 0f, 1f);
        float sky = mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) / 15f * day;
        float block = mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at) / 15f;
        return 1f - 0.85f * Math.max(sky, block);
    }

    private static void render() {
        if (SkillLights.isEmpty() || !GfxConfig.active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        List<SkillLights.Light> picked = SkillLights.pick(cam, maxLights());
        float[] data = new float[SLOTS * 8];
        int count = 0;
        for (SkillLights.Light l : picked) {
            float s = l.strength(pt);
            if (s <= 0f) continue;
            int o = count * 4, c = SLOTS * 4 + count * 4;
            data[o] = (float) (l.pos.x - cam.x);
            data[o + 1] = (float) (l.pos.y - cam.y);
            data[o + 2] = (float) (l.pos.z - cam.z);
            data[o + 3] = l.radius;
            data[c] = ((l.rgb >> 16) & 0xFF) / 255f * s * GAIN;
            data[c + 1] = ((l.rgb >> 8) & 0xFF) / 255f * s * GAIN;
            data[c + 2] = (l.rgb & 0xFF) / 255f * s * GAIN;
            count++;
        }
        if (count == 0) {
            return;
        }
        if (!loggedOnce) {
            loggedOnce = true;
            LOGGER.info("[kimetsu light] pass running: {} light(s), quality {}", count, GfxConfig.quality());
        }

        RenderTarget main = mc.getMainRenderTarget();
        int w = Math.max(1, main.width / scale());
        int h = Math.max(1, main.height / scale());
        if (target == null) {
            target = new TextureTarget("kimetsu skill light", w, h, false);
            ubo = RenderSystem.getDevice().createBuffer(() -> "kimetsu skill light UBO",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UBO_SIZE);
        } else if (target.width != w || target.height != h) {
            target.resize(w, h);
        }
        target.setFilterMode(FilterMode.LINEAR);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            // View is rotation(conj(camera rotation)) in GameRenderer, so its inverse is rotation(camera rotation).
            Std140Builder b = Std140Builder.onStack(stack, UBO_SIZE)
                    .putMat4f(new Matrix4f().rotation(camera.rotation()))
                    .putVec4(count, sceneDarkness(mc, cam, pt), 0f, 0f);
            for (int i = 0; i < SLOTS * 2; i++) {
                b.putVec4(data[i * 4], data[i * 4 + 1], data[i * 4 + 2], data[i * 4 + 3]);
            }
            encoder.writeToBuffer(ubo.slice(), b.get());
        }

        try (RenderPass pass = encoder.createRenderPass(() -> "kimetsu skill light", target.getColorTextureView(), OptionalInt.of(0))) {
            pass.setPipeline(LIGHT);
            pass.bindSampler("ColorSampler", main.getColorTextureView());
            pass.bindSampler("DepthSampler", main.getDepthTextureView());
            // Still the level's perspective (incl. view bobbing) during END_MAIN.
            pass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
            pass.setUniform("SkillLightData", ubo);
            pass.draw(0, 3);
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "kimetsu skill light composite", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(COMPOSITE);
            pass.bindSampler("InSampler", target.getColorTextureView());
            pass.draw(0, 3);
        }
    }
}
