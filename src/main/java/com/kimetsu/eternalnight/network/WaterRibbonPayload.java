package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * One Water Breathing shape for the client renderer.
 *
 * <p>{@code points} is a flat world-space array of x, y, z triples. For stroke
 * styles (body, afterimage) it is the curve, tail first, and the client draws a
 * pixel-art band plus a chain of voxel cubes along it. For the burst and ring
 * styles it is two points, a centre and a point along the axis, and
 * {@code width} is the radius.</p>
 */
public record WaterRibbonPayload(float[] points, float width, int lifetime, int style)
        implements CustomPacketPayload {

    /** Upper bound on points per ribbon, keeps the packet small. */
    public static final int MAX_POINTS = 28;

    public static final Type<WaterRibbonPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("water_ribbon"));

    public static final StreamCodec<FriendlyByteBuf, WaterRibbonPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        int count = Math.min(payload.points.length, MAX_POINTS * 3);
                        buffer.writeVarInt(count);

                        for (int i = 0; i < count; i++) {
                            buffer.writeFloat(payload.points[i]);
                        }

                        buffer.writeFloat(payload.width);
                        buffer.writeVarInt(payload.lifetime);
                        buffer.writeVarInt(payload.style);
                    },
                    buffer -> {
                        int count = buffer.readVarInt();
                        float[] points = new float[count];

                        for (int i = 0; i < count; i++) {
                            points[i] = buffer.readFloat();
                        }

                        return new WaterRibbonPayload(
                                points,
                                buffer.readFloat(),
                                buffer.readVarInt(),
                                buffer.readVarInt()
                        );
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
