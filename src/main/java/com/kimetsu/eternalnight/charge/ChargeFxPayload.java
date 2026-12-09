package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: player {@code casterId} is charging form {@code formId}
 * ({@code active}), already {@code charged} ticks in. Sent when a charge
 * starts, loses ticks to a hit, or stops without a cast. Clients grow the
 * ring and the HUD bar themselves; the release is the form's normal
 * {@code ability_fx} event (that also ends the charge on clients).
 */
public record ChargeFxPayload(int casterId, int formId, int charged, boolean active) implements CustomPacketPayload {

    public static final Type<ChargeFxPayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("charge_fx"));

    public static final StreamCodec<FriendlyByteBuf, ChargeFxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChargeFxPayload::casterId,
            ByteBufCodecs.VAR_INT, ChargeFxPayload::formId,
            ByteBufCodecs.VAR_INT, ChargeFxPayload::charged,
            ByteBufCodecs.BOOL, ChargeFxPayload::active,
            ChargeFxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
