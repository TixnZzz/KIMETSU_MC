package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: right click of a bare-handed demon with a Blood Demon Art = next step of its basic combo. */
public record DemonBasicPayload() implements CustomPacketPayload {

    public static final DemonBasicPayload INSTANCE = new DemonBasicPayload();

    public static final Type<DemonBasicPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("demon_basic"));

    public static final StreamCodec<FriendlyByteBuf, DemonBasicPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
