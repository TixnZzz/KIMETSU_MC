package com.kimetsu.eternalnight.sheath;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.guard.GuardServer;
import com.kimetsu.eternalnight.inventory.WeaponSlot;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Combat mode and the saya at the hip (server side, the authority).
 *
 * <p>A player with a Nichirin blade in the hand slot ({@link WeaponSlot})
 * wears it sheathed at the left hip. Combat mode starts the tick they swing
 * (attack or a sword form), raise their guard, hold a form, or take a hit from
 * a living attacker, and ends {@link #COMBAT_TIMEOUT} ticks after the last of
 * these. Drawing costs no time: a swing that starts combat is itself the draw
 * (iaido), so a sheathed player is never slower in PvP. Only a draw caused by
 * being hit plays the separate 0.3 s draw motion, and that is cosmetic.</p>
 *
 * <p>Clients get a {@link SheathPayload} on every change, and when they start
 * tracking a player.</p>
 */
public final class SheathServer implements ModInitializer {

    /** Six seconds without fighting puts the blade away. */
    public static final int COMBAT_TIMEOUT = 120;

    private static final Map<UUID, Integer> LAST_COMBAT = new HashMap<>();
    private static final Map<UUID, Boolean> DRAWN = new HashMap<>();
    private static final Map<UUID, Integer> HURT_AT = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SheathPayload.TYPE, SheathPayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tick(player);
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer player && source.getEntity() instanceof LivingEntity attacker
                    && attacker != player) {
                HURT_AT.put(player.getUUID(), player.tickCount);
            }
        });
        EntityTrackingEvents.START_TRACKING.register((target, watcher) -> {
            if (target instanceof ServerPlayer player && isDrawn(player)) {
                ServerPlayNetworking.send(watcher, new SheathPayload(player.getId(), true, false));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            LAST_COMBAT.remove(id);
            DRAWN.remove(id);
            HURT_AT.remove(id);
        });
        KIMETSUETERNALNIGHT.LOGGER.info("[sheath] saya at the hip ready");
    }

    /** True while the player's blade is out (combat mode). */
    public static boolean isDrawn(ServerPlayer player) {
        return DRAWN.getOrDefault(player.getUUID(), false);
    }

    private static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        boolean drawn = isDrawn(player);
        if (!WeaponSlot.hasSword(player) || !player.isAlive()) {
            if (drawn) {
                set(player, false, false);
            }
            return;
        }
        boolean hurt = HURT_AT.containsKey(id) && player.tickCount - HURT_AT.get(id) <= 1;
        boolean acting = player.swinging || GuardServer.isGuarding(player) || ChargeServer.isCharging(player);
        if (acting || hurt) {
            LAST_COMBAT.put(id, player.tickCount);
            if (!drawn) {
                // Swing / guard / hold already show the blade coming out; only a hit gets the draw motion.
                set(player, true, !acting);
            }
            return;
        }
        Integer last = LAST_COMBAT.get(id);
        if (drawn && (last == null || player.tickCount - last > COMBAT_TIMEOUT || player.tickCount < last)) {
            set(player, false, true);
        }
    }

    private static void set(ServerPlayer player, boolean drawn, boolean animate) {
        DRAWN.put(player.getUUID(), drawn);
        // Iaido: the blade leaves the saya with a ring; going back ends on the tsuba click.
        if (player.isAlive() && WeaponSlot.hasSword(player)) {
            KimetsuSounds.play(player.level(), player, drawn ? KimetsuSounds.SHEATH_DRAW : KimetsuSounds.SHEATH_SHEATHE,
                    drawn && !animate ? 0.8F : 1.0F, 1.0F);
        }
        SheathPayload payload = new SheathPayload(player.getId(), drawn, animate);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }
}
