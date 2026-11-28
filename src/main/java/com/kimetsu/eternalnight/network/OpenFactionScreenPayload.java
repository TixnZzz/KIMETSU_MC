package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenFactionScreenPayload() implements CustomPacketPayload {
    public static final Type<OpenFactionScreenPayload> TYPE = new Type<>(
            KIMETSUETERNALNIGHT.id("open_faction_screen")
    );
    public static final OpenFactionScreenPayload INSTANCE = new OpenFactionScreenPayload();
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenFactionScreenPayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
