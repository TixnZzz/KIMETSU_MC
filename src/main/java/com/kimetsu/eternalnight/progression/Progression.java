package com.kimetsu.eternalnight.progression;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.io.IOException;
import java.util.Optional;

/**
 * Server side of levels and stats: XP, level ups, point spending, attribute
 * bonuses and sync to the owner's book screen.
 */
public final class Progression {

    private static final ResourceLocation HP_ID = KIMETSUETERNALNIGHT.id("stat_vitality_hp");
    private static final ResourceLocation MOVE_ID = KIMETSUETERNALNIGHT.id("stat_agility_move");
    private static final ResourceLocation ATK_SPEED_ID = KIMETSUETERNALNIGHT.id("stat_agility_attack_speed");
    private static final ResourceLocation ATK_DAMAGE_ID = KIMETSUETERNALNIGHT.id("stat_strength_damage");

    private Progression() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ProfileSyncPayload.TYPE, ProfileSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AllocateStatsPayload.TYPE, AllocateStatsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestProfilePayload.TYPE, RequestProfilePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(AllocateStatsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> allocate(context.player(), payload.add())));

        ServerPlayNetworking.registerGlobalReceiver(RequestProfilePayload.TYPE, (payload, context) ->
                context.server().execute(() -> refresh(context.player())));

        com.kimetsu.eternalnight.ability.SkillArts.register();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> refresh(handler.player)));

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> refresh(newPlayer));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(source.getEntity() instanceof ServerPlayer killer) || killer == entity) {
                return;
            }
            int xp;
            if (entity instanceof ServerPlayer victim) {
                xp = StatBalance.xpForPlayerKill(find(victim).map(p -> p.level).orElse(1));
            } else {
                xp = StatBalance.xpForMobKill(entity.getMaxHealth());
            }
            addXp(killer, xp);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("kimetsu")
                        .then(Commands.literal("xp")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            if (!addXp(player, amount)) {
                                                context.getSource().sendFailure(Component.literal(
                                                        "No KIMETSU character. Use /kimetsu select first."));
                                                return 0;
                                            }
                                            return 1;
                                        })))));
    }

    // ---------------------------------------------------------------------
    // Rules
    // ---------------------------------------------------------------------

    /** Adds XP and handles level ups. Returns false when the player has no character. */
    public static boolean addXp(ServerPlayer player, int amount) {
        Optional<CharacterProfile> found = find(player);
        if (found.isEmpty() || amount <= 0) {
            return false;
        }
        CharacterProfile profile = found.get();
        int before = profile.level;

        if (profile.level < StatBalance.MAX_LEVEL) {
            profile.experience += amount;
            while (profile.level < StatBalance.MAX_LEVEL
                    && profile.experience >= StatBalance.xpToNext(profile.level)) {
                profile.experience -= StatBalance.xpToNext(profile.level);
                profile.level++;
                profile.unspentPoints += StatBalance.POINTS_PER_LEVEL;
            }
            if (profile.level >= StatBalance.MAX_LEVEL) {
                profile.experience = 0;
            }
        }

        if (profile.level > before) {
            int gained = (profile.level - before) * StatBalance.POINTS_PER_LEVEL;
            player.displayClientMessage(Component.literal(
                    "Level up! Lv. " + profile.level + "  (+" + gained + " stat points)"), false);
            KimetsuSounds.play((net.minecraft.server.level.ServerLevel) player.level(), player, KimetsuSounds.UI_LEVEL_UP, 1.0F, 1.0F);
        } else {
            player.displayClientMessage(Component.literal("+" + amount + " XP"), true);
        }

        save(player);
        sync(player, profile);
        return true;
    }

    /** Spends points. Rejects the whole request if anything is off. */
    public static void allocate(ServerPlayer player, int[] add) {
        Optional<CharacterProfile> found = find(player);
        if (found.isEmpty() || add == null || add.length != StatType.COUNT) {
            return;
        }
        CharacterProfile profile = found.get();

        int total = 0;
        for (StatType stat : StatType.values()) {
            int value = add[stat.ordinal()];
            if (value < 0 || profile.getStat(stat) + value > StatBalance.HARD_CAP) {
                sync(player, profile);
                return;
            }
            total += value;
        }
        if (total == 0 || total > profile.unspentPoints) {
            sync(player, profile);
            return;
        }

        for (StatType stat : StatType.values()) {
            profile.setStat(stat, profile.getStat(stat) + add[stat.ordinal()]);
        }
        profile.unspentPoints -= total;

        save(player);
        applyAttributes(player, profile);
        sync(player, profile);
    }

    /** Re-reads the profile, fixes old data, applies bonuses and syncs. */
    public static void refresh(ServerPlayer player) {
        Optional<CharacterProfile> found = find(player);
        if (found.isEmpty()) {
            clearAttributes(player);
            ServerPlayNetworking.send(player, ProfileSyncPayload.NONE);
            return;
        }
        CharacterProfile profile = found.get();
        if (profile.normalize()) {
            save(player);
        }
        applyAttributes(player, profile);
        sync(player, profile);
    }

    // ---------------------------------------------------------------------
    // Attributes
    // ---------------------------------------------------------------------

    public static void applyAttributes(ServerPlayer player, CharacterProfile profile) {
        set(player, Attributes.MAX_HEALTH, HP_ID,
                StatBalance.bonusMaxHealth(profile.vitality), AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, MOVE_ID,
                StatBalance.bonusMoveSpeed(profile.agility), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.ATTACK_SPEED, ATK_SPEED_ID,
                StatBalance.bonusAttackSpeed(profile.agility), AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, ATK_DAMAGE_ID,
                StatBalance.bonusAttackDamage(profile.strength, profile.technique),
                AttributeModifier.Operation.ADD_VALUE);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void clearAttributes(ServerPlayer player) {
        remove(player, Attributes.MAX_HEALTH, HP_ID);
        remove(player, Attributes.MOVEMENT_SPEED, MOVE_ID);
        remove(player, Attributes.ATTACK_SPEED, ATK_SPEED_ID);
        remove(player, Attributes.ATTACK_DAMAGE, ATK_DAMAGE_ID);
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id,
                            double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (Math.abs(amount) < 1.0E-6) {
            instance.removeModifier(id);
            return;
        }
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    private static void remove(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    // ---------------------------------------------------------------------
    // Storage and sync
    // ---------------------------------------------------------------------

    /** Same as {@link com.kimetsu.eternalnight.character.CharacterCore#get(ServerPlayer)}. */
    public static Optional<CharacterProfile> find(ServerPlayer player) {
        return com.kimetsu.eternalnight.character.CharacterCore.get(player);
    }

    private static void save(ServerPlayer player) {
        com.kimetsu.eternalnight.character.CharacterCore.save(player.level().getServer());
    }

    public static void sync(ServerPlayer player, CharacterProfile profile) {
        ServerPlayNetworking.send(player, new ProfileSyncPayload(
                true,
                profile.characterName() == null ? player.getName().getString() : profile.characterName(),
                profile.faction == null ? "" : profile.faction,
                profile.rank == null ? "" : profile.rank,
                profile.lives,
                profile.level,
                profile.experience,
                StatBalance.xpToNext(profile.level),
                profile.unspentPoints,
                profile.statArray(),
                profile.art()
        ));
    }
}
