package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.camera.CameraMath;

import net.minecraft.Util;
import net.minecraft.world.phys.Vec3;

/**
 * Normal third-person framing (behind the player, centred, pivot above the head so
 * the character sits low in the frame) and soft wall handling.
 *
 * <p>Walls: the vanilla wall limit is kept as a ratio of the wanted distance. The
 * ratio drops at once (never clips through a wall) and grows back slowly, so walking
 * past a pillar does not make the camera jump out and back.
 */
public final class CameraRig {

    private static final float WALL_GROW_PER_SECOND = 4F;

    private static float wallRatio = 1;
    private static long lastNanos;
    /** Camera position of the last third-person frame (fade near the lens), or null. */
    private static Vec3 lastCamera;

    private CameraRig() {
    }

    /** Rest distance in blocks (vanilla 4 when the rig is off). */
    public static float baseDistance() {
        return CameraSettings.rig() ? CameraMath.BASE_DISTANCE : 4F;
    }

    /** Pivot rise above the eyes in blocks. */
    public static float pivotLift() {
        return CameraSettings.rig() ? CameraMath.PIVOT_LIFT : 0F;
    }

    /** Wall-limited distance after smoothing; {@code wanted} is what we asked for. */
    public static float smooth(float limited, float wanted) {
        long now = Util.getNanos();
        float dt = (now - lastNanos) / 1.0E9F;
        lastNanos = now;
        float ratio = wanted > 0.01F ? Math.min(1, limited / wanted) : 1;
        if (dt > 0.5F || dt < 0) {
            wallRatio = ratio; // first frame after a pause or a view switch
        } else {
            wallRatio = CameraMath.spring(wallRatio, ratio, dt, WALL_GROW_PER_SECOND);
        }
        return Math.min(limited, wanted * wallRatio);
    }

    public static void cameraAt(Vec3 pos) {
        lastCamera = pos;
    }

    /** Where the third-person camera was last frame, null in first person. */
    public static Vec3 lastCamera() {
        return lastCamera;
    }

    public static void firstPerson() {
        lastCamera = null;
    }
}
