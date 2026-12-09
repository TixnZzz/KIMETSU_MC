package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: a charge key went down ({@link #START}) or the charge is
 * dropped without casting ({@link #CANCEL}, e.g. a screen opened). Releasing
 * the key to cast is a normal {@code use_form}. The server times the charge
 * itself; the client never says how long it held.
 */
public record ChargeInputPayload(int formId, int action) implements CustomPacketPayload {

    public static final int START = 0;
    public static final int CANCEL = 1;

    public static final Type<ChargeInputPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("charge_input"));

    public static final StreamCodec<FriendlyByteBuf, ChargeInputPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChargeInputPayload::formId,
            ByteBufCodecs.VAR_INT, ChargeInputPayload::action,
            ChargeInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
