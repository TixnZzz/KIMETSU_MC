package com.kimetsu.eternalnight.character;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Character creation (name + look) and showing it to everyone.
 *
 * <p>Flow: faction screen picks HUMAN/DEMON, the creation screen sends
 * {@link CreatePayload}; the server checks the name (rule + not taken), clamps
 * the look, creates the character through {@link CharacterCore} and answers
 * with {@link ResultPayload}. Every player gets every character's name and look
 * ({@link LookPayload}) so skins, name tags, chat and the tab list show the
 * character, never the account. Height is the vanilla {@code scale} attribute.</p>
 */
public final class AppearanceSync {

    private static final ResourceLocation HEIGHT_ID = KIMETSUETERNALNIGHT.id("character_height");

    /** Client side name lookup, set by the client (main code cannot see client classes). */
    public static volatile Function<UUID, String> clientNames = uuid -> null;

    private AppearanceSync() {
    }

    // ---------------------------------------------------------------------
    // Payloads
    // ---------------------------------------------------------------------

    /** Client to server: "Create Character" pressed. */
    public record CreatePayload(String faction, String name, int[] look) implements CustomPacketPayload {
        public static final Type<CreatePayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("create_character"));
        public static final StreamCodec<FriendlyByteBuf, CreatePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUtf(p.faction, 16);
                    buf.writeUtf(p.name, 32);
                    buf.writeVarIntArray(p.look);
                },
                buf -> new CreatePayload(buf.readUtf(16), buf.readUtf(32), buf.readVarIntArray(32)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server to client: answer to {@link CreatePayload}; {@code message} explains a refusal. */
    public record ResultPayload(boolean ok, String message) implements CustomPacketPayload {
        public static final Type<ResultPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("create_character_result"));
        public static final StreamCodec<FriendlyByteBuf, ResultPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBoolean(p.ok);
                    buf.writeUtf(p.message, 256);
                },
                buf -> new ResultPayload(buf.readBoolean(), buf.readUtf(256)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Server to client: one player's character name and look. Empty name = no
     * character name (account name); empty look = own Minecraft skin.
     */
    public record LookPayload(UUID player, String name, int[] look) implements CustomPacketPayload {
        public static final Type<LookPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("character_look"));
        public static final StreamCodec<FriendlyByteBuf, LookPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.player);
                    buf.writeUtf(p.name, 32);
                    buf.writeVarIntArray(p.look);
                },
                buf -> new LookPayload(buf.readUUID(), buf.readUtf(32), buf.readVarIntArray(32)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------

    static void register() {
        PayloadTypeRegistry.playC2S().register(CreatePayload.TYPE, CreatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ResultPayload.TYPE, ResultPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(LookPayload.TYPE, LookPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CreatePayload.TYPE,
                (payload, context) -> onCreate(context.player(), payload));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> {
            ServerPlayer joined = handler.player;
            // Everyone already online -> the new player; the new player -> everyone.
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (other != joined) {
                    ServerPlayNetworking.send(joined, lookOf(other));
                }
            }
            broadcast(joined);
        }));

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> applyHeight(newPlayer));
    }

    // ---------------------------------------------------------------------
    // Create
    // ---------------------------------------------------------------------

    private static void onCreate(ServerPlayer player, CreatePayload payload) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        final Faction faction;
        try {
            faction = Faction.valueOf(payload.faction());
        } catch (IllegalArgumentException | NullPointerException exception) {
            refuse(player, "Invalid faction.");
            return;
        }
        String name = payload.name() == null ? "" : payload.name().trim();
        if (!Appearance.isValidName(name)) {
            refuse(player, "Name must be 3 to 16 letters, numbers or _.");
            return;
        }
        try {
            if (CharacterStorage.isNameTaken(server, name, player.getUUID())) {
                refuse(player, "That name is already taken.");
                return;
            }
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to check KIMETSU character names", exception);
            refuse(player, "Unable to read character data.");
            return;
        }
        Appearance look = Appearance.fromArray(payload.look()).clamp(faction == Faction.DEMON);

        switch (CharacterCore.create(player, faction, name, look)) {
            case CREATED -> {
                ServerPlayNetworking.send(player, new ResultPayload(true, ""));
                broadcast(player);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "KIMETSU character created: " + name + " (" + faction.getDisplayName() + ")"));
            }
            case ALREADY_EXISTS -> refuse(player, "You already have a KIMETSU character.");
            case FAILED -> refuse(player, "Unable to save your KIMETSU character.");
        }
    }

    private static void refuse(ServerPlayer player, String message) {
        ServerPlayNetworking.send(player, new ResultPayload(false, message));
    }

    // ---------------------------------------------------------------------
    // Admin rename
    // ---------------------------------------------------------------------

    public enum RenameResult { OK, NO_CHARACTER, INVALID, TAKEN, SAVE_FAILED }

    public static RenameResult rename(ServerPlayer target, String name) {
        MinecraftServer server = target.level().getServer();
        if (!Appearance.isValidName(name)) {
            return RenameResult.INVALID;
        }
        try {
            if (server == null || CharacterStorage.isNameTaken(server, name, target.getUUID())) {
                return RenameResult.TAKEN;
            }
        } catch (IOException exception) {
            return RenameResult.TAKEN;
        }
        Optional<CharacterProfile> found = CharacterCore.get(target);
        if (found.isEmpty()) {
            return RenameResult.NO_CHARACTER;
        }
        CharacterProfile profile = found.get();
        String previous = profile.displayName;
        profile.displayName = name;
        try {
            CharacterStorage.save(server);
        } catch (IOException exception) {
            // Not saved: put the old name back so memory and disk agree.
            profile.displayName = previous;
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to save KIMETSU character rename", exception);
            return RenameResult.SAVE_FAILED;
        }
        com.kimetsu.eternalnight.progression.Progression.refresh(target);
        broadcast(target);
        return RenameResult.OK;
    }

    // ---------------------------------------------------------------------
    // Sync and height
    // ---------------------------------------------------------------------

    /** Sends this player's name and look to everyone online and re-applies height. */
    public static void broadcast(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        LookPayload payload = lookOf(player);
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(viewer, payload);
        }
        applyHeight(player);
    }

    static LookPayload lookOf(ServerPlayer player) {
        Optional<CharacterProfile> found = CharacterCore.get(player);
        String name = found.map(p -> p.displayName).orElse(null);
        Appearance look = found.map(p -> p.appearance).orElse(null);
        return new LookPayload(player.getUUID(), name == null ? "" : name,
                look == null ? new int[0] : look.toArray());
    }

    static void applyHeight(ServerPlayer player) {
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale == null) {
            return;
        }
        int height = CharacterCore.get(player)
                .map(p -> p.appearance == null ? 0 : p.appearance.height)
                .orElse(0);
        if (height == 0) {
            scale.removeModifier(HEIGHT_ID);
        } else {
            scale.addOrUpdateTransientModifier(new AttributeModifier(HEIGHT_ID, height / 100.0D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /**
     * Character name to show for a player, or null for the account name.
     * Used by the display name mixin on both sides.
     */
    public static String nameOf(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (serverPlayer.level().getServer() == null) {
                return null;
            }
            return CharacterCore.get(serverPlayer).map(p -> p.displayName).orElse(null);
        }
        return clientNames.apply(player.getUUID());
    }
}
