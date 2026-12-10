package com.kimetsu.eternalnight.camera;

/**
 * Pure math of the cinematic third-person camera (no Minecraft types, unit tested).
 *
 * <p>Distances are in blocks. A skill move is: ease out to the target in
 * {@link #OUT_TICKS} (fast), hold, then ease back in {@link #RETURN_TICKS} (slow).
 */
public final class CameraMath {

    /** Normal third-person distance of the rig (vanilla is 4). */
    public static final float BASE_DISTANCE = 3.8F;
    /** Farthest a skill may pull the camera back. */
    public static final float MAX_DISTANCE = 10F;
    /** Farthest a Blood Demon Art basic combo step may pull back. */
    public static final float BASIC_MAX_DISTANCE = 5.5F;
    /** Projectile range counted toward the framing (the shot itself flies farther). */
    public static final float PROJECTILE_REACH_CAP = 6F;
    /** Pivot raised above the eyes so the character sits low in the frame. */
    public static final float PIVOT_LIFT = 0.3F;
    public static final int OUT_TICKS = 6;
    public static final int RETURN_TICKS = 20;
    /** Frame margin around the reach. */
    public static final float MARGIN = 1.15F;
    /** ULT camera-only side shift and view turn at full strength. */
    public static final float ULT_SIDE = 1.5F;
    public static final float ULT_YAW = 12F;

    private CameraMath() {
    }

    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static float easeOutCubic(float x) {
        x = clamp(x, 0, 1);
        float k = 1 - x;
        return 1 - k * k * k;
    }

    public static float easeInOutSine(float x) {
        x = clamp(x, 0, 1);
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * x));
    }

    /**
     * Camera distance that fits a skill of {@code reach} blocks around the player
     * in a vertical FOV of {@code fovDeg}, clamped to base..max.
     */
    public static float distanceFor(float reach, float fovDeg, float max) {
        if (!(reach > 0) || !(fovDeg > 0)) {
            return BASE_DISTANCE;
        }
        double half = Math.toRadians(clamp(fovDeg, 30, 150) / 2);
        float d = (float) (reach / Math.tan(half) * MARGIN);
        return clamp(d, BASE_DISTANCE, Math.max(BASE_DISTANCE, max));
    }

    /**
     * Skill weight 0..1 at {@code t} ticks after the cast: eases in over {@code out},
     * holds until {@code holdEnd}, eases out over {@code ret}. 0 once finished.
     */
    public static float envelope(float t, float out, float holdEnd, float ret) {
        if (t <= 0) {
            return 0;
        }
        if (t < out) {
            return easeOutCubic(t / out);
        }
        float end = Math.max(holdEnd, out);
        if (t < end) {
            return 1;
        }
        if (ret <= 0 || t >= end + ret) {
            return 0;
        }
        return 1 - easeInOutSine((t - end) / ret);
    }

    /**
     * Smoothed camera distance toward the wall-limited {@code limit}.
     * Never above {@code limit} (no seeing through walls): shrinking snaps,
     * growing back eases at {@code growPerSecond} (exponential).
     */
    public static float spring(float current, float limit, float dtSeconds, float growPerSecond) {
        if (!(current > 0) || current >= limit) {
            return limit;
        }
        float dt = clamp(dtSeconds, 0, 0.25F);
        float k = (float) (1 - Math.exp(-growPerSecond * dt));
        return Math.min(limit, current + (limit - current) * k);
    }
}
