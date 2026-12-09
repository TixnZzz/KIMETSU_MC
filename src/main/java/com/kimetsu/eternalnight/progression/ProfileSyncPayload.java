package com.kimetsu.eternalnight.progression;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player's own character sheet, for the book screen.
 * Display only; every change goes back through the server.
 */
public record ProfileSyncPayload(
        boolean hasCharacter,
        String name,
        String faction,
        String rank,
        int lives,
        int level,
        int experience,
        int xpToNext,
        int unspentPoints,
        int[] stats,
        String art
) implements CustomPacketPayload {

    public static final Type<ProfileSyncPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("profile_sync"));

    public static final ProfileSyncPayload NONE =
            new ProfileSyncPayload(false, "", "", "", 0, 1, 0, 0, 0, new int[StatType.COUNT], "");

    public static final StreamCodec<FriendlyByteBuf, ProfileSyncPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeBoolean(payload.hasCharacter);
                buffer.writeUtf(payload.name, 64);
                buffer.writeUtf(payload.faction, 32);
                buffer.writeUtf(payload.rank, 32);
                buffer.writeVarInt(payload.lives);
                buffer.writeVarInt(payload.level);
                buffer.writeVarInt(payload.experience);
                buffer.writeVarInt(payload.xpToNext);
                buffer.writeVarInt(payload.unspentPoints);
                for (int i = 0; i < StatType.COUNT; i++) {
                    buffer.writeVarInt(i < payload.stats.length ? payload.stats[i] : 0);
                }
                buffer.writeUtf(payload.art, 16);
            },
            buffer -> {
                boolean has = buffer.readBoolean();
                String name = buffer.readUtf(64);
                String faction = buffer.readUtf(32);
                String rank = buffer.readUtf(32);
                int lives = buffer.readVarInt();
                int level = buffer.readVarInt();
                int xp = buffer.readVarInt();
                int next = buffer.readVarInt();
                int points = buffer.readVarInt();
                int[] stats = new int[StatType.COUNT];
                for (int i = 0; i < StatType.COUNT; i++) {
                    stats[i] = buffer.readVarInt();
                }
                String art = buffer.readUtf(16);
                return new ProfileSyncPayload(has, name, faction, rank, lives, level, xp, next, points, stats, art);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
