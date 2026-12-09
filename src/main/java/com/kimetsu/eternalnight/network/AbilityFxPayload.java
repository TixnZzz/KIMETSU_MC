package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client semantic VFX event: "form N was cast here, facing this way".
 * The client builds every stroke and particle itself. About 37 bytes, one per
 * cast, instead of one packet per stroke and per particle burst.
 *
 * <p>{@code power} 0..1 = how charged a hold-to-charge form was (0 for normal forms).</p>
 */
public record AbilityFxPayload(int form, int casterId, float x, float y, float z,
                               float lookX, float lookZ, long seed, float power) implements CustomPacketPayload {

    /** Normal (not charged) cast. */
    public AbilityFxPayload(int form, int casterId, float x, float y, float z,
                            float lookX, float lookZ, long seed) {
        this(form, casterId, x, y, z, lookX, lookZ, seed, 0.0F);
    }

    public static final Type<AbilityFxPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("ability_fx"));

    public static final StreamCodec<FriendlyByteBuf, AbilityFxPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeVarInt(payload.form);
                        buffer.writeVarInt(payload.casterId);
                        buffer.writeFloat(payload.x);
                        buffer.writeFloat(payload.y);
                        buffer.writeFloat(payload.z);
                        buffer.writeFloat(payload.lookX);
                        buffer.writeFloat(payload.lookZ);
                        buffer.writeLong(payload.seed);
                        buffer.writeFloat(payload.power);
                    },
                    buffer -> new AbilityFxPayload(
                            buffer.readVarInt(),
                            buffer.readVarInt(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readFloat(),
                            buffer.readLong(),
                            buffer.readFloat()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
