package com.kimetsu.eternalnight.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;

import com.kimetsu.eternalnight.client.book.CharacterBookScreen;
import com.kimetsu.eternalnight.client.particle.WaterParticles;
import com.kimetsu.eternalnight.client.screen.FactionSelectionScreen;
import com.kimetsu.eternalnight.progression.ProfileSyncPayload;
import com.kimetsu.eternalnight.client.vfx.AbilityFxClient;
import com.kimetsu.eternalnight.network.AbilityFxPayload;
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
		com.kimetsu.eternalnight.client.glow.GlowTarget.register();
		com.kimetsu.eternalnight.client.light.ColoredLightPass.register();
		com.kimetsu.eternalnight.client.shadow.DemonEyeLayer.register();
		com.kimetsu.eternalnight.client.screenfx.ScreenFx.register();
		com.kimetsu.eternalnight.client.water.WaterTint.register();
		com.kimetsu.eternalnight.client.vfx.MatFx.register();
		VfxCapture.register();
		com.kimetsu.eternalnight.client.sound.SfxSelfTest.register(); // dev-only, marker file
		// PROTOTYPE approval pack (VP-1/VP-3/VP-5): dev-only commands + capture harness.
		com.kimetsu.eternalnight.client.vfx.proto.PrototypeVfx.register();
		com.kimetsu.eternalnight.client.dummy.DummyRenderer.register();

		// No hotbar: the skill bar takes its place and the vitals sit above it
		// (client/inventory/InventoryHud). The hand slot lives in the book.
		com.kimetsu.eternalnight.client.inventory.InventoryHud.register();

		ClientPlayNetworking.registerGlobalReceiver(OpenFactionScreenPayload.TYPE,
				(payload, context) -> context.client().setScreen(new FactionSelectionScreen()));

		ClientPlayNetworking.registerGlobalReceiver(FormCooldownPayload.TYPE,
				(payload, context) -> ClientFormState.update(payload.remainingTicks()));

		ClientPlayNetworking.registerGlobalReceiver(CameraShakePayload.TYPE,
				(payload, context) -> CameraShake.shake(payload.intensity(), payload.ticks()));

		ClientPlayNetworking.registerGlobalReceiver(WaterRibbonPayload.TYPE,
				(payload, context) -> WaterRibbonRenderer.add(payload));

		ClientPlayNetworking.registerGlobalReceiver(AbilityFxPayload.TYPE,
				(payload, context) -> AbilityFxClient.handle(payload));

		ClientPlayNetworking.registerGlobalReceiver(ProfileSyncPayload.TYPE,
				(payload, context) -> ClientProfile.update(payload));

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			WaterRibbonRenderer.clear();
			com.kimetsu.eternalnight.client.vfx.MatFx.clear();
			AbilityFxClient.clear();
			ClientProfile.clear();
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientFormState.tick();
			CameraShake.tick();
			WaterRibbonRenderer.tick();
			AbilityFxClient.tick(client);
			DevAutoShot.tick(client);

			while (KeyBindings.CHARACTER_BOOK.consumeClick()) {
				if (client.screen == null && client.player != null) {
					client.setScreen(new CharacterBookScreen(client.player));
				}
			}
		});
	}
}
