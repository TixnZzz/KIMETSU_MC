package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: right click on an art scroll in the player's inventory slot {@code slot}. */
public record ArtScrollPayload(int slot) implements CustomPacketPayload {

    public static final Type<ArtScrollPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("art_scroll"));

    public static final StreamCodec<FriendlyByteBuf, ArtScrollPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArtScrollPayload::slot,
            ArtScrollPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
