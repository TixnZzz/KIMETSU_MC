package com.kimetsu.eternalnight.client.camera;

import net.minecraft.world.phys.Vec3;

/**
 * Shared "too close to the lens" fade for effects in third person: 0 within
 * {@link #ZERO} blocks of the camera, 1 from {@link #FULL}. Renderers that already
 * fade near the camera keep their own (stronger) fade; this one covers the rest
 * (particles, sigils, guard sparks) and the player model ghost.
 *
 * <p>Always 1 in first person or when {@code /kcamera vfxfade off}.
 */
public final class CameraFade {

    public static final float ZERO = 1.0F;
    public static final float FULL = 2.5F;
    /** Camera closer than this to the player's chest: draw the player as a ghost. */
    public static final double PLAYER_GHOST = 1.2D;

    private CameraFade() {
    }

    public static float alphaAt(Vec3 point) {
        Vec3 camera = CameraRig.lastCamera();
        if (camera == null || point == null || !CameraSettings.vfxFade()) {
            return 1;
        }
        return alphaAt(point.distanceTo(camera));
    }

    public static float alphaAt(double x, double y, double z) {
        Vec3 camera = CameraRig.lastCamera();
        if (camera == null || !CameraSettings.vfxFade()) {
            return 1;
        }
        double dx = x - camera.x, dy = y - camera.y, dz = z - camera.z;
        return alphaAt(Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    private static float alphaAt(double d) {
        if (d >= FULL) {
            return 1;
        }
        if (d <= ZERO) {
            return 0;
        }
        float t = (float) ((d - ZERO) / (FULL - ZERO));
        return t * t * (3 - 2 * t);
    }

    /** True when the third-person camera is pushed into the player (walls). */
    public static boolean ghostPlayer(Vec3 chest) {
        Vec3 camera = CameraRig.lastCamera();
        return camera != null && CameraSettings.vfxFade() && chest.distanceTo(camera) < PLAYER_GHOST;
    }
}
