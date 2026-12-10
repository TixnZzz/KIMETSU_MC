package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.shadow.SunShadow;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Sun shadows: draw the stretched shadow instead of vanilla's round one when SunShadow says so. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherShadowMixin {
	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitShadow(Lcom/mojang/blaze3d/vertex/PoseStack;FLjava/util/List;)V"))
	private void kimetsu$sunShadow(SubmitNodeCollector collector, PoseStack poseStack, float radius,
			List<EntityRenderState.ShadowPiece> pieces, Operation<Void> original,
			@Local(argsOnly = true) EntityRenderState state) {
		float k = SunShadow.stretch(state);
		if (k > 0.0F) {
			SunShadow.submit(collector, poseStack, radius, pieces, k);
		} else {
			original.call(collector, poseStack, radius, pieces);
		}
	}
}
