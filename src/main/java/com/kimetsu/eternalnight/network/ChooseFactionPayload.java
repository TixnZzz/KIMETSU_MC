package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ChooseFactionPayload(String faction) implements CustomPacketPayload {
    public static final Type<ChooseFactionPayload> TYPE = new Type<>(
            KIMETSUETERNALNIGHT.id("choose_faction")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseFactionPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    ChooseFactionPayload::faction,
                    ChooseFactionPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
