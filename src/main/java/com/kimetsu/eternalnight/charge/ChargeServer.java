package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.player.FormCooldowns;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of hold-to-charge forms.
 *
 * <p>Key down sends {@link ChargeInputPayload#START}: the server checks sword,
 * faction, cooldown and the action lock ({@link ActionServer#beginCharge}),
 * then starts timing on its own clock. Key up sends the normal
 * {@code use_form}; the form reads how long it was held with
 * {@link #consume}. Held to {@code charge.hold_limit_ticks} the form fires by
 * itself. While charging the player is slowed, cannot melee, guard or use
 * another form; a hit takes charge away, a stagger (perfect block) breaks it.</p>
 */
public final class ChargeServer implements ModInitializer {

    private static final ResourceLocation SLOW_ID = KIMETSUETERNALNIGHT.id("charge_slow");
    private static final double FX_DISTANCE_SQR = 80.0D * 80.0D;

    private static final class Charge {
        final int form;
        final ChargeSpec spec;
        final ServerLevel level;
        long start;
        boolean fullCued;

        Charge(int form, ChargeSpec spec, ServerLevel level, long start) {
            this.form = form;
            this.spec = spec;
            this.level = level;
            this.start = start;
        }
    }

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static final Map<UUID, Integer> LAST_HELD = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(ChargeInputPayload.TYPE, ChargeInputPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ChargeFxPayload.TYPE, ChargeFxPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ChargeInputPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            MinecraftServer server = player.level().getServer();
            if (server != null) {
                server.execute(() -> onInput(player, payload));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(ChargeServer::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> drop(handler.player));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                cancel(player);
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseTaken, taken, blocked) -> {
            if (entity instanceof ServerPlayer player && taken > 0.0F && source.getEntity() != null
                    && source.getEntity() != player) {
                onHit(player);
            }
        });
        KIMETSUETERNALNIGHT.LOGGER.info("[charge] hold-to-charge forms ready");
    }

    // ------------------------------------------------------------------ input

    private static void onInput(ServerPlayer player, ChargeInputPayload payload) {
        if (payload.action() == ChargeInputPayload.CANCEL) {
            if (CHARGES.containsKey(player.getUUID())) {
                cancel(player);
            }
            return;
        }
        ChargeSpec spec = ChargeRules.spec(payload.formId());
        if (spec == null || CHARGES.containsKey(player.getUUID())) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        boolean ok = AbilityHandler.canUseForm(player, payload.formId())
                && FormCooldowns.isReady(player.getUUID(), payload.formId(), now)
                && ActionServer.beginCharge(player, payload.formId(), spec.holdLimitTicks());
        if (!ok) {
            // Tell the client to drop its predicted charge (bar, pose).
            ServerPlayNetworking.send(player, new ChargeFxPayload(player.getId(), payload.formId(), 0, false));
            return;
        }
        CHARGES.put(player.getUUID(), new Charge(payload.formId(), spec, level, now));
        setSlow(player, spec.moveSlow());
        player.setSprinting(false);
        if (spec.charges()) {
            int id = payload.formId();
            KimetsuSounds.play(level, player, com.kimetsu.eternalnight.ability.SkillIds.isFlame(id) ? KimetsuSounds.CHARGE_START_FLAME
                    : com.kimetsu.eternalnight.ability.SkillIds.isThread(id) ? KimetsuSounds.CHARGE_START_THREAD
                    : KimetsuSounds.CHARGE_START_WATER, 0.9F, 1.0F);
        }
        broadcast(player, new ChargeFxPayload(player.getId(), payload.formId(), 0, true));
    }

    // ------------------------------------------------------------------ tick

    private static void tick(MinecraftServer server) {
        if (CHARGES.isEmpty()) {
            return;
        }
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        for (ServerPlayer player : players) {
            Charge charge = CHARGES.get(player.getUUID());
            if (charge == null) {
                continue;
            }
            // Any item (or none) may be held: swapping the hand no longer cancels a hold.
            if (!player.isAlive() || player.isRemoved() || player.level() != charge.level) {
                cancel(player);
                continue;
            }
            long now = charge.level.getGameTime();
            int held = (int) (now - charge.start);

            if (charge.spec.charges() && charge.form == DeadCalm.FORM) {
                DeadCalm.chargeTick(charge.level, player, charge.spec, held);
            }
            if (charge.spec.charges() && charge.form == com.kimetsu.eternalnight.ability.thread.AyameKago.FORM) {
                com.kimetsu.eternalnight.ability.thread.AyameKago.chargeTick(charge.level, player, charge.spec, held);
            }
            if (charge.spec.charges() && !charge.fullCued && charge.spec.full(held)) {
                charge.fullCued = true;
                // The charger hears the UI "full" cue (ClientSfx.chargeBar); others hear the world one.
                KimetsuSounds.at(charge.level, player, player.getX(), player.getY(), player.getZ(),
                        KimetsuSounds.CHARGE_FULL, 1.0F, 1.0F);
                KimetsuSounds.play(charge.level, player, com.kimetsu.eternalnight.ability.SkillIds.isFlame(charge.form)
                        ? KimetsuSounds.FLAME_IGNITE : com.kimetsu.eternalnight.ability.SkillIds.isThread(charge.form)
                        ? KimetsuSounds.THREAD_CAST : KimetsuSounds.WATER_SPLASH, 0.7F, 1.2F);
            }
            if (held >= charge.spec.holdLimitTicks()) {
                ActionServer.releaseCharge(player, charge.form);
                if (CHARGES.containsKey(player.getUUID())) {
                    cancel(player); // the cast was refused (e.g. stagger the same tick)
                }
            }
        }
    }

    // ------------------------------------------------------------------ queries

    /**
     * Called right before any form casts (all checks passed): the hold ends.
     * Remembers how long it was held for {@link #heldTicks}.
     */
    public static void onCast(ServerPlayer player, int formId) {
        Charge charge = CHARGES.remove(player.getUUID());
        if (charge == null) {
            LAST_HELD.remove(player.getUUID());
            return;
        }
        setSlow(player, 0.0D);
        if (charge.form == formId && charge.spec.charges()) {
            double power = charge.spec.power((int) Math.max(0L, charge.level.getGameTime() - charge.start));
            if (power > 0.15D) {
                KimetsuSounds.play(charge.level, player, KimetsuSounds.CHARGE_RELEASE,
                        (float) (0.5D + 0.6D * power), (float) (1.1D - 0.2D * power));
            }
        }
        LAST_HELD.put(player.getUUID(), charge.form == formId
                ? (int) Math.max(0L, charge.level.getGameTime() - charge.start) : 0);
    }

    /**
     * How many ticks the form being cast now was held (server clock), or 0
     * for a tap / a buffered press. Read inside the form's {@code cast}.
     */
    public static int heldTicks(ServerPlayer player) {
        Integer held = LAST_HELD.remove(player.getUUID());
        return held == null ? 0 : held;
    }

    public static boolean isCharging(ServerPlayer player) {
        return CHARGES.containsKey(player.getUUID());
    }

    // ------------------------------------------------------------------ interrupts

    /** Hit while charging: lose some charge (it never goes below zero). */
    private static void onHit(ServerPlayer player) {
        Charge charge = CHARGES.get(player.getUUID());
        if (charge == null || charge.spec.hitPenaltyTicks() <= 0) {
            return;
        }
        long now = charge.level.getGameTime();
        charge.start = Math.min(now, charge.start + charge.spec.hitPenaltyTicks());
        charge.fullCued = charge.spec.full((int) (now - charge.start));
        broadcast(player, new ChargeFxPayload(player.getId(), charge.form, (int) (now - charge.start), true));
    }

    /** Stagger (perfect block): the charge breaks. The action lock is handled by the caller. */
    public static void interrupt(ServerPlayer player) {
        Charge charge = CHARGES.remove(player.getUUID());
        if (charge != null) {
            setSlow(player, 0.0D);
            broadcast(player, new ChargeFxPayload(player.getId(), charge.form, 0, false));
        }
    }

    /** Ends a charge without casting and frees the player. */
    public static void cancel(ServerPlayer player) {
        Charge charge = CHARGES.remove(player.getUUID());
        setSlow(player, 0.0D);
        ActionServer.cancelCharge(player);
        if (charge != null) {
            broadcast(player, new ChargeFxPayload(player.getId(), charge.form, 0, false));
        }
    }

    private static void drop(ServerPlayer player) {
        CHARGES.remove(player.getUUID());
        LAST_HELD.remove(player.getUUID());
        setSlow(player, 0.0D);
    }

    // ------------------------------------------------------------------ helpers

    private static void setSlow(ServerPlayer player, double amount) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(SLOW_ID);
        if (amount > 0.0D) {
            speed.addTransientModifier(new AttributeModifier(SLOW_ID, -amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void broadcast(ServerPlayer player, ChargeFxPayload payload) {
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player && watcher.distanceToSqr(player) <= FX_DISTANCE_SQR) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }
}
