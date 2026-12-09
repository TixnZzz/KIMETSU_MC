package com.kimetsu.eternalnight.client.limb;

import com.kimetsu.eternalnight.character.LimbSync;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side of severed arms: keeps each player's arm mask (from the server),
 * hides those arms on the model (mixins) and draws the flying {@code SeveredLimb}.
 */
public final class LimbClient implements ClientModInitializer {

    private static final Map<Integer, Integer> MASKS = new HashMap<>();

    /** bit0 = right arm gone, bit1 = left arm gone. */
    public static int mask(int entityId) {
        return MASKS.getOrDefault(entityId, 0);
    }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LimbSync.LimbStatePayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.mask() == 0) {
                        MASKS.remove(payload.entityId());
                    } else {
                        MASKS.put(payload.entityId(), payload.mask());
                    }
                }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MASKS.clear());
        EntityRendererRegistry.register(LimbSync.LIMB_TYPE, SeveredLimbRenderer::new);
    }
}
