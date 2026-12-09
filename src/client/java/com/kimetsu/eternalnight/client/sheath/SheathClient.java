package com.kimetsu.eternalnight.client.sheath;

import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.client.charge.ChargeClient;
import com.kimetsu.eternalnight.client.guard.GuardAnimLayer;
import com.kimetsu.eternalnight.guard.GuardStatePayload;
import com.kimetsu.eternalnight.inventory.WeaponSlot;
import com.kimetsu.eternalnight.sheath.SheathPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side of the saya at the hip (server: {@code sheath/SheathServer}).
 *
 * <p>Keeps, per player, whether their Nichirin blade is drawn and since when,
 * and answers {@link #bladeInHand}: what the hand, the sword stance and the
 * {@link SheathLayer} should show this frame. A swing, a raised guard or a
 * held form always shows the blade in hand at once (no waiting for the
 * server), so drawing never looks or plays late.</p>
 */
public final class SheathClient implements ClientModInitializer {

    /** Draw motion: the hand reaches the tsuka, then the blade is in hand. */
    public static final float DRAW_GRAB = 0.1F;
    /** Sheathe motion: the blade slides home at this time, then shows in the saya. */
    public static final float SHEATHE_IN = 0.42F;

    private record State(boolean drawn, float since, boolean animated) {
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SheathPayload.TYPE,
                (payload, context) -> onPayload(context.client(), payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> STATES.clear());
        ClientTickEvents.END_CLIENT_TICK.register(SheathClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SheathAutoShot::tick);

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                @SuppressWarnings("unchecked")
                var parent = (net.minecraft.client.renderer.entity.RenderLayerParent<
                        net.minecraft.client.renderer.entity.state.AvatarRenderState, PlayerModel>) (Object) avatarRenderer;
                helper.register(new SheathLayer(parent));
            }
        });
    }

    private static float now() {
        return Util.getMillis() / 1000.0F;
    }

    /** A Nichirin blade in the hand slot: the player wears its saya at the hip. */
    public static boolean wearsSaya(Entity entity) {
        return entity instanceof Player player && WeaponSlot.hasSword(player);
    }

    /** True while the blade is drawn (combat mode), predicted or confirmed. */
    public static boolean isDrawn(Entity entity) {
        State s = STATES.get(entity.getId());
        return s != null && s.drawn;
    }

    /**
     * Whether the blade shows in the hand this frame (else it shows in the saya).
     * Players without a Nichirin blade always keep their item in hand.
     */
    public static boolean bladeInHand(Entity entity) {
        if (!wearsSaya(entity)) {
            return true;
        }
        if (acting((Player) entity)) {
            return true;
        }
        State s = STATES.get(entity.getId());
        if (s == null) {
            return false;
        }
        float t = now() - s.since;
        if (s.drawn) {
            return !s.animated || t >= DRAW_GRAB;
        }
        return s.animated && t < SHEATHE_IN;
    }

    /** A swing, a guard or a held form: the blade is out right now. */
    private static boolean acting(Player player) {
        int id = player.getId();
        return player.swinging || ChargeClient.holds().containsKey(id)
                || GuardAnimLayer.stance(id) != GuardStatePayload.NONE;
    }

    private static void tick(Minecraft client) {
        if (client.level == null) {
            return;
        }
        for (Player player : client.level.players()) {
            if (wearsSaya(player) && acting(player) && !isDrawn(player)) {
                STATES.put(player.getId(), new State(true, now(), false));
            }
        }
        if (client.level.getGameTime() % 100 == 0) {
            STATES.keySet().removeIf(id -> client.level.getEntity(id) == null);
        }
    }

    private static void onPayload(Minecraft client, SheathPayload payload) {
        State old = STATES.get(payload.entityId());
        if (old != null && old.drawn == payload.drawn()) {
            return; // already predicted
        }
        Entity entity = client.level == null ? null : client.level.getEntity(payload.entityId());
        boolean animate = payload.animate() && entity instanceof Player p && !acting(p);
        STATES.put(payload.entityId(), new State(payload.drawn(), now(), animate));
        if (animate) {
            PlayerAnimator.play(entity, payload.drawn() ? "sheath.draw" : "sheath.sheathe");
        }
    }

    /** Dev: force a state without the server (screenshots). */
    public static void devSet(Entity entity, boolean drawn, boolean animate) {
        STATES.put(entity.getId(), new State(drawn, now(), animate));
        if (animate) {
            PlayerAnimator.play(entity, drawn ? "sheath.draw" : "sheath.sheathe");
        }
    }
}
