package com.kimetsu.eternalnight.command;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.water.WaterForms;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Developer entry point for the breathing forms.
 *
 * <p>/kimetsu form &lt;skill id&gt; (water 1-11, thread 101-111, flame 301-311) casts a form through the same server validation as
 * the form wheel.</p>
 */
public final class FormCommand {

    private FormCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("kimetsu")
                                .then(Commands.literal("form")
                                        .then(Commands.argument("id", IntegerArgumentType.integer(1, com.kimetsu.eternalnight.ability.SkillIds.MAX_ID - 1))
                                                .executes(FormCommand::useForm)))
                                .then(Commands.literal("forms")
                                        .executes(FormCommand::listForms))
                )
        );
    }

    private static int useForm(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int formId = IntegerArgumentType.getInteger(context, "id");

        AbilityHandler.use(player, formId);
        return Command.SINGLE_SUCCESS;
    }

    private static int listForms(CommandContext<CommandSourceStack> context) {
        StringBuilder builder = new StringBuilder("Water Breathing forms:");

        for (BreathForm form : WaterForms.all()) {
            builder.append("\n ")
                    .append(form.id())
                    .append(". ")
                    .append(Component.translatable(form.nameKey()).getString());
        }

        context.getSource().sendSuccess(() -> Component.literal(builder.toString()), false);
        return Command.SINGLE_SUCCESS;
    }
}
