package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.shadow.SunShadow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sun shadows: search ground blocks under the whole stretched shadow, not just the round one. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererShadowMixin {
	@ModifyExpressionValue(method = "extractShadow",
			at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(FF)F", ordinal = 0))
	private float kimetsu$widenShadow(float radius, @Local(argsOnly = true) EntityRenderState state) {
		// Ellipse reaches (1 + 2k) r from the feet; SunShadow.submit divides it back out.
		return radius * (1.0F + 2.0F * SunShadow.stretch(state));
	}
}
