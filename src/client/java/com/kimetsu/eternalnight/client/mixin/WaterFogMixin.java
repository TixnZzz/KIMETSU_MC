package com.kimetsu.eternalnight.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Slightly denser, bluer underwater fog (vanilla engine fog, so it also works under Sodium). */
@Mixin(WaterFogEnvironment.class)
public abstract class WaterFogMixin {
	private static final int KIMETSU_FOG_TARGET = 0x0F3A4A;

	@Inject(method = "setupFog", at = @At("TAIL"))
	private void kimetsu$denserFog(FogData data, Entity entity, BlockPos pos, ClientLevel level, float renderDistance, DeltaTracker delta, CallbackInfo ci) {
		data.environmentalEnd *= 0.8f;
		data.skyEnd = data.environmentalEnd;
		data.cloudEnd = data.environmentalEnd;
	}

	@Inject(method = "getBaseColor", at = @At("RETURN"), cancellable = true)
	private void kimetsu$bluerFog(ClientLevel level, Camera camera, int renderDistance, float partialTick, CallbackInfoReturnable<Integer> cir) {
		int c = cir.getReturnValueI();
		cir.setReturnValue(ARGB.lerp(0.4f, c, (c & 0xFF000000) | KIMETSU_FOG_TARGET));
	}
}
