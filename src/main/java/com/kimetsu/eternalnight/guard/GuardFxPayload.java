package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client semantic VFX event (~24 bytes): a hit was blocked.
 * The client builds sparks, flash, hit-react pose and camera kick from it.
 *
 * @param entityId defender
 * @param kind     {@link #BLOCK} or {@link #PERFECT}
 * @param stance   {@link GuardStatePayload#SWORD} or {@link GuardStatePayload#FIST}
 * @param x        contact point
 * @param dirX     horizontal direction from the defender to the attacker
 * @param seed     spark layout seed
 */
public record GuardFxPayload(int entityId, int kind, int stance, float x, float y, float z,
                             float dirX, float dirZ, int seed) implements CustomPacketPayload {

    public static final int BLOCK = 0;
    public static final int PERFECT = 1;

    public static final Type<GuardFxPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("guard_fx"));

    public static final StreamCodec<FriendlyByteBuf, GuardFxPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeByte(p.kind);
                buf.writeByte(p.stance);
                buf.writeFloat(p.x);
                buf.writeFloat(p.y);
                buf.writeFloat(p.z);
                buf.writeFloat(p.dirX);
                buf.writeFloat(p.dirZ);
                buf.writeInt(p.seed);
            },
            buf -> new GuardFxPayload(buf.readVarInt(), buf.readByte(), buf.readByte(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
