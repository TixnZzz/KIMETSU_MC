package com.kimetsu.eternalnight.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player opened (true) or closed (false) the character book. */
public record ReadingPayload(boolean reading) implements CustomPacketPayload {

    public static final Type<ReadingPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("reading"));

    public static final StreamCodec<FriendlyByteBuf, ReadingPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ReadingPayload::reading,
            ReadingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
