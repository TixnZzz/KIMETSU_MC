package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the players who see the dasher (not the dasher: they predicted it).
 * The client builds the pose, dust and speed lines from it.
 *
 * @param kind    {@link #DASH} or {@link #DODGE} (a hit passed through the i-frames;
 *                this one also goes to the dasher)
 * @param dir     {@link #FORWARD}, {@link #BACK}, {@link #LEFT} or {@link #RIGHT}
 * @param sword   a blade in hand (pose variant)
 * @param dirX    world move direction
 */
public record DashFxPayload(int entityId, int kind, int dir, boolean sword, float x, float y, float z,
                            float dirX, float dirZ) implements CustomPacketPayload {

    public static final int DASH = 0;
    public static final int DODGE = 1;

    public static final int FORWARD = 0;
    public static final int BACK = 1;
    public static final int LEFT = 2;
    public static final int RIGHT = 3;

    public static final Type<DashFxPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("dash_fx"));

    public static final StreamCodec<FriendlyByteBuf, DashFxPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeByte(p.kind);
                buf.writeByte(p.dir);
                buf.writeBoolean(p.sword);
                buf.writeFloat(p.x);
                buf.writeFloat(p.y);
                buf.writeFloat(p.z);
                buf.writeFloat(p.dirX);
                buf.writeFloat(p.dirZ);
            },
            buf -> new DashFxPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readBoolean(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    /** Pose direction for an input: forward wins diagonals, then back, then the side. */
    public static int dirOf(int forward, int strafe) {
        if (forward > 0) {
            return FORWARD;
        }
        if (forward < 0) {
            return BACK;
        }
        return strafe > 0 ? LEFT : RIGHT;
    }

    /** Clip name for a direction and hand ({@code move.dash_forward}, {@code move.dash_left_fist} ...). */
    public static String clip(int dir, boolean sword) {
        String name = switch (dir) {
            case BACK -> "back";
            case LEFT -> "left";
            case RIGHT -> "right";
            default -> "forward";
        };
        return "move.dash_" + name + (sword ? "" : "_fist");
    }

    /**
     * World direction (x, z) for an input and yaw, normalised. Vanilla input:
     * strafe +1 = left. Yaw 0 faces +Z.
     */
    public static double[] worldDir(int forward, int strafe, float yawDegrees) {
        double f = forward;
        double s = strafe;
        double len = Math.sqrt(f * f + s * s);
        if (len < 1.0E-6) {
            return new double[]{0.0D, 0.0D};
        }
        f /= len;
        s /= len;
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        return new double[]{s * cos - f * sin, f * cos + s * sin};
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
