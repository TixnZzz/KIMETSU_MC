package com.kimetsu.eternalnight.client.camera.mixin;

import com.kimetsu.eternalnight.client.camera.CameraFade;

import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.world.phys.AABB;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * KIMETSU particles fade out right at the third-person lens (big skills wrap the
 * camera in water/thread particles). Vanilla particles are left alone.
 */
@Mixin(SingleQuadParticle.class)
public abstract class ParticleNearFadeMixin {

    @Shadow protected float alpha;

    @Unique private float kimetsu$savedAlpha = -1;

    @Inject(method = "extract", at = @At("HEAD"))
    private void kimetsu$fadeIn(QuadParticleRenderState state, Camera camera, float partialTick, CallbackInfo ci) {
        kimetsu$savedAlpha = -1;
        if (!camera.isDetached() || !getClass().getName().startsWith("com.kimetsu.")) {
            return;
        }
        AABB box = ((SingleQuadParticle) (Object) this).getBoundingBox();
        float fade = CameraFade.alphaAt((box.minX + box.maxX) * 0.5, (box.minY + box.maxY) * 0.5,
                (box.minZ + box.maxZ) * 0.5);
        if (fade < 1) {
            kimetsu$savedAlpha = alpha;
            alpha *= fade;
        }
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void kimetsu$fadeOut(QuadParticleRenderState state, Camera camera, float partialTick, CallbackInfo ci) {
        if (kimetsu$savedAlpha >= 0) {
            alpha = kimetsu$savedAlpha;
            kimetsu$savedAlpha = -1;
        }
    }
}
