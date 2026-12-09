package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;

public final class KimetsuNetworking {
    private KimetsuNetworking() {}

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ChooseFactionPayload.TYPE, ChooseFactionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenFactionScreenPayload.TYPE, OpenFactionScreenPayload.CODEC);

        PayloadTypeRegistry.playC2S().register(UseFormPayload.TYPE, UseFormPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FormCooldownPayload.TYPE, FormCooldownPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(WaterRibbonPayload.TYPE, WaterRibbonPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(AbilityFxPayload.TYPE, AbilityFxPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ChooseFactionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            final Faction faction;
            try {
                faction = Faction.valueOf(payload.faction());
            } catch (IllegalArgumentException | NullPointerException exception) {
                player.sendSystemMessage(Component.literal("Invalid faction selection."));
                return;
            }

            switch (com.kimetsu.eternalnight.character.CharacterCore.create(player, faction)) {
                case CREATED -> player.sendSystemMessage(
                        Component.literal("KIMETSU character created: " + faction.getDisplayName()));
                case ALREADY_EXISTS -> player.sendSystemMessage(
                        Component.literal("You already have a KIMETSU character."));
                case FAILED -> player.sendSystemMessage(
                        Component.literal("Unable to save your KIMETSU character."));
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(UseFormPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            MinecraftServer server = player.level().getServer();

            if (server == null) {
                return;
            }

            server.execute(() -> AbilityHandler.use(player, payload.formId()));
        });
    }
}
