package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.guard.GuardServer;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of the dash (Q).
 *
 * <p>The client sends only "dash" + the movement keys. The server checks
 * every rule (charges, interval, air limit, guard, skill lock, held form,
 * vanilla states), owns the i-frame window and the short body lock, and tells
 * everyone else to show it. The dasher moves on its own prediction and stops
 * if the server says no.</p>
 *
 * <p>Ties to the other systems are mixins in {@code dash.mixin}: no skill,
 * swing, hold or guard while the dash lock runs, and hits from entities pass
 * through during the i-frames.</p>
 */
public final class DashServer implements ModInitializer {

    private static final Map<UUID, DashState> STATES = new HashMap<>();
    private static final Map<UUID, int[]> RATE = new HashMap<>(); // {second, count}

    /** Totals since start, for the dev self test. */
    public static int accepted;
    public static int refused;
    public static int dodged;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(DashInputPayload.TYPE, DashInputPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DashStatePayload.TYPE, DashStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DashFxPayload.TYPE, DashFxPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(DashInputPayload.TYPE, (payload, context) ->
                context.server().execute(() -> onInput(context.player(), payload)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            STATES.remove(handler.player.getUUID());
            RATE.remove(handler.player.getUUID());
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            DashState state = STATES.get(newPlayer.getUUID());
            if (state != null) {
                state.reset();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(DashServer::tick);

        DashConfig.get();
        KIMETSUETERNALNIGHT.LOGGER.info("[dash] dash (Q) ready, item drop on Q is off");
    }

    private static DashState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new DashState());
    }

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    /** Dash body lock: skills, swings, holds and guard wait for it. */
    public static boolean isDashing(ServerPlayer player) {
        DashState state = STATES.get(player.getUUID());
        return state != null && state.locked(now(player), DashConfig.get());
    }

    // ------------------------------------------------------------------ input

    private static void onInput(ServerPlayer player, DashInputPayload in) {
        DashConfig cfg = DashConfig.get();
        DashState state = state(player);
        long now = now(player);
        int forward = Integer.signum(in.forward());
        int strafe = Integer.signum(in.strafe());
        if (forward == 0 && strafe == 0) {
            forward = cfg.noInputBack() ? -1 : 1;
        }
        boolean ok = allowRate(player, cfg) && canDash(player);
        boolean ground = player.onGround();
        if (ok) {
            ok = state.request(now, ground, cfg) == DashState.Result.OK;
        }
        ServerPlayNetworking.send(player, new DashStatePayload(in.seq(), ok,
                state.charges(now, cfg), state.rechargeRemaining(now, cfg)));
        if (!ok) {
            refused++;
            return;
        }
        accepted++;
        player.causeFoodExhaustion((float) cfg.foodExhaustion());

        boolean sword = GuardServer.holdsSword(player);
        double[] dir = DashFxPayload.worldDir(forward, strafe, player.getYRot());
        int pose = DashFxPayload.dirOf(forward, strafe);
        ServerLevel level = player.level();
        // Two layered sounds (sound guide): a cloth whoosh and a light foot scuff.
        // The dasher plays them locally on the key press, so they are left out here.
        KimetsuSounds.at(level, player, player.getX(), player.getY(), player.getZ(), KimetsuSounds.DASH, 1.0F, 1.0F);
        DashFxPayload fx = new DashFxPayload(player.getId(), DashFxPayload.DASH, pose, sword,
                (float) player.getX(), (float) player.getY(), (float) player.getZ(), (float) dir[0], (float) dir[1]);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, fx);
            }
        }
    }

    private static boolean canDash(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !player.isPassenger() && !player.isFallFlying() && !player.isSwimming()
                && !player.isUsingItem() && !player.getAbilities().flying
                && !GuardServer.isGuarding(player)
                && !ActionServer.isLocked(player)
                && !ChargeServer.isCharging(player);
    }

    private static boolean allowRate(ServerPlayer player, DashConfig cfg) {
        int second = (int) (now(player) / 20);
        int[] bucket = RATE.computeIfAbsent(player.getUUID(), id -> new int[]{second, 0});
        if (bucket[0] != second) {
            bucket[0] = second;
            bucket[1] = 0;
        }
        return ++bucket[1] <= cfg.maxPerSecond();
    }

    private static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            DashState state = STATES.get(player.getUUID());
            if (state != null && player.onGround()) {
                state.landed();
            }
        }
    }

    // ------------------------------------------------------------------ i-frames

    /**
     * {@code LivingEntity.hurtServer} HEAD: true = this hit passes through
     * the dasher. Only hits that come from an entity (swings, arrows, skills)
     * are dodged; falling, fire, void and /kill still hurt.
     */
    public static boolean dodges(ServerLevel level, Entity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer player)) {
            return false;
        }
        DashState state = STATES.get(player.getUUID());
        if (state == null || !state.invulnerable(now(player), DashConfig.get())) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || (source.getEntity() == null && source.getDirectEntity() == null)) {
            return false;
        }
        dodged++;
        KimetsuSounds.at(level, null, player.getX(), player.getY() + 1.0D, player.getZ(), KimetsuSounds.DASH_EVADE, 1.0F, 1.0F);
        DashFxPayload fx = new DashFxPayload(player.getId(), DashFxPayload.DODGE, 0, false,
                (float) player.getX(), (float) player.getY(), (float) player.getZ(), 0.0F, 0.0F);
        ServerPlayNetworking.send(player, fx);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, fx);
            }
        }
        return true;
    }

    /** Read-only view for the dev self test. */
    public static DashState peek(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }
}
