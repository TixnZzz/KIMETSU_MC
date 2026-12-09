package com.kimetsu.eternalnight.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of player animation. Everything a player does that others must
 * see (a breathing form, reading the book) goes out from here as a
 * {@link PlayAnimPayload} to the player and to everyone tracking them.
 * Plain locomotion and sword swings need nothing: the client reads them from
 * the entity state vanilla already syncs.
 */
public final class PlayerAnimSync implements ModInitializer {

    public static final String STATE_READING = "state.reading";

    private static final Set<UUID> READING = new HashSet<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(PlayAnimPayload.TYPE, PlayAnimPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReadingPayload.TYPE, ReadingPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ReadingPayload.TYPE, (payload, context) ->
                context.server().execute(() -> setReading(context.player(), payload.reading())));

        // Someone who starts seeing a reading player must see the book too.
        EntityTrackingEvents.START_TRACKING.register((target, watcher) -> {
            if (target instanceof ServerPlayer player && READING.contains(player.getUUID())) {
                ServerPlayNetworking.send(watcher,
                        new PlayAnimPayload(player.getId(), STATE_READING, PlayAnimPayload.STATE_ON));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> READING.remove(handler.player.getUUID()));
        KIMETSUETERNALNIGHT.LOGGER.info("[anim] player animation sync ready");
    }

    /** Plays a clip once on {@code player} for the player and everyone who sees them. */
    public static void playOnce(ServerPlayer player, String anim) {
        broadcast(player, new PlayAnimPayload(player.getId(), anim, PlayAnimPayload.ONCE));
    }

    public static void setReading(ServerPlayer player, boolean reading) {
        boolean changed = reading ? READING.add(player.getUUID()) : READING.remove(player.getUUID());
        if (changed) {
            broadcast(player, new PlayAnimPayload(player.getId(), STATE_READING,
                    reading ? PlayAnimPayload.STATE_ON : PlayAnimPayload.STATE_OFF));
        }
    }

    private static void broadcast(ServerPlayer player, PlayAnimPayload payload) {
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }
}
