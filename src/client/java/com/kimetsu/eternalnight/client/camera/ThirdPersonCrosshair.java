package com.kimetsu.eternalnight.client.camera;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

/**
 * Third-person crosshair drawn where the player really aims. Aim comes from the
 * eyes, but the cinematic camera sits higher and farther back, so the screen centre
 * is not the aim point. Back view only (vanilla shows no crosshair in third person).
 */
public final class ThirdPersonCrosshair {

    private static final double FAR = 24;
    private static final int WHITE = 0xE6FFFFFF;
    private static final int SHADOW = 0x90000000;

    private static float worldFov = 70;

    private ThirdPersonCrosshair() {
    }

    /** Latest world FOV in degrees (vertical), from {@code GameRenderer.getFov}. */
    public static void worldFov(float degrees) {
        if (degrees > 1) {
            worldFov = degrees;
        }
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null
                || !CameraSettings.crosshair() || mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (!camera.isDetached()) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(true);
        Vec3 aim = aimPoint(mc, pt);
        Vec3 v = aim.subtract(camera.getPosition());
        Vector3f look = camera.getLookVector(), up = camera.getUpVector(), left = camera.getLeftVector();
        double z = v.x * look.x() + v.y * look.y() + v.z * look.z();
        if (z < 0.2) {
            return;
        }
        double x = v.x * left.x() + v.y * left.y() + v.z * left.z();
        double y = v.x * up.x() + v.y * up.y() + v.z * up.z();
        double tanV = Math.tan(Math.toRadians(worldFov) / 2);
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        double ndcX = -x / (z * tanV * aspect);
        double ndcY = y / (z * tanV);
        if (Math.abs(ndcX) > 1 || Math.abs(ndcY) > 1) {
            return;
        }
        int cx = (int) Math.round(g.guiWidth() * (0.5 + 0.5 * ndcX));
        int cy = (int) Math.round(g.guiHeight() * (0.5 - 0.5 * ndcY));
        // Small plus with a soft shadow, like the vanilla one but thinner.
        g.fill(cx - 5, cy - 1, cx + 6, cy + 2, SHADOW);
        g.fill(cx - 1, cy - 5, cx + 2, cy + 6, SHADOW);
        g.fill(cx - 4, cy, cx + 5, cy + 1, WHITE);
        g.fill(cx, cy - 4, cx + 1, cy + 5, WHITE);
    }

    /** What the eyes look at: the current hit, else the first block within {@link #FAR}. */
    private static Vec3 aimPoint(Minecraft mc, float pt) {
        HitResult hit = mc.hitResult;
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        Vec3 eye = mc.player.getEyePosition(pt);
        Vec3 end = eye.add(mc.player.getViewVector(pt).scale(FAR));
        HitResult far = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, mc.player));
        return far.getType() == HitResult.Type.MISS ? end : far.getLocation();
    }
}
