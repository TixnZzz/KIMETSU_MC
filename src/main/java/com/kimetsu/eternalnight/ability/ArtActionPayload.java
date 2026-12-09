package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: learn an art ({@link #LEARN} + art id) or remove the current one ({@link #REMOVE}). */
public record ArtActionPayload(int action, String art) implements CustomPacketPayload {

    public static final int LEARN = 0;
    public static final int REMOVE = 1;

    public static final Type<ArtActionPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("art_action"));

    public static final StreamCodec<FriendlyByteBuf, ArtActionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.action);
                buffer.writeUtf(payload.art, 16);
            },
            buffer -> new ArtActionPayload(buffer.readVarInt(), buffer.readUtf(16))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
