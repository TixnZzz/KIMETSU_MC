package com.kimetsu.eternalnight.progression;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: points to add to each stat, in {@link StatType} order.
 * The server checks every number; the client never sets a stat directly.
 */
public record AllocateStatsPayload(int[] add) implements CustomPacketPayload {

    public static final Type<AllocateStatsPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("allocate_stats"));

    public static final StreamCodec<FriendlyByteBuf, AllocateStatsPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                for (int i = 0; i < StatType.COUNT; i++) {
                    buffer.writeVarInt(i < payload.add.length ? Math.max(0, payload.add[i]) : 0);
                }
            },
            buffer -> {
                int[] add = new int[StatType.COUNT];
                for (int i = 0; i < StatType.COUNT; i++) {
                    add[i] = buffer.readVarInt();
                }
                return new AllocateStatsPayload(add);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
