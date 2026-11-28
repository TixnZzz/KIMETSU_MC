
package com.kimetsu.eternalnight.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import java.io.IOException;
import java.util.Optional;

public final class CharacterCommands {

    private CharacterCommands() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("kimetsu")

                                    .executes(
                                            CharacterCommands::show
                                    )

                                    .then(Commands.literal("select").executes(context -> {
                                        ServerPlayer player = context.getSource().getPlayerOrException();
                                        ServerPlayNetworking.send(player, OpenFactionScreenPayload.INSTANCE);
                                        return Command.SINGLE_SUCCESS;
                                    }))

                                    .then(
                                            Commands.literal("create")

                                                    .then(
                                                            Commands.literal("human")
                                                                    .executes(context ->
                                                                            create(context, Faction.HUMAN)
                                                                    )
                                                    )

                                                    .then(
                                                            Commands.literal("demon")
                                                                    .executes(context ->
                                                                            create(context, Faction.DEMON)
                                                                    )
                                                    )
                                    )
                    );
                }
        );
    }

    private static int show(
            CommandContext<CommandSourceStack> context
    ) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

        var source = context.getSource();

        ServerPlayer player = source.getPlayerOrException();

        try {

            Optional<CharacterProfile> result =
                    CharacterStorage.find(
                            source.getServer(),
                            player.getUUID()
                    );

            if (result.isEmpty()) {

                source.sendSuccess(
                        () -> Component.literal(
                                "You do not have a KIMETSU character yet.\n"
                                        + "Use /kimetsu create human or /kimetsu create demon"
                        ),
                        false
                );

                return Command.SINGLE_SUCCESS;
            }

            CharacterProfile character = result.get();

            source.sendSuccess(
                    () -> Component.literal(
                            "=== KIMETSU CHARACTER ===\n"
                                    + "Name: " + character.playerName + "\n"
                                    + "Faction: " + character.faction + "\n"
                                    + "Rank: " + character.rank + "\n"
                                    + "Level: " + character.level + "\n"
                                    + "EXP: " + character.experience + "\n"
                                    + "Lives: " + character.lives
                    ),
                    false
            );

            return Command.SINGLE_SUCCESS;

        } catch (IOException exception) {

            source.sendFailure(
                    Component.literal(
                            "Unable to load KIMETSU character data."
                    )
            );

            return 0;
        }
    }

    private static int create(
            CommandContext<CommandSourceStack> context,
            Faction faction
    ) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

        var source = context.getSource();

        ServerPlayer player = source.getPlayerOrException();

        try {

            if (CharacterStorage.find(
                    source.getServer(),
                    player.getUUID()
            ).isPresent()) {

                source.sendFailure(
                        Component.literal(
                                "You already have a KIMETSU character!"
                        )
                );

                return 0;
            }

            CharacterProfile character =
                    CharacterProfile.create(player, faction);

            boolean created = CharacterStorage.create(
                    source.getServer(),
                    character
            );

            if (!created) {

                source.sendFailure(
                        Component.literal(
                                "Character creation failed: character already exists."
                        )
                );

                return 0;
            }

            source.sendSuccess(
                    () -> Component.literal(
                            "KIMETSU character created successfully!\n"
                                    + "Faction: " + faction.getDisplayName() + "\n"
                                    + "Level: 1\n"
                                    + "Lives: " + character.lives
                    ),
                    false
            );

            return Command.SINGLE_SUCCESS;

        } catch (IOException exception) {

            source.sendFailure(
                    Component.literal(
                            "Unable to save KIMETSU character data."
                    )
            );

            return 0;
        }
    }
}
