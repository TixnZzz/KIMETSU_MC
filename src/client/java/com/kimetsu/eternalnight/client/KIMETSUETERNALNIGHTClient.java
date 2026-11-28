package com.kimetsu.eternalnight.client;

import net.fabricmc.api.ClientModInitializer;
import com.kimetsu.eternalnight.client.screen.FactionSelectionScreen;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class KIMETSUETERNALNIGHTClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(OpenFactionScreenPayload.TYPE,
				(payload, context) -> context.client().setScreen(new FactionSelectionScreen()));
	}
}
