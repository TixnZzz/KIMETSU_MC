package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.camera.CameraSettingsData;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.Locale;
import java.util.function.BiFunction;

/**
 * Client entry of the cinematic camera.
 *
 * <p>{@code /kcamera} shows the settings. {@code /kcamera off|low|full} sets the skill zoom
 * (kept from the first version); {@code rig|vfxfade|ultshift|crosshair on|off},
 * {@code zoom|shake <0..1>}, {@code shoulder <-1.5..1.5>} change one setting; {@code /kcamera test <clip>} plays a frame.
 */
public final class KimetsuCameraClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CameraSettings.load();
        ClientTickEvents.END_CLIENT_TICK.register(SkillCamera::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                KIMETSUETERNALNIGHT.id("third_person_crosshair"), ThirdPersonCrosshair::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("kcamera").executes(ctx -> show(ctx.getSource()));
            root.then(level("off", 0)).then(level("low", 0.5F)).then(level("full", 1));
            root.then(toggle("rig", CameraSettingsData::withRig));
            root.then(toggle("vfxfade", CameraSettingsData::withVfxFade));
            root.then(toggle("ultshift", CameraSettingsData::withUltShift));
            root.then(toggle("crosshair", CameraSettingsData::withCrosshair));
            root.then(amount("zoom", CameraSettingsData::withSkillZoom));
            root.then(amount("shake", CameraSettingsData::withShake));
            root.then(ClientCommandManager.literal("shoulder")
                    .then(ClientCommandManager.argument("blocks", FloatArgumentType.floatArg(
                            -CameraSettingsData.MAX_SHOULDER, CameraSettingsData.MAX_SHOULDER)).executes(ctx -> {
                        CameraSettings.set(CameraSettings.get().withShoulder(FloatArgumentType.getFloat(ctx, "blocks")));
                        return show(ctx.getSource());
                    })));
            root.then(ClientCommandManager.literal("test")
                    .then(ClientCommandManager.argument("clip", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                SkillCamera.play(SkillFrames.forClip(StringArgumentType.getString(ctx, "clip")));
                                return 1;
                            })));
            dispatcher.register(root);
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> level(String name, float zoom) {
        return ClientCommandManager.literal(name).executes(ctx -> {
            CameraSettings.set(CameraSettings.get().withSkillZoom(zoom));
            return show(ctx.getSource());
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> toggle(
            String name, BiFunction<CameraSettingsData, Boolean, CameraSettingsData> with) {
        return ClientCommandManager.literal(name)
                .then(ClientCommandManager.literal("on").executes(ctx -> {
                    CameraSettings.set(with.apply(CameraSettings.get(), true));
                    return show(ctx.getSource());
                }))
                .then(ClientCommandManager.literal("off").executes(ctx -> {
                    CameraSettings.set(with.apply(CameraSettings.get(), false));
                    return show(ctx.getSource());
                }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> amount(
            String name, BiFunction<CameraSettingsData, Float, CameraSettingsData> with) {
        return ClientCommandManager.literal(name)
                .then(ClientCommandManager.argument("value", FloatArgumentType.floatArg(0, 1)).executes(ctx -> {
                    CameraSettings.set(with.apply(CameraSettings.get(), FloatArgumentType.getFloat(ctx, "value")));
                    return show(ctx.getSource());
                }));
    }

    private static int show(FabricClientCommandSource source) {
        CameraSettingsData s = CameraSettings.get();
        source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                "Camera: rig %s, shoulder %.2f, zoom %.2f, shake %.2f, vfxfade %s, ultshift %s, crosshair %s",
                on(s.rigEnabled()), s.shoulder(), s.skillZoom(), s.shake(), on(s.vfxFade()), on(s.ultShift()), on(s.crosshair()))));
        return 1;
    }

    private static String on(boolean v) {
        return v ? "on" : "off";
    }

    /** Hook from {@code PlayerAnimator.play}: start the frame when the local player casts. */
    public static void onClipPlayed(Entity entity, String clip) {
        Minecraft mc = Minecraft.getInstance();
        if (entity == null || entity != mc.player || clip == null) {
            return;
        }
        var frame = SkillFrames.forClip(clip);
        if (frame != null) {
            SkillCamera.play(frame);
        }
    }
}
