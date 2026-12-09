package com.kimetsu.eternalnight.network;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: remaining cooldown ticks for every form, index 0 = form 1.
 * Display only, the server never trusts the client copy.
 */
public record FormCooldownPayload(int[] remainingTicks) implements CustomPacketPayload {

    public static final Type<FormCooldownPayload> TYPE =
            new Type<>(KIMETSUETERNALNIGHT.id("form_cooldowns"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FormCooldownPayload> CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        int[] remaining = payload.remainingTicks();
                        buffer.writeVarInt(remaining.length);

                        for (int value : remaining) {
                            buffer.writeVarInt(Math.max(0, value));
                        }
                    },
                    buffer -> {
                        int length = buffer.readVarInt();
                        int[] remaining = new int[Math.max(0, Math.min(length, 64))];

                        for (int index = 0; index < remaining.length; index++) {
                            remaining[index] = buffer.readVarInt();
                        }

                        return new FormCooldownPayload(remaining);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
