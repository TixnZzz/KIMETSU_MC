package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: "dash now" with the movement keys held (intent only).
 * forward/strafe are -1, 0 or 1 (strafe +1 = left, like vanilla input).
 * The server picks the world direction from its own copy of the player's yaw.
 *
 * @param seq client counter, echoed in {@link DashStatePayload} so the client
 *            knows which predicted dash was accepted or refused
 */
public record DashInputPayload(int seq, int forward, int strafe) implements CustomPacketPayload {

    public static final Type<DashInputPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("dash_input"));

    public static final StreamCodec<FriendlyByteBuf, DashInputPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.seq);
                buf.writeByte(p.forward);
                buf.writeByte(p.strafe);
            },
            buf -> new DashInputPayload(buf.readUnsignedByte(), buf.readByte(), buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
