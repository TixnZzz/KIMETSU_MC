package com.kimetsu.eternalnight.pvp;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the player only: their action lock, for the HUD bar and the
 * client-side input gate. Display and prediction only; the server re-checks.
 *
 * @param kind          {@link ActionState.Kind} ordinal
 * @param lockRemaining ticks until melee/guard are free
 * @param lockTotal     full lock length (bar scale)
 * @param skillWait     ticks until the next skill may start (lock + global cooldown)
 * @param pendingForm   buffered form, 0 = none
 */
public record ActionStatePayload(int kind, int lockRemaining, int lockTotal, int skillWait, int pendingForm)
        implements CustomPacketPayload {

    public static final Type<ActionStatePayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("action_state"));

    public static final StreamCodec<FriendlyByteBuf, ActionStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionStatePayload::kind,
            ByteBufCodecs.VAR_INT, ActionStatePayload::lockRemaining,
            ByteBufCodecs.VAR_INT, ActionStatePayload::lockTotal,
            ByteBufCodecs.VAR_INT, ActionStatePayload::skillWait,
            ByteBufCodecs.VAR_INT, ActionStatePayload::pendingForm,
            ActionStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
