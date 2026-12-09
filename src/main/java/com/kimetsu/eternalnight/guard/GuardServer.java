package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.anim.PlayerAnimSync;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of blocking and perfect blocking.
 *
 * <p>The client only says "guard key down/up". The server owns the guard
 * state, the perfect window, the damage taken away and the stagger. Every
 * incoming hit on a player passes {@link #onIncomingHit} from
 * {@code guard.mixin.LivingEntityGuardMixin} (pipeline step 7b).</p>
 */
public final class GuardServer implements ModInitializer {

    private static final ResourceLocation SLOW_ID = KIMETSUETERNALNIGHT.id("guard_slow");

    private static final Map<UUID, GuardState> STATES = new HashMap<>();
    private static final Map<UUID, int[]> TOGGLES = new HashMap<>(); // {second, count}

    private static GuardConfig config;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(GuardInputPayload.TYPE, GuardInputPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GuardStatePayload.TYPE, GuardStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GuardFxPayload.TYPE, GuardFxPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(GuardInputPayload.TYPE, (payload, context) ->
                context.server().execute(() -> onInput(context.player(), payload.down())));

        EntityTrackingEvents.START_TRACKING.register((target, watcher) -> {
            if (target instanceof ServerPlayer player) {
                GuardState state = STATES.get(player.getUUID());
                if (state != null && state.guarding()) {
                    ServerPlayNetworking.send(watcher, new GuardStatePayload(player.getId(), state.stance()));
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            STATES.remove(handler.player.getUUID());
            TOGGLES.remove(handler.player.getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(GuardServer::tick);

        config();
        KIMETSUETERNALNIGHT.LOGGER.info("[guard] block and perfect block ready");
    }

    public static GuardConfig config() {
        if (config == null) {
            try {
                config = GuardConfig.load();
            } catch (Exception exception) {
                throw new IllegalStateException("Cannot load " + GuardConfig.RESOURCE, exception);
            }
        }
        return config;
    }

    /** Main-hand sword, same rule as the sword stance animation. */
    public static boolean holdsSword(LivingEntity entity) {
        ItemStack stack = entity.getMainHandItem();
        return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(AbilityHandler.SWORDS));
    }

    public static boolean isGuarding(Entity entity) {
        GuardState state = STATES.get(entity.getUUID());
        return state != null && state.guarding();
    }

    // ------------------------------------------------------------------ input

    private static void onInput(ServerPlayer player, boolean down) {
        GuardState state = STATES.computeIfAbsent(player.getUUID(), id -> new GuardState());
        if (!allowToggle(player)) {
            ServerPlayNetworking.send(player, new GuardStatePayload(player.getId(), state.stance()));
            return;
        }
        long now = player.level().getGameTime();
        boolean changed = down && canGuard(player)
                ? state.press(now, holdsSword(player), config())
                : state.release(now);
        if (changed) {
            if (state.guarding()) {
                KimetsuSounds.play(player.level(), player, KimetsuSounds.GUARD_RAISE, 0.8F, 1.0F);
            }
            onStanceChanged(player, state);
        } else {
            // The client predicts its own pose; tell it the real state when we said no.
            ServerPlayNetworking.send(player, new GuardStatePayload(player.getId(), state.stance()));
        }
    }

    /** Default C2S rate limit (NETWORK_PROTOCOL): extra toggles in a second are dropped. */
    private static boolean allowToggle(ServerPlayer player) {
        int second = (int) (player.level().getGameTime() / 20);
        int[] bucket = TOGGLES.computeIfAbsent(player.getUUID(), id -> new int[]{second, 0});
        if (bucket[0] != second) {
            bucket[0] = second;
            bucket[1] = 0;
        }
        return ++bucket[1] <= config().maxTogglesPerSecond();
    }

    private static boolean canGuard(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !player.isUsingItem() && !player.isFallFlying() && !player.isPassenger()
                && !player.isSwimming();
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            GuardState state = STATES.get(player.getUUID());
            if (state == null || !state.guarding()) {
                continue;
            }
            long now = player.level().getGameTime();
            if (!canGuard(player)) {
                state.release(now);
                onStanceChanged(player, state);
            } else if (state.setSword(holdsSword(player))) {
                onStanceChanged(player, state);
            }
        }
    }

    private static void onStanceChanged(ServerPlayer player, GuardState state) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SLOW_ID);
            if (state.guarding() && config().moveSlow() > 0) {
                speed.addTransientModifier(new AttributeModifier(SLOW_ID, -config().moveSlow(),
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        if (state.guarding()) {
            player.setSprinting(false);
        }
        broadcast(player, new GuardStatePayload(player.getId(), state.stance()));
    }

    // ------------------------------------------------------------------ damage

    /**
     * Pipeline step 7b. Called once per incoming hit on a player, after the
     * vanilla invulnerable/dead checks. Returns how much damage the guard
     * takes away; {@code amount} means the hit is fully negated (perfect).
     */
    public static float onIncomingHit(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer defender)) {
            return 0.0F;
        }
        GuardState state = STATES.get(defender.getUUID());
        if (state == null || !state.guarding()) {
            return 0.0F;
        }
        GuardConfig cfg = config();
        long now = level.getGameTime();
        Vec3 from = source.getSourcePosition();
        boolean blockable = !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && (source.getEntity() != null || source.getDirectEntity() != null) && from != null;
        Vec3 look = Vec3.directionFromRotation(0.0F, defender.getYRot());
        Vec3 to = from == null ? Vec3.ZERO : from.subtract(defender.position());
        boolean frontal = GuardRules.frontal(look.x, look.z, to.x, to.z, cfg.arcDegrees());

        GuardRules.Outcome outcome = GuardRules.resolve(cfg, state, now, frontal, blockable);
        if (outcome == GuardRules.Outcome.NONE) {
            return 0.0F;
        }
        boolean sword = state.sword();
        if (outcome == GuardRules.Outcome.PERFECT) {
            boolean chained = now - state.lastPerfectTick() <= cfg.perfectChainTicks();
            state.onPerfect(now);
            if (!chained) {
                stagger(level, defender, source, cfg);
            }
        }
        feedback(level, defender, outcome, sword, to);
        return GuardRules.absorbed(cfg, sword, outcome, amount);
    }

    /** True if this hit comes from a guarding player: you cannot attack while guarding. */
    public static boolean attackerIsGuarding(DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof ServerPlayer && attacker == source.getDirectEntity() && isGuarding(attacker);
    }

    private static void stagger(ServerLevel level, ServerPlayer defender, DamageSource source, GuardConfig cfg) {
        // Only the one who swung (melee, close): an archer far away is not staggered.
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker
                || attacker.distanceTo(defender) > cfg.staggerMaxDistance()) {
            return;
        }
        int ticks = cfg.staggerTicks();
        attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, cfg.staggerSlownessLevel(), false, false, true));
        attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, cfg.staggerWeaknessLevel(), false, false, true));
        attacker.knockback(cfg.staggerKnockback(), defender.getX() - attacker.getX(), defender.getZ() - attacker.getZ());
        attacker.hurtMarked = true;
        if (attacker instanceof Player player) {
            player.resetAttackStrengthTicker();
        }
        if (attacker instanceof ServerPlayer player) {
            PlayerAnimSync.playOnce(player, "guard.staggered");
        }
    }

    private static void feedback(ServerLevel level, ServerPlayer defender, GuardRules.Outcome outcome,
                                 boolean sword, Vec3 toAttacker) {
        Vec3 dir = new Vec3(toAttacker.x, 0.0D, toAttacker.z);
        dir = dir.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0.0F, defender.getYRot()) : dir.normalize();
        // Contact point: in front of the chest (fist) or the raised blade (sword).
        Vec3 contact = defender.position().add(dir.scale(0.55D)).add(0.0D, sword ? 1.45D : 1.3D, 0.0D);
        boolean perfect = outcome == GuardRules.Outcome.PERFECT;

        // Two layered sounds per hit (VFX guide / sound guide).
        float pitch = 0.92F + level.random.nextFloat() * 0.16F;
        double x = contact.x, y = contact.y, z = contact.z;
        if (perfect) {
            // Clang + long bright ring ("kiiin"): reads as "perfect" without looking.
            KimetsuSounds.at(level, null, x, y, z, KimetsuSounds.GUARD_PARRY, sword ? 1.2F : 0.9F, sword ? 1.0F : 0.85F);
            if (!sword) {
                KimetsuSounds.at(level, null, x, y, z, KimetsuSounds.GUARD_BLOCK_FIST, 1.0F, 1.1F);
            }
        } else if (sword) {
            KimetsuSounds.at(level, null, x, y, z, KimetsuSounds.GUARD_BLOCK, 1.0F, pitch);
        } else {
            KimetsuSounds.at(level, null, x, y, z, KimetsuSounds.GUARD_BLOCK_FIST, 1.0F, pitch);
        }

        broadcast(defender, new GuardFxPayload(defender.getId(),
                perfect ? GuardFxPayload.PERFECT : GuardFxPayload.BLOCK,
                sword ? GuardStatePayload.SWORD : GuardStatePayload.FIST,
                (float) x, (float) y, (float) z, (float) dir.x, (float) dir.z, level.random.nextInt()));
    }

    private static void broadcast(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }
}
