package com.kimetsu.eternalnight.character;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;
import com.kimetsu.eternalnight.progression.Progression;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Character Core: the one server-side door to a player's character.
 *
 * <p>Holds identity (player UUID, character id), faction / rank / lives,
 * level / EXP / stats, mastery / skill unlocks, injuries / safe time, and the
 * life cycle (create, death, rebirth, reset). Other systems read and change a
 * character only through here; {@link CharacterStorage} is the file layer
 * under it ({@code <world>/data/kimetsu/characters.json}, save v2).</p>
 *
 * <p>Server thread only. The client never writes; it gets a copy through
 * {@link Progression#sync}.</p>
 */
public final class CharacterCore {

    public enum CreateResult { CREATED, ALREADY_EXISTS, FAILED }

    private CharacterCore() {
    }

    // ---------------------------------------------------------------------
    // Read
    // ---------------------------------------------------------------------

    public static Optional<CharacterProfile> get(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return server == null ? Optional.empty() : get(server, player.getUUID());
    }

    /** Live character of a player. A read error is logged and treated as "no character". */
    public static Optional<CharacterProfile> get(MinecraftServer server, UUID playerUuid) {
        try {
            return CharacterStorage.find(server, playerUuid);
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.warn("Unable to read KIMETSU character", exception);
            return Optional.empty();
        }
    }

    public static boolean has(ServerPlayer player) {
        return get(player).isPresent();
    }

    // ---------------------------------------------------------------------
    // Life cycle
    // ---------------------------------------------------------------------

    /**
     * Creates a new character (first one or a rebirth). Starts at level 1 with
     * the faction's rank and lives, no art, and new-character safe time.
     * {@code rebirths} counts the player's ended characters.
     */
    public static CreateResult create(ServerPlayer player, Faction faction) {
        return create(player, faction, null, null);
    }

    /**
     * Same as {@link #create(ServerPlayer, Faction)} with the name and look from
     * the creation screen. Both are checked by the caller ({@link AppearanceSync}).
     */
    public static CreateResult create(ServerPlayer player, Faction faction, String name, Appearance appearance) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return CreateResult.FAILED;
        }
        try {
            if (CharacterStorage.find(server, player.getUUID()).isPresent()) {
                return CreateResult.ALREADY_EXISTS;
            }
            CharacterProfile profile = CharacterProfile.create(player, faction);
            profile.displayName = name;
            profile.appearance = appearance;
            profile.rebirths = CharacterStorage.graveyardOf(server, player.getUUID()).size();
            if (!CharacterStorage.create(server, profile)) {
                return CreateResult.ALREADY_EXISTS;
            }
            KIMETSUETERNALNIGHT.LOGGER.info("KIMETSU character created: {} {} (rebirth #{})",
                    player.getName().getString(), faction, profile.rebirths);
            return CreateResult.CREATED;
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to create KIMETSU character", exception);
            return CreateResult.FAILED;
        }
    }

    /**
     * Ends the character on faction reset: it goes to the graveyard and the
     * player picks a faction again. Returns false when there was no character
     * or the save failed (nothing changed then).
     */
    public static boolean reset(ServerPlayer player) {
        return retire(player, CharacterProfile.STATUS_RESET);
    }

    private static boolean retire(ServerPlayer player, String status) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return false;
        }
        try {
            boolean retired = CharacterStorage.retire(server, player.getUUID(), status);
            if (retired) {
                AppearanceSync.broadcast(player); // back to the account name and skin
            }
            return retired;
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to end KIMETSU character", exception);
            return false;
        }
    }

    // ---------------------------------------------------------------------
    // Death, lives, rebirth, safe time
    // ---------------------------------------------------------------------

    /** Players whose character ended on death: open the faction screen when they respawn. */
    private static final Set<UUID> PENDING_REBIRTH = new HashSet<>();

    /** Call after {@link Progression#register()} so kill XP still sees the victim's level. */
    public static void register() {
        LimbSync.register();
        AppearanceSync.register();

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                onDeath(player);
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) {
                return;
            }
            if (PENDING_REBIRTH.remove(newPlayer.getUUID())) {
                promptRebirth(newPlayer);
            } else {
                healInjuries(newPlayer); // D-016: arms grow back on respawn
            }
            LimbSync.broadcast(newPlayer, false);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (!blocked && damageTaken > 0.0F && entity instanceof ServerPlayer victim && victim.isAlive()
                    && source.getEntity() instanceof ServerPlayer attacker && attacker != victim) {
                rollSever(attacker, victim);
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> {
            ServerPlayer player = handler.player;
            if (PENDING_REBIRTH.remove(player.getUUID()) && !has(player)) {
                promptRebirth(player);
            }
        }));

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING_REBIRTH.clear());

        // Tin 2026-12-03: items never drop on death (normal death and permadeath).
        // Forced at world start and again right before any player dies (before drops),
        // so an admin toggle cannot make items fall.
        ServerLifecycleEvents.SERVER_STARTED.register(CharacterCore::forceKeepInventory);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && player.level().getServer() != null) {
                forceKeepInventory(player.level().getServer());
            }
            return true;
        });
    }

    /**
     * Every death costs one life (any cause). A death with no lives left ends the
     * character for good: it moves to the graveyard (status DEAD) and the player
     * starts a new one at level 1 (Tin, 2026-12-03). Safe time is on hold.
     */
    static void onDeath(ServerPlayer player) {
        Optional<CharacterProfile> found = get(player);
        if (found.isEmpty()) {
            return;
        }
        CharacterProfile profile = found.get();
        MinecraftServer server = player.level().getServer();
        profile.deaths++;

        switch (DeathRules.outcome(profile.lives)) {
            case LOSE_LIFE -> {
                profile.lives--;
                save(server);
                player.displayClientMessage(Component.translatableWithFallback("kimetsu.core.death_life",
                        "You lost a life. Lives left: %s", profile.lives), false);
            }
            case PERMADEATH -> {
                if (retire(player, CharacterProfile.STATUS_DEAD)) {
                    PENDING_REBIRTH.add(player.getUUID());
                    KIMETSUETERNALNIGHT.LOGGER.info("KIMETSU character died for good: {} ({} Lv {})",
                            player.getName().getString(), profile.faction, profile.level);
                    player.displayClientMessage(Component.translatableWithFallback("kimetsu.core.permadeath",
                            "Your character is dead for good. Choose a new path after respawn."), false);
                } else {
                    save(server); // keep the death count even if the move failed
                }
            }
        }
    }

    /**
     * 1% critical on a hit between two characters: one of the target's arms is
     * cut off (human one arm max, demon both). Stored as an injury until respawn.
     */
    static void rollSever(ServerPlayer attacker, ServerPlayer victim) {
        if (!has(attacker)) {
            return;
        }
        Optional<CharacterProfile> found = get(victim);
        if (found.isEmpty()) {
            return;
        }
        if (!InjuryRules.rollCrit(java.util.concurrent.ThreadLocalRandom.current(), InjuryRules.critChance())) {
            return;
        }
        sever(victim, attacker);
    }

    /**
     * Cuts off one of the victim's arms now (admin command, or after a critical).
     * {@code attacker} may be null. Returns false when no arm can be cut.
     */
    public static boolean sever(ServerPlayer victim, ServerPlayer attacker) {
        Optional<CharacterProfile> found = get(victim);
        if (found.isEmpty()) {
            return false;
        }
        CharacterProfile profile = found.get();
        String arm = InjuryRules.armToSever(profile.faction, profile.injuries, LimbSync.offArm(victim),
                java.util.concurrent.ThreadLocalRandom.current());
        if (arm == null) {
            return false;
        }
        profile.injuries.add(new CharacterProfile.Injury(InjuryRules.SEVERED_ARM, arm, System.currentTimeMillis()));
        save(victim.level().getServer());

        var level = (net.minecraft.server.level.ServerLevel) victim.level();
        LimbSync.onSevered(victim, arm);
        com.kimetsu.eternalnight.sound.KimetsuSounds.play(level, victim,
                com.kimetsu.eternalnight.sound.KimetsuSounds.SWORD_HIT_CRIT, 1.0F, 0.8F);

        Component part = Component.translatableWithFallback("kimetsu.core.part." + arm,
                LEFT_ARM_NAME.equals(arm) ? "left arm" : "right arm");
        victim.displayClientMessage(Component.translatableWithFallback("kimetsu.core.severed_self",
                "Critical! Your %s was cut off.", part), false);
        if (attacker != null) {
            attacker.displayClientMessage(Component.translatableWithFallback("kimetsu.core.severed_other",
                    "Critical! You cut off %s's %s.", victim.getName(), part), false);
        }
        KIMETSUETERNALNIGHT.LOGGER.info("KIMETSU sever: {} cut {}'s {}",
                attacker == null ? "admin" : attacker.getName().getString(), victim.getName().getString(), arm);
        return true;
    }

    private static final String LEFT_ARM_NAME = InjuryRules.LEFT_ARM;

    private static void healInjuries(ServerPlayer player) {
        get(player).ifPresent(profile -> {
            if (!profile.injuries.isEmpty()) {
                profile.injuries.clear();
                save(player.level().getServer());
                player.displayClientMessage(Component.translatableWithFallback("kimetsu.core.healed",
                        "Your body is whole again."), false);
            }
        });
    }

    private static void forceKeepInventory(MinecraftServer server) {
        var rule = server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        if (!rule.get()) {
            rule.set(true, server);
            KIMETSUETERNALNIGHT.LOGGER.info("KIMETSU: keepInventory forced on (items stay on death)");
        }
    }

    private static void promptRebirth(ServerPlayer player) {
        player.displayClientMessage(Component.translatableWithFallback("kimetsu.core.rebirth",
                "A new life begins. Choose your faction."), false);
        ServerPlayNetworking.send(player, OpenFactionScreenPayload.INSTANCE);
    }

    // ---------------------------------------------------------------------
    // Write
    // ---------------------------------------------------------------------

    /**
     * Changes the live character, saves, re-applies stat attributes and syncs
     * the owner's book. Returns false when there is no character.
     */
    public static boolean update(ServerPlayer player, Consumer<CharacterProfile> change) {
        Optional<CharacterProfile> found = get(player);
        if (found.isEmpty()) {
            return false;
        }
        CharacterProfile profile = found.get();
        change.accept(profile);
        profile.normalize();
        save(player.level().getServer());
        Progression.refresh(player);
        return true;
    }

    /** Writes every character after an in-place change. Errors are logged. */
    public static void save(MinecraftServer server) {
        if (server == null) {
            return;
        }
        try {
            CharacterStorage.save(server);
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to save KIMETSU character", exception);
        }
    }
}
