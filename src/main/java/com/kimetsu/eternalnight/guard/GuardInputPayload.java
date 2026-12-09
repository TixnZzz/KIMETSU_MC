package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the guard key went down (true) or up (false). Intent only. */
public record GuardInputPayload(boolean down) implements CustomPacketPayload {

    public static final Type<GuardInputPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("guard_input"));

    public static final StreamCodec<FriendlyByteBuf, GuardInputPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, GuardInputPayload::down,
            GuardInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
