package com.kimetsu.eternalnight.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: play an animation on an entity, for everyone who sees it.
 *
 * <p>{@code anim} is a clip id such as {@code skill.water_7} or a state id such
 * as {@code state.reading}. {@code mode} says what to do with it: play once,
 * or switch a looping state on or off.</p>
 */
public record PlayAnimPayload(int entityId, String anim, int mode) implements CustomPacketPayload {

    /** Play the clip once from the start. */
    public static final int ONCE = 0;
    /** A looping state starts (for example reading the book). */
    public static final int STATE_ON = 1;
    /** A looping state ends. */
    public static final int STATE_OFF = 2;

    public static final Type<PlayAnimPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("play_anim"));

    public static final StreamCodec<FriendlyByteBuf, PlayAnimPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayAnimPayload::entityId,
            ByteBufCodecs.stringUtf8(64), PlayAnimPayload::anim,
            ByteBufCodecs.VAR_INT, PlayAnimPayload::mode,
            PlayAnimPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
