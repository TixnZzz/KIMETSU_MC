package com.kimetsu.eternalnight;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.command.CharacterCommands;
import com.kimetsu.eternalnight.command.FormCommand;
import com.kimetsu.eternalnight.item.KIMETSUItems;
import com.kimetsu.eternalnight.network.KimetsuNetworking;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.kimetsu.eternalnight.player.FormCooldowns;
import com.kimetsu.eternalnight.progression.Progression;

import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KIMETSUETERNALNIGHT implements ModInitializer {
	public static final String MOD_ID = "kimetsu-eternal-night";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		KIMETSUItems.register();
		ModParticles.register();
		com.kimetsu.eternalnight.sound.KimetsuSounds.register();
		KimetsuNetworking.register();
		CharacterCommands.register();
		FormCommand.register();
		Progression.register();
		// After Progression: kill XP reads the victim's level before a permadeath ends the character.
		com.kimetsu.eternalnight.character.CharacterCore.register();
		com.kimetsu.eternalnight.dummy.KimetsuDummy.register();

		ServerTickEvents.END_SERVER_TICK.register(AbilityScheduler::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(AbilityScheduler::clear);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				AbilityHandler.sync(handler.player));

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				FormCooldowns.clear(handler.player.getUUID()));

		LOGGER.info("KIMETSU: ETERNAL NIGHT initialized!");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
