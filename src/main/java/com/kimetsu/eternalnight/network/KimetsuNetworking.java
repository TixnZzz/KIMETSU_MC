package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;

public final class KimetsuNetworking {
    private KimetsuNetworking() {}

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ChooseFactionPayload.TYPE, ChooseFactionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenFactionScreenPayload.TYPE, OpenFactionScreenPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ChooseFactionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            final Faction faction;
            try {
                faction = Faction.valueOf(payload.faction());
            } catch (IllegalArgumentException | NullPointerException exception) {
                player.sendSystemMessage(Component.literal("Invalid faction selection."));
                return;
            }

            try {
                if (CharacterStorage.find(player.level().getServer(), player.getUUID()).isPresent()) {
                    player.sendSystemMessage(Component.literal("You already have a KIMETSU character."));
                    return;
                }
                CharacterProfile profile = CharacterProfile.create(player, faction);
                if (!CharacterStorage.create(player.level().getServer(), profile)) {
                    player.sendSystemMessage(Component.literal("Character creation was rejected."));
                    return;
                }
                player.sendSystemMessage(Component.literal("KIMETSU character created: " + faction.getDisplayName()));
            } catch (IOException exception) {
                player.sendSystemMessage(Component.literal("Unable to save your KIMETSU character."));
            }
        });
    }
}
