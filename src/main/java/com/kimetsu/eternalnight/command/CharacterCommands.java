package com.kimetsu.eternalnight.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.kimetsu.eternalnight.character.CharacterCore;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public final class CharacterCommands {

    private CharacterCommands() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> dispatcher.register(
                        Commands.literal("kimetsu")

                                .executes(context -> show(context.getSource(),
                                        context.getSource().getPlayerOrException()))

                                .then(Commands.literal("select").executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    ServerPlayNetworking.send(player, OpenFactionScreenPayload.INSTANCE);
                                    return Command.SINGLE_SUCCESS;
                                }))

                                .then(Commands.literal("create")
                                        .then(Commands.literal("human")
                                                .executes(context -> create(context, Faction.HUMAN)))
                                        .then(Commands.literal("demon")
                                                .executes(context -> create(context, Faction.DEMON))))

                                // Admin view of any player's character + past characters.
                                .then(Commands.literal("core")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(context -> show(context.getSource(),
                                                        EntityArgument.getPlayer(context, "player")))
                                                // Test/admin: set lives directly.
                                                .then(Commands.literal("lives")
                                                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 99))
                                                                .executes(context -> setLives(context.getSource(),
                                                                        EntityArgument.getPlayer(context, "player"),
                                                                        IntegerArgumentType.getInteger(context, "value")))))
                                                // Admin only: change the character name (players cannot after creation).
                                                .then(Commands.literal("rename")
                                                        .then(Commands.argument("name", StringArgumentType.word())
                                                                .executes(context -> rename(context.getSource(),
                                                                        EntityArgument.getPlayer(context, "player"),
                                                                        StringArgumentType.getString(context, "name")))))
                                                // Test/admin: cut off one arm now (same path as a 1% critical).
                                                .then(Commands.literal("sever")
                                                        .executes(context -> {
                                                            ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                                            if (!CharacterCore.sever(target, null)) {
                                                                context.getSource().sendFailure(Component.literal(
                                                                        "No arm can be cut (no character or arms already gone)."));
                                                                return 0;
                                                            }
                                                            return Command.SINGLE_SUCCESS;
                                                        }))))
                )
        );
    }

    private static int rename(CommandSourceStack source, ServerPlayer target, String name) {
        switch (com.kimetsu.eternalnight.character.AppearanceSync.rename(target, name)) {
            case OK -> {
                source.sendSuccess(() -> Component.literal("Character renamed to " + name + "."), true);
                return Command.SINGLE_SUCCESS;
            }
            case NO_CHARACTER -> source.sendFailure(Component.literal("That player has no KIMETSU character."));
            case INVALID -> source.sendFailure(Component.literal("Name must be 3 to 16 letters, numbers or _."));
            case TAKEN -> source.sendFailure(Component.literal("That name is already taken."));
            case SAVE_FAILED -> source.sendFailure(Component.literal("Unable to save the new name. Nothing changed."));
        }
        return 0;
    }

    private static int show(CommandSourceStack source, ServerPlayer player) {

        Optional<CharacterProfile> result = CharacterCore.get(player);
        List<CharacterProfile> past = pastOf(source, player);

        if (result.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                    player.getName().getString() + " has no KIMETSU character.\n"
                            + "Past characters: " + past.size() + "\n"
                            + "Use /kimetsu select"), false);
            return Command.SINGLE_SUCCESS;
        }

        CharacterProfile c = result.get();

        source.sendSuccess(() -> Component.literal(
                "=== KIMETSU CHARACTER ===\n"
                        + "Name: " + c.playerName + "  (id " + shortId(c.characterId) + ")\n"
                        + "Faction: " + c.faction + "  Rank: " + c.rank + "  Lives: " + c.lives + "\n"
                        + "Level: " + c.level + "  EXP: " + c.experience + "  Points: " + c.unspentPoints + "\n"
                        + "STR " + c.strength + " AGI " + c.agility + " VIT " + c.vitality
                        + " STA " + c.stamina + " TEC " + c.technique + "\n"
                        + "Art: " + c.art() + "  Mastery: " + c.mastery
                        + "  Skills: " + c.unlockedSkills.size() + "\n"
                        + "Injuries: " + injuryText(c) + "\n"
                        + "Deaths: " + c.deaths + "  Rebirths: " + c.rebirths
                        + "  Past characters: " + past.size()
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int setLives(CommandSourceStack source, ServerPlayer player, int value) {
        if (!CharacterCore.update(player, profile -> profile.lives = value)) {
            source.sendFailure(Component.literal(player.getName().getString() + " has no KIMETSU character."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
                player.getName().getString() + " lives set to " + value), true);
        return Command.SINGLE_SUCCESS;
    }

    private static List<CharacterProfile> pastOf(CommandSourceStack source, ServerPlayer player) {
        try {
            return CharacterStorage.graveyardOf(source.getServer(), player.getUUID());
        } catch (IOException exception) {
            return List.of();
        }
    }

    private static String injuryText(CharacterProfile c) {
        if (c.injuries.isEmpty()) {
            return "none";
        }
        StringBuilder text = new StringBuilder();
        for (CharacterProfile.Injury injury : c.injuries) {
            if (!text.isEmpty()) {
                text.append(", ");
            }
            text.append(injury.type).append(" ").append(injury.part);
        }
        return text.toString();
    }

    private static String shortId(String id) {
        return id == null ? "?" : id.substring(0, Math.min(8, id.length()));
    }

    private static int create(
            CommandContext<CommandSourceStack> context,
            Faction faction
    ) throws CommandSyntaxException {

        var source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();

        switch (CharacterCore.create(player, faction)) {
            case CREATED -> {
                CharacterProfile character = CharacterCore.get(player).orElseThrow();
                source.sendSuccess(() -> Component.literal(
                        "KIMETSU character created successfully!\n"
                                + "Faction: " + faction.getDisplayName() + "\n"
                                + "Level: " + character.level + "\n"
                                + "Lives: " + character.lives), false);
                return Command.SINGLE_SUCCESS;
            }
            case ALREADY_EXISTS -> {
                source.sendFailure(Component.literal("You already have a KIMETSU character!"));
                return 0;
            }
            default -> {
                source.sendFailure(Component.literal("Unable to save KIMETSU character data."));
                return 0;
            }
        }
    }
}
