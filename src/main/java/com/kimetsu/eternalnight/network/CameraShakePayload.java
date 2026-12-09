package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CameraShakePayload(float intensity, int ticks) implements CustomPacketPayload {

    public static final Type<CameraShakePayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("camera_shake"));

    public static final StreamCodec<FriendlyByteBuf, CameraShakePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT,
                    CameraShakePayload::intensity,
                    ByteBufCodecs.INT,
                    CameraShakePayload::ticks,
                    CameraShakePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
