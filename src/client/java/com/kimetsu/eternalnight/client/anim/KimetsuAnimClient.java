package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.anim.PlayAnimPayload;
import com.kimetsu.eternalnight.anim.ReadingPayload;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * Client entry of the player animation system: payload receiver, book state
 * sender, combo detection, the book layer, and the dev command
 * {@code /kanim} (play, base, read, reload, list) used to check clips.
 */
public final class KimetsuAnimClient implements ClientModInitializer {

    /** Simple class name of the character book screen (owned by the book UI work). */
    private static final String BOOK_SCREEN = "CharacterBookScreen";

    private static boolean sentReading;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PlayAnimPayload.TYPE,
                (payload, context) -> PlayerAnimator.onPayload(payload));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            PlayerAnimator.tick(client);
            syncReading(client);
            AnimAutoShot.tick(client);
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                @SuppressWarnings("unchecked")
                var parent = (net.minecraft.client.renderer.entity.RenderLayerParent<
                        net.minecraft.client.renderer.entity.state.AvatarRenderState, PlayerModel>) (Object) avatarRenderer;
                helper.register(new BookLayer(parent));
                helper.register(new DemonGearLayer(parent));
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("kanim")
                        .then(ClientCommandManager.literal("reload").executes(ctx -> {
                            AnimLibrary.reload();
                            ctx.getSource().sendFeedback(Component.literal(AnimLibrary.names().size() + " clips"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("list").executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal(String.join(", ", AnimLibrary.names())));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("play")
                                .then(ClientCommandManager.argument("clip", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String clip = StringArgumentType.getString(ctx, "clip");
                                            int n = 0;
                                            for (Entity e : targets(ctx.getSource())) {
                                                n += PlayerAnimator.play(e, clip) ? 1 : 0;
                                            }
                                            ctx.getSource().sendFeedback(Component.literal("played " + clip + " on " + n));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("base")
                                .then(ClientCommandManager.argument("clip", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String clip = StringArgumentType.getString(ctx, "clip");
                                            for (Entity e : targets(ctx.getSource())) {
                                                PlayerAnimator.forceBase(e, "auto".equals(clip) ? null : clip);
                                            }
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("read")
                                .then(ClientCommandManager.argument("on", StringArgumentType.word())
                                        .executes(ctx -> {
                                            boolean on = "on".equals(StringArgumentType.getString(ctx, "on"));
                                            for (Entity e : targets(ctx.getSource())) {
                                                PlayerAnimator.devReading(e, on);
                                            }
                                            return 1;
                                        })))));
    }

    /** The local player and every player-like entity within 16 blocks. */
    static List<Entity> targets(FabricClientCommandSource source) {
        return targets(source.getClient());
    }

    static List<Entity> targets(Minecraft client) {
        if (client.player == null || client.level == null) {
            return List.of();
        }
        return client.level.getEntities((Entity) null, client.player.getBoundingBox().inflate(16.0),
                e -> e instanceof Avatar);
    }

    /** Tells the server when the character book opens or closes, so others see us read. */
    private static void syncReading(Minecraft client) {
        if (client.player == null || client.getConnection() == null) {
            sentReading = false;
            return;
        }
        boolean reading = client.screen != null && BOOK_SCREEN.equals(client.screen.getClass().getSimpleName());
        if (reading != sentReading && ClientPlayNetworking.canSend(ReadingPayload.TYPE)) {
            ClientPlayNetworking.send(new ReadingPayload(reading));
            sentReading = reading;
        }
    }
}
