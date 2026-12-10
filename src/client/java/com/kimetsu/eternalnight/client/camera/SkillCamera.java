package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.camera.CameraMath;
import com.kimetsu.eternalnight.camera.SkillFrame;

import net.minecraft.client.Minecraft;

/**
 * Plays {@link SkillFrame}s on the local third-person camera: fast ease out to the
 * frame, hold, slow ease back. A new cast blends from where the camera is now.
 *
 * <p>Third person only: values are read by the camera mixins only while the
 * camera is detached, so first person never changes.
 */
public final class SkillCamera {

    private static SkillFrame active;
    private static long start;
    private static long clock;
    /** Values the current move started from (blend, no jump). */
    private static float fromDist, fromLift, fromFov = 1, fromUlt;
    /** Return length; shorter when a stagger cuts the move. */
    private static int returnTicks = CameraMath.RETURN_TICKS;
    /** ULT weight at full hold: 1 for a cast, the current weight for a stagger cut. */
    private static float ultPeak = 1;
    /** Side of the ULT shift: 1 right, -1 left, 0 not chosen yet. */
    private static int ultSide;

    private SkillCamera() {
    }

    /** Called from the client tick. Time stops while the game is paused. */
    public static void tick(Minecraft client) {
        if (client.level == null) {
            active = null;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        clock++;
        if (active != null && clock - start > active.length() + 1 + returnTicks - CameraMath.RETURN_TICKS) {
            active = null;
        }
    }

    public static void play(SkillFrame frame) {
        if (frame == null || CameraSettings.skillZoom() <= 0) {
            return;
        }
        float[] now = raw(0);
        fromDist = now[0];
        fromLift = now[1];
        fromFov = now[2];
        fromUlt = now[3];
        if (fromUlt <= 0.01F) {
            ultSide = 0;
        }
        returnTicks = CameraMath.RETURN_TICKS;
        ultPeak = 1;
        active = frame;
        start = clock;
    }

    /** Ends the move with a short return from where it is (stagger cut). */
    public static void cancel(int ticks) {
        if (active == null) {
            return;
        }
        float[] now = raw(0);
        SkillFrame cut = SkillFrame.of(now[0], now[1], now[2], 0, now[3] > 0.01F);
        fromDist = now[0];
        fromLift = now[1];
        fromFov = now[2];
        fromUlt = now[3];
        ultPeak = now[3]; // return from where the shift is, never widen it
        active = cut;
        start = clock - CameraMath.OUT_TICKS; // already "out": go straight to the return
        returnTicks = Math.max(2, ticks);
    }

    public static void stop() {
        active = null;
    }

    public static boolean isActive() {
        return active != null;
    }

    /** Camera distance in blocks (rest = rig base). */
    public static float distance(float partialTick) {
        float base = CameraRig.baseDistance();
        if (active == null) {
            return base;
        }
        return base + (raw(partialTick)[0] - base) * CameraSettings.skillZoom();
    }

    /** Extra pivot rise in blocks. */
    public static float lift(float partialTick) {
        return active == null ? 0 : raw(partialTick)[1] * CameraSettings.skillZoom();
    }

    /** FOV multiplier, already scaled by the vanilla "FOV Effects" slider. */
    public static float fov(float partialTick) {
        if (active == null) {
            return 1;
        }
        double effects = Minecraft.getInstance().options.fovEffectScale().get();
        float[] v = raw(partialTick);
        return 1 + (v[2] - 1 + v[4]) * CameraSettings.skillZoom() * (float) effects;
    }

    /** ULT side weight 0..1 (0 when not a ULT or the setting is off). */
    public static float ult(float partialTick) {
        if (active == null || !CameraSettings.ultShift()) {
            return 0;
        }
        return raw(partialTick)[3] * CameraSettings.skillZoom();
    }

    public static int ultSide() {
        return ultSide;
    }

    public static void ultSide(int side) {
        ultSide = side;
    }

    /** {dist, lift, fov, ult, punch} at the current time, before settings. */
    private static float[] raw(float partialTick) {
        float base = CameraRig.baseDistance();
        SkillFrame f = active;
        if (f == null) {
            return new float[] {base, 0, 1, 0, 0};
        }
        float t = clock - start + partialTick;
        float out = CameraMath.OUT_TICKS;
        float dist, lift, fov, ult;
        if (t < out) {
            float k = CameraMath.easeOutCubic(t / out);
            dist = lerp(fromDist, f.distance(), k);
            lift = lerp(fromLift, f.lift(), k);
            fov = lerp(fromFov, f.fov(), k);
            ult = lerp(fromUlt, f.ult() ? 1 : 0, k);
        } else {
            float w = CameraMath.envelope(t, out, f.holdEnd(), returnTicks);
            dist = lerp(base, f.distance(), w);
            lift = f.lift() * w;
            fov = lerp(1, f.fov(), w);
            ult = f.ult() ? w * ultPeak : 0;
        }
        return new float[] {dist, lift, fov, ult, f.punchAt(t)};
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }
}
