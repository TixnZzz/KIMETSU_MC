package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: right click of a Thread demon, bare-handed = one thread claw. The server picks the target. */
public record ThreadClawPayload() implements CustomPacketPayload {

    public static final ThreadClawPayload INSTANCE = new ThreadClawPayload();

    public static final Type<ThreadClawPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("thread_claw"));

    public static final StreamCodec<FriendlyByteBuf, ThreadClawPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
