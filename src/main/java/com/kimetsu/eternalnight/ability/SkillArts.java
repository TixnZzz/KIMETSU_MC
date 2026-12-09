package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.progression.Progression;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.io.IOException;
import java.util.Optional;

/**
 * The one skill art a character knows. Water or Flame Breathing (human) and Thread
 * Blood Demon Art (demon) share skill keys 1..11, so a character holds one art
 * at a time: remove it ({@code none}) before learning another.
 *
 * <p>Every character starts with no art. Ways in: an art scroll, or humans learn a
 * breathing themselves ({@code /kimetsu art learn water|flame}). Breathing forms
 * also need a Nichirin blade in hand ({@code AbilityHandler.holdsNichirin}). Blood Demon Arts are granted by command
 * ({@code /kimetsu art grant <players> thread}, op level 2). Anyone can
 * {@code /kimetsu art remove} or use the book's Remove button. The server decides.</p>
 */
public final class SkillArts {

    public static final String WATER = "water";
    public static final String THREAD = "thread";
    public static final String FLAME = "flame";
    public static final String NONE = "none";

    private SkillArts() {
    }

    /** Which faction may learn the art. */
    public static boolean allowed(String faction, String art) {
        if (WATER.equals(art) || FLAME.equals(art) || SkillIds.isHumanBreathArt(art)) {
            return !Faction.DEMON.name().equals(faction);
        }
        if (THREAD.equals(art) || SkillIds.isDemonArtName(art)) {
            return Faction.DEMON.name().equals(faction);
        }
        return false;
    }

    /** Learned art; no character yet = none (nobody starts with an art). */
    public static String artOf(ServerPlayer player) {
        return Progression.find(player).map(CharacterProfile::art).orElse(NONE);
    }

    public static boolean knows(ServerPlayer player, String art) {
        return art.equals(artOf(player));
    }

