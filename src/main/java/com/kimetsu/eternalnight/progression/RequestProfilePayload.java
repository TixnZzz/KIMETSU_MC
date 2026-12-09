package com.kimetsu.eternalnight.progression;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: "send me my character sheet" (sent when the book opens). */
public record RequestProfilePayload() implements CustomPacketPayload {

    public static final RequestProfilePayload INSTANCE = new RequestProfilePayload();

    public static final Type<RequestProfilePayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("request_profile"));

    public static final StreamCodec<FriendlyByteBuf, RequestProfilePayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
