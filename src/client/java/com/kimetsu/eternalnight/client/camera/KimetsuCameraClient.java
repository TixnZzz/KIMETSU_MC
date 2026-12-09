package com.kimetsu.eternalnight.client.camera;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

/**
 * Client entry of the cinematic skill camera.
 *
 * <p>{@code /kcamera} shows the setting, {@code /kcamera off|low|full} changes it,
 * {@code /kcamera test <clip>} plays a profile alone (e.g. {@code skill.water_8}).
 */
public final class KimetsuCameraClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CameraSettings.load();
        ClientTickEvents.END_CLIENT_TICK.register(SkillCamera::tick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("kcamera").executes(ctx -> {
                ctx.getSource().sendFeedback(Component.literal("Skill camera: "
                        + CameraSettings.mode().name().toLowerCase(Locale.ROOT) + "  (off | low | full)"));
                return 1;
            });
            for (CameraSettings.Mode mode : CameraSettings.Mode.values()) {
                String name = mode.name().toLowerCase(Locale.ROOT);
                root.then(ClientCommandManager.literal(name).executes(ctx -> {
                    CameraSettings.set(mode);
                    ctx.getSource().sendFeedback(Component.literal("Skill camera: " + name));
                    return 1;
                }));
            }
            root.then(ClientCommandManager.literal("test")
                    .then(ClientCommandManager.argument("clip", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String clip = StringArgumentType.getString(ctx, "clip");
                                SkillCamera.play(SkillCameraProfiles.forClip(clip));
                                return 1;
                            })));
            dispatcher.register(root);
        });
    }

    /** Hook from {@code PlayerAnimator.play}: start the profile when the local player casts. */
    public static void onClipPlayed(Entity entity, String clip) {
        Minecraft mc = Minecraft.getInstance();
        if (entity == null || entity != mc.player || clip == null) {
            return;
        }
        CameraProfile profile = SkillCameraProfiles.forClip(clip);
        if (profile != null) {
            SkillCamera.play(profile);
        }
    }
}