    public static void register() {
        com.kimetsu.eternalnight.ability.thread.ThreadClaw.register();
        com.kimetsu.eternalnight.ability.breath.DemonBasic.register();
        ArtScrolls.register();
        com.kimetsu.eternalnight.ability.flame.FlameZone.register();
        com.kimetsu.eternalnight.ability.breath.BreathForms.bootstrap();
        PayloadTypeRegistry.playC2S().register(ArtActionPayload.TYPE, ArtActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ArtActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    if (payload.action() == ArtActionPayload.REMOVE) {
                        remove(context.player());
                    } else if (payload.action() == ArtActionPayload.LEARN) {
                        learnSelf(context.player(), payload.art());
                    }
                }));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("kimetsu")
                        .then(Commands.literal("art")
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    player.displayClientMessage(Component.translatable("kimetsu.art.current",
                                            Component.translatable("kimetsu.art." + artOf(player))), false);
                                    return 1;
                                })
                                .then(Commands.literal("remove").executes(context -> {
                                    remove(context.getSource().getPlayerOrException());
                                    return 1;
                                }))
                                .then(Commands.literal("learn")
                                        .then(Commands.argument("art", StringArgumentType.word())
                                                .suggests((context, builder) -> {
                                                    builder.suggest(WATER);
                                                    builder.suggest(FLAME);
                                                    builder.suggest(THREAD);
                                                    for (String breath : SkillIds.BREATHS) {
                                                        builder.suggest(breath);
                                                    }
                                                    return builder.buildFuture();
                                                })
                                                .executes(context -> {
                                                    learnSelf(context.getSource().getPlayerOrException(),
                                                            StringArgumentType.getString(context, "art"));
                                                    return 1;
                                                })))
                                .then(Commands.literal("grant")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .then(Commands.argument("art", StringArgumentType.word())
                                                        .suggests((context, builder) -> {
                                                            builder.suggest(THREAD);
                                                            builder.suggest(WATER);
                                                            builder.suggest(FLAME);
                                                            for (String breath : SkillIds.BREATHS) {
                                                                builder.suggest(breath);
                                                            }
                                                            return builder.buildFuture();
                                                        })
                                                        .executes(context -> {
                                                            String art = StringArgumentType.getString(context, "art");
                                                            int done = 0;
                                                            for (ServerPlayer target : EntityArgument.getPlayers(context, "targets")) {
                                                                if (!NONE.equals(artOf(target)) && !art.equals(artOf(target))) {
                                                                    remove(target); // grant replaces: one art at a time
                                                                }
                                                                if (learn(target, art)) {
                                                                    done++;
                                                                }
                                                            }
                                                            int count = done;
                                                            context.getSource().sendSuccess(() -> Component.translatable(
                                                                    "kimetsu.art.granted", Component.translatable("kimetsu.art." + art), count), true);
                                                            return count;
                                                        })))))));
    }

    /** A player choosing an art themself: Blood Demon Arts cannot be self-learned. */
    public static boolean learnSelf(ServerPlayer player, String art) {
        if (THREAD.equals(art) || SkillIds.isDemonArtName(art)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.granted_only"), true);
            return false;
        }
        return learn(player, art);
    }

    public static boolean learn(ServerPlayer player, String art) {
        Optional<CharacterProfile> found = Progression.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
            return false;
        }
        CharacterProfile profile = found.get();
        if (!allowed(profile.faction, art)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.wrong_faction"), true);
            return false;
        }
        String current = profile.art();
        if (art.equals(current)) {
            return false;
        }
        if (!NONE.equals(current)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.remove_first",
                    Component.translatable("kimetsu.art." + current)), true);
            return false;
        }
        profile.art = art;
        if (!store(player, profile)) {
            return false;
        }
        boolean thread = THREAD.equals(art) || SkillIds.isDemonArtName(art);
        boolean flame = FLAME.equals(art);
        KimetsuSounds.play(player.level(), player,
                thread ? KimetsuSounds.ART_LEARN_THREAD : flame ? KimetsuSounds.ART_LEARN_FLAME : KimetsuSounds.ART_LEARN_WATER,
                0.9F, 1.0F);
        player.displayClientMessage(Component.translatable("kimetsu.art.learned",
                Component.translatable("kimetsu.art." + art)), true);
        return true;
    }

    /**
     * Art scroll: replaces whatever art the player has with {@code art} in one step
     * (no "remove first"). Faction rules still apply. No sound: the scroll plays its own.
     */
    public static boolean swap(ServerPlayer player, String art) {
        Optional<CharacterProfile> found = Progression.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
            return false;
        }
        CharacterProfile profile = found.get();
        if (!allowed(profile.faction, art)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.wrong_faction"), true);
            return false;
        }
        if (art.equals(profile.art())) {
            player.displayClientMessage(Component.translatable("kimetsu.scroll.already",
                    Component.translatable("kimetsu.art." + art)), true);
            return false;
        }
        profile.art = art;
        if (!store(player, profile)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("kimetsu.art.learned",
                Component.translatable("kimetsu.art." + art)), true);
        return true;
    }

    /** Art scroll (blank): forget the current art. No sound: the scroll plays its own. */
    public static boolean forget(ServerPlayer player) {
        Optional<CharacterProfile> found = Progression.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
            return false;
        }
        CharacterProfile profile = found.get();
        String current = profile.art();
        if (NONE.equals(current)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.nothing"), true);
            return false;
        }
        profile.art = NONE;
        if (!store(player, profile)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("kimetsu.art.removed",
                Component.translatable("kimetsu.art." + current)), true);
        return true;
    }

    public static boolean remove(ServerPlayer player) {
        Optional<CharacterProfile> found = Progression.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
            return false;
        }
        CharacterProfile profile = found.get();
        String current = profile.art();
        if (NONE.equals(current)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.nothing"), true);
            return false;
        }
        profile.art = NONE;
        if (!store(player, profile)) {
            return false;
        }
        KimetsuSounds.play(player.level(), player, KimetsuSounds.ART_FORGET, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("kimetsu.art.removed",
                Component.translatable("kimetsu.art." + current)), true);
        return true;
    }

    private static boolean store(ServerPlayer player, CharacterProfile profile) {
        try {
            CharacterStorage.save(player.level().getServer());
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("Unable to save KIMETSU skill art", exception);
            return false;
        }
        Progression.sync(player, profile);
        return true;
    }
}
