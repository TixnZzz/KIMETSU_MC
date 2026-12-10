package com.kimetsu.eternalnight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.RandomSource;

/**
 * Client camera shake controller for heavy impact forms (Forms 8, 10, 11).
 */
public final class CameraShake {

    private static float intensity = 0.0F;
    private static int remainingTicks = 0;
    private static int totalTicks = 0;
    private static final RandomSource RANDOM = RandomSource.create();

    private CameraShake() {
    }

    public static void shake(float shakeIntensity, int ticks) {
        if (shakeIntensity >= 1.5F) com.kimetsu.eternalnight.client.screenfx.ScreenFx.hitFlash(Math.min(1.0F, shakeIntensity / 2.5F));
        if (shakeIntensity > intensity || remainingTicks <= 0) {
            intensity = shakeIntensity;
            remainingTicks = ticks;
            totalTicks = Math.max(1, ticks);
        }
    }

    public static void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks == 0) {
                intensity = 0.0F;
            }
        }
    }

    public static void apply(PoseStack poseStack, float partialTick) {
        if (remainingTicks <= 0 || intensity <= 0.001F) {
            return;
        }

        float progress = Math.max(0.0F, (remainingTicks - partialTick) / (float) totalTicks);
        float mag = intensity * progress * com.kimetsu.eternalnight.client.camera.CameraSettings.shake();

        float rotX = (RANDOM.nextFloat() - 0.5F) * 2.0F * mag * 2.0F;
        float rotY = (RANDOM.nextFloat() - 0.5F) * 2.0F * mag * 2.0F;
        float rotZ = (RANDOM.nextFloat() - 0.5F) * 2.0F * mag * 3.0F;

        poseStack.mulPose(Axis.XP.rotationDegrees(rotX));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ));
    }
}
