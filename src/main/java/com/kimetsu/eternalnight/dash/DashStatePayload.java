package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the dashing player only: was dash {@code seq} accepted, and the
 * real charges. A refused dash stops the client's predicted move.
 */
public record DashStatePayload(int seq, boolean accepted, int charges, int rechargeRemaining)
        implements CustomPacketPayload {

    public static final Type<DashStatePayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("dash_state"));

    public static final StreamCodec<FriendlyByteBuf, DashStatePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.seq);
                buf.writeBoolean(p.accepted);
                buf.writeByte(p.charges);
                buf.writeVarInt(p.rechargeRemaining);
            },
            buf -> new DashStatePayload(buf.readUnsignedByte(), buf.readBoolean(), buf.readByte(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
