package com.kimetsu.eternalnight.pvp;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.guard.GuardServer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of the PvP action rules (anti-spam, skill lock, buffer, stagger cut).
 *
 * <p>Hooked in from outside by mixins so the ability, guard and vanilla code
 * stay untouched: {@code AbilityHandler.use} (gate + cast),
 * {@code ServerPlayer.attack} (melee), the form step schedulers (cut), and
 * {@code GuardServer} (no guard while locked, stagger = interrupt).</p>
 */
public final class ActionServer implements ModInitializer {

    private static final Map<UUID, ActionState> STATES = new HashMap<>();
    private static final Map<UUID, Long> LAST_RATE_LOG = new HashMap<>();

    /** True while a buffered press is replayed: it is not a new packet. */
    private static boolean replaying;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(ActionStatePayload.TYPE, ActionStatePayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(ActionServer::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            STATES.remove(handler.player.getUUID());
            LAST_RATE_LOG.remove(handler.player.getUUID());
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                reset(player);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> reset(newPlayer));

        ActionConfig.get();
        KIMETSUETERNALNIGHT.LOGGER.info("[pvp] action lock, melee gate and input buffer ready");
    }

    private static ActionState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new ActionState());
    }

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    public static boolean isLocked(ServerPlayer player) {
        ActionState state = STATES.get(player.getUUID());
        return state != null && state.locked(now(player));
    }

    // ------------------------------------------------------------------ skill

    /** {@code AbilityHandler.use} HEAD: may this request go on to the normal checks? */
    public static boolean gateSkill(ServerPlayer player, int formId) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (GuardServer.isGuarding(player)) {
            // Lower the guard first: a skill never cancels a guard (or the reverse).
            return false;
        }
        ActionState state = state(player);
        long now = now(player);
        ActionState.SkillResult result = state.requestSkill(now, formId, ActionConfig.get(), replaying);
        switch (result) {
            case ALLOW:
                return true;
            case RATE_LIMITED:
                logRate(player, now);
                return false;
            default:
                sync(player, state);
                return false;
        }
    }

    /** {@code AbilityHandler.use} right before {@code form.cast}: the skill really starts. */
    public static void onSkillCast(ServerPlayer player, int formId) {
        ChargeServer.onCast(player, formId);
        ActionState state = state(player);
        state.onSkillCast(now(player), formId, ActionConfig.get());
        sync(player, state);
    }

    // ------------------------------------------------------------------ charge

    /** A charge key went down: may the player start holding this form now? */
    public static boolean beginCharge(ServerPlayer player, int formId, int holdLimitTicks) {
        if (!player.isAlive() || player.isSpectator() || GuardServer.isGuarding(player)) {
            return false;
        }
        ActionState state = state(player);
        boolean ok = state.beginCharge(now(player), formId, holdLimitTicks);
        sync(player, state);
        return ok;
    }

    /** The charge ended without a cast. */
    public static void cancelCharge(ServerPlayer player) {
        ActionState state = STATES.get(player.getUUID());
        if (state != null && state.chargeForm() != 0) {
            state.cancelCharge(now(player));
            sync(player, state);
        }
    }

    /** Held to the limit: the server releases the form itself (not a new packet, no rate count). */
    public static void releaseCharge(ServerPlayer player, int formId) {
        replaying = true;
        try {
            AbilityHandler.use(player, formId);
        } finally {
            replaying = false;
        }
    }

    // ------------------------------------------------------------------ melee

    /** {@code ServerPlayer.attack} HEAD: false = the hit is dropped. */
    public static boolean gateMelee(ServerPlayer player) {
        if (player.isSpectator()) {
            return true;
        }
        ActionConfig cfg = ActionConfig.get();
        double charge = player.getAttackStrengthScale(cfg.meleeChargeToleranceTicks());
        ActionState state = state(player);
        boolean allowed = state.requestMelee(now(player), charge, cfg) == ActionState.MeleeResult.ALLOW;
        if (allowed) {
            meleeAllowed++;
        } else {
            meleeDropped++;
        }
        return allowed;
    }

    /** Totals since start, for the dev self test and debugging. */
    public static int meleeAllowed;
    public static int meleeDropped;

    /** Read-only view for the dev self test. */
    public static ActionState peek(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }

    // ------------------------------------------------------------------ interrupts

    /** The player was staggered by a perfect block. */
    public static void onStaggered(ServerPlayer player) {
        ActionState state = state(player);
        ChargeServer.interrupt(player);
        boolean cut = state.stagger(now(player), ActionConfig.get());
        if (cut) {
            KIMETSUETERNALNIGHT.LOGGER.debug("[pvp] {} skill cut by stagger", player.getName().getString());
        }
        sync(player, state);
    }

    /**
     * Wraps a later step of a form: it runs only if the caster's skill was not
     * cut in between (stagger, death). Steps queued by non-players run as is.
     */
    public static Runnable guardStep(ServerPlayer player, Runnable step) {
        ActionState state = state(player);
        int epoch = state.epoch();
        return () -> {
            if (state.epoch() == epoch) {
                step.run();
            }
        };
    }

    private static void reset(ServerPlayer player) {
        ActionState state = STATES.get(player.getUUID());
        if (state != null) {
            state.reset();
            sync(player, state);
        }
    }

    // ------------------------------------------------------------------ tick

    private static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ActionState state = STATES.get(player.getUUID());
            if (state == null || state.pendingForm() == 0) {
                continue;
            }
            int form = state.takeDue(now(player));
            if (form == 0) {
                continue;
            }
            replaying = true;
            try {
                AbilityHandler.use(player, form);
            } finally {
                replaying = false;
            }
            sync(player, state);
        }
    }

    private static void sync(ServerPlayer player, ActionState state) {
        long now = now(player);
        ServerPlayNetworking.send(player, new ActionStatePayload(state.kind(now).ordinal(),
                state.lockRemaining(now), state.lockTotal(), state.skillWait(now), state.pendingForm()));
    }

    private static void logRate(ServerPlayer player, long now) {
        Long last = LAST_RATE_LOG.get(player.getUUID());
        if (last == null || now - last >= 20L * 60L) {
            LAST_RATE_LOG.put(player.getUUID(), now);
            KIMETSUETERNALNIGHT.LOGGER.info("[pvp] use_form rate limit hit by {} (extra presses dropped)",
                    player.getName().getString());
        }
    }
}
