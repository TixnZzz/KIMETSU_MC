package com.kimetsu.eternalnight.client.camera;

import net.minecraft.client.Minecraft;

/**
 * Plays {@link CameraProfile}s on the local third-person camera.
 *
 * <p>Third person only: {@link #distance}, {@link #lift} and {@link #fov} are
 * read by the camera mixins only while the camera is detached, so first person
 * never changes. A new skill blends from the current values (no jump).
 */
public final class SkillCamera {

    private static CameraProfile active;
    private static float start;
    private static float fromDist = 1, fromFov = 1, fromLift = 0;
    private static long clock;

    private SkillCamera() {
    }

    /** Called from the client tick. Time stops while the game is paused. */
    public static void tick(Minecraft client) {
        if (client.level == null || client.isPaused()) {
            return;
        }
        clock++;
        if (active != null && clock - start > active.length + 1) {
            active = null;
        }
    }

    public static void play(CameraProfile profile) {
        if (profile == null || CameraSettings.strength() <= 0) {
            return;
        }
        float[] now = sample(0);
        fromDist = now[0];
        fromFov = now[1];
        fromLift = now[2];
        active = profile;
        start = clock;
    }

    public static void stop() {
        active = null;
    }

    /** Third-person distance multiplier (1 = vanilla). */
    public static float distance(float partialTick) {
        float s = CameraSettings.strength();
        return 1 + (sample(partialTick)[0] - 1) * s;
    }

    /** Blocks to raise the third-person camera. */
    public static float lift(float partialTick) {
        return sample(partialTick)[2] * CameraSettings.strength();
    }

    /** FOV multiplier, already scaled by the vanilla "FOV Effects" slider. */
    public static float fov(float partialTick) {
        float s = CameraSettings.strength();
        double effects = Minecraft.getInstance().options.fovEffectScale().get();
        float[] v = sample(partialTick);
        return 1 + (v[1] - 1 + v[3]) * s * (float) effects;
    }

    public static boolean isActive() {
        return active != null;
    }

    /** {dist, fov, lift, punch} at the current time. */
    private static float[] sample(float partialTick) {
        float[] out = {1, 1, 0, 0};
        CameraProfile p = active;
        if (p == null) {
            return out;
        }
        float t = clock - start + partialTick;
        var keys = p.keys;
        CameraProfile.Key last = keys.get(keys.size() - 1);
        if (t >= last.tick()) {
            out[0] = last.dist();
            out[1] = last.fov();
            out[2] = last.lift();
        } else {
            for (int i = 1; i < keys.size(); i++) {
                CameraProfile.Key b = keys.get(i);
                if (t < b.tick()) {
                    CameraProfile.Key a = keys.get(i - 1);
                    float ad = i == 1 ? fromDist : a.dist();
                    float af = i == 1 ? fromFov : a.fov();
                    float al = i == 1 ? fromLift : a.lift();
                    float k = ease((t - a.tick()) / (b.tick() - a.tick()));
                    out[0] = ad + (b.dist() - ad) * k;
                    out[1] = af + (b.fov() - af) * k;
                    out[2] = al + (b.lift() - al) * k;
                    break;
                }
            }
        }
        for (CameraProfile.Punch punch : p.punches) {
            float dt = t - punch.tick();
            if (dt < 0 || dt > punch.length()) {
                continue;
            }
            float w = dt < 1 ? ease(dt) : sq(1 - (dt - 1) / (punch.length() - 1));
            out[3] += punch.fov() * w;
        }
        return out;
    }

    /** Ease in-out sine: soft start and soft stop at every key. */
    private static float ease(float x) {
        x = Math.max(0, Math.min(1, x));
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * x));
    }

    private static float sq(float x) {
        return x * x;
    }
}
