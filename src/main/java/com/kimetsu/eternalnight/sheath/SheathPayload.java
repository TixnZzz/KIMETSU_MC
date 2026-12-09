package com.kimetsu.eternalnight.sheath;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a player's Nichirin blade is drawn (combat) or in its
 * saya at the hip. {@code animate} asks for the draw / sheathe motion; a draw
 * caused by a swing or a skill skips it (that motion is the draw).
 */
public record SheathPayload(int entityId, boolean drawn, boolean animate) implements CustomPacketPayload {

    public static final Type<SheathPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("sheath"));

    public static final StreamCodec<FriendlyByteBuf, SheathPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SheathPayload::entityId,
            ByteBufCodecs.BOOL, SheathPayload::drawn,
            ByteBufCodecs.BOOL, SheathPayload::animate,
            SheathPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
