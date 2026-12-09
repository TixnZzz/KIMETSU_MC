package com.kimetsu.eternalnight.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;

import com.kimetsu.eternalnight.client.book.CharacterBookScreen;
import com.kimetsu.eternalnight.client.particle.WaterParticles;
import com.kimetsu.eternalnight.client.screen.FactionSelectionScreen;
import com.kimetsu.eternalnight.progression.ProfileSyncPayload;
import com.kimetsu.eternalnight.network.CameraShakePayload;
import com.kimetsu.eternalnight.network.FormCooldownPayload;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;
import com.kimetsu.eternalnight.network.WaterRibbonPayload;

public class KIMETSUETERNALNIGHTClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyBindings.register();
		WaterParticles.register();
		WaterRibbonRenderer.register();
		com.kimetsu.eternalnight.client.dummy.DummyRenderer.register();

		// Vanilla hotbar always draws; while a Nichirin sword is held the skill
		// bar sits on top of it (number keys cast forms right away).
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> (graphics, deltaTracker) -> {
			original.render(graphics, deltaTracker);
			if (ClientSkillMode.isActive()) {
				SkillHotbarOverlay.render(graphics, deltaTracker);
			}
		});

		// The held item name would float over the skill bar; hide it while the
		// bar is shown.
		HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP, original -> (graphics, deltaTracker) -> {
			if (!ClientSkillMode.isActive()) {
				original.render(graphics, deltaTracker);
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(OpenFactionScreenPayload.TYPE,
				(payload, context) -> context.client().setScreen(new FactionSelectionScreen()));

		ClientPlayNetworking.registerGlobalReceiver(FormCooldownPayload.TYPE,
				(payload, context) -> ClientFormState.update(payload.remainingTicks()));

		ClientPlayNetworking.registerGlobalReceiver(CameraShakePayload.TYPE,
				(payload, context) -> CameraShake.shake(payload.intensity(), payload.ticks()));

		ClientPlayNetworking.registerGlobalReceiver(WaterRibbonPayload.TYPE,
				(payload, context) -> WaterRibbonRenderer.add(payload));

		ClientPlayNetworking.registerGlobalReceiver(ProfileSyncPayload.TYPE,
				(payload, context) -> ClientProfile.update(payload));

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			WaterRibbonRenderer.clear();
			ClientProfile.clear();
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientFormState.tick();
			CameraShake.tick();
			WaterRibbonRenderer.tick();
			DevAutoShot.tick(client);

			while (KeyBindings.CHARACTER_BOOK.consumeClick()) {
				if (client.screen == null && client.player != null) {
					client.setScreen(new CharacterBookScreen(client.player));
				}
			}
		});
	}
}
