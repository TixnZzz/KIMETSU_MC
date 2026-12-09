package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: "I want to use this form". Nothing else is trusted.
 */
public record UseFormPayload(int formId) implements CustomPacketPayload {

    public static final Type<UseFormPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("use_form"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseFormPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    UseFormPayload::formId,
                    UseFormPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
