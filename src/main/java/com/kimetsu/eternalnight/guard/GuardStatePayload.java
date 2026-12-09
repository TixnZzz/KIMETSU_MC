package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a player's guard stance, for the player and everyone
 * tracking them (third person pose). Sent on change and on start tracking.
 */
public record GuardStatePayload(int entityId, int stance) implements CustomPacketPayload {

    public static final int NONE = 0;
    public static final int SWORD = 1;
    public static final int FIST = 2;

    public static final Type<GuardStatePayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("guard_state"));

    public static final StreamCodec<FriendlyByteBuf, GuardStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GuardStatePayload::entityId,
            ByteBufCodecs.VAR_INT, GuardStatePayload::stance,
            GuardStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
