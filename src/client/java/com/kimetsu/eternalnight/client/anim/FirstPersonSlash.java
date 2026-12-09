package com.kimetsu.eternalnight.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First-person sword combo: replaces the vanilla arm swing with a cut that
 * follows the water trail of the same step ({@link SlashVfx}).
 *
 * <p>One path per step ({@link #arc}) drives both: the trail is drawn on it
 * and, every frame, the blade is aimed so its tip points at the spot of the
 * path the cut has reached, with the cutting edge (ha) turned the way the
 * tip travels. So the blade always points at the stroke and the edge always
 * leads it.</p>
 *
 * <ul>
 *   <li>slash_1: kesa-giri, diagonal from upper right to lower left.</li>
 *   <li>slash_2: yoko-giri, flat from right to left.</li>
 *   <li>slash_3: shomen, overhead straight down.</li>
 * </ul>
 *
 * <p>Timing uses the strike windows of {@link SlashVfx}: wind-up eases into a
 * cocked pose a little before the path start, the strike runs the path
 * linearly, the follow-through runs a little past its end, then the hand
 * eases back to rest. A new swing starts from the current pose, so chained
 * cuts never snap.</p>
 */
public final class FirstPersonSlash {

    /** Distance of the path from the eye, blocks: on the blade's forward third (the tip is about 2.3 away). */
    public static final float RADIUS = 1.7F;

    /**
     * Grip (tsuka, middle) at rest in camera space, right hand: vanilla hand
     * origin (0.56, -0.52, -0.72) + the item's firstperson_righthand display
     * (translation 13.75, 0, -14.25 /16, rotation -34, 90, 0) applied to the
     * model's grip at (0, -3, 0)/16 less the -0.5 model offset. Turns happen
     * about this point so the sword pivots in the fist.
     */
    private static final Vector3f GRIP = new Vector3f(0.919F, -0.81F, -0.812F);
    /** Hand offset during a cut: up and in, so the fist comes into view. */
    private static final Vector3f HAND_IN = new Vector3f(-0.40F, 0.33F, 0.0F);
    /**
     * Blade and edge at rest, camera space, right hand. From the item's
     * firstperson_righthand display (rotation -34, 90, 0): the model's +y
     * blade ends up forward and up, its +x edge forward and down.
     */
    private static final Vector3f BLADE0 = new Vector3f(0.0F, 0.829F, -0.559F);
    private static final Vector3f EDGE0 = new Vector3f(0.0F, -0.559F, -0.829F);
    private static final Matrix3f REST_INV = frame(BLADE0, EDGE0, new Matrix3f()).transpose();

    /** Per step: {wind-up end, strike end, recovery end} in ms; the first two match SlashVfx. */
    private static final int[][] TIME = {{100, 220, 520}, {90, 210, 500}, {170, 290, 600}};
    private static final int FOLLOW_MS = 80;
    /** Path position of the cocked wind-up pose (before the start). */
    private static final float[] COCK = {-0.25F, -0.25F, -0.3F};
    /** How far past the end the follow-through runs. */
    private static final float OVERRUN = 0.12F;

    /** Dev only: env KIMETSU_FPSLOW=n plays cuts n times slower, for frame checks. */
    private static final float SLOW = slowFactor();

    private static int step;
    private static long start;
    private static final Quaternionf FROM_Q = new Quaternionf();
    private static final Vector3f FROM_OFF = new Vector3f();
    private static final Quaternionf Q = new Quaternionf();
    private static final Vector3f OFF = new Vector3f();
    private static final Quaternionf TMP_Q = new Quaternionf();
    private static final Vector3f TMP_OFF = new Vector3f();
    private static final Quaternionf IDENTITY = new Quaternionf();
    private static final Vector3f ZERO = new Vector3f();

    private FirstPersonSlash() {
    }

    // ------------------------------------------------------------------ path

    /**
     * Point of step {@code n}'s path at {@code u} (0 = start, 1 = end; values
     * outside run on along the same curve), view frame: x right, y up, z
     * forward, blocks from the eye, right hand. The path's plane is kept off
     * the eye, or it would project to a straight line.
     */
    public static void arc(int n, float u, Vector3f out) {
        if (n == 3) { // top to bottom, in a plane right of the eye
            float b = (55.0F - 100.0F * u) * Mth.DEG_TO_RAD;
            out.set(0.32F, RADIUS * Mth.sin(b), RADIUS * Mth.cos(b));
        } else { // right to left, in a plane below the eye; slash_1 rolls it, right side high
            float a = (42.0F - 84.0F * u) * Mth.DEG_TO_RAD;
            float roll = (n == 1 ? 30.0F : 0.0F) * Mth.DEG_TO_RAD;
            float sx = RADIUS * Mth.sin(a);
            float sy = -0.22F;
            out.set(sx * Mth.cos(roll) - sy * Mth.sin(roll), sx * Mth.sin(roll) + sy * Mth.cos(roll), RADIUS * Mth.cos(a));
        }
    }

    // ------------------------------------------------------------------ state

    /** The local player started {@code combat.slash_<n>}. */
    static void start(int n) {
        if (n < 1 || n > TIME.length) {
            return;
        }
        long now = Util.getMillis();
        if (!sample(now, FROM_Q, FROM_OFF)) { // continue from the current pose
            FROM_Q.identity();
            FROM_OFF.zero();
        }
        step = n;
        start = now;
    }

    private static float elapsed(long now) {
        return (now - start) / SLOW;
    }

    /** True while a cut owns the first-person hand. */
    public static boolean active() {
        return step != 0 && elapsed(Util.getMillis()) < TIME[step - 1][2];
    }

    /** 1 during the cut, easing to 0 on recovery (holds off the vanilla post-attack dip). */
    public static float weight() {
        if (!active()) {
            return 0.0F;
        }
        int[] time = TIME[step - 1];
        float t = elapsed(Util.getMillis());
        float recover = time[1] + FOLLOW_MS;
        return t <= recover ? 1.0F : 1.0F - smooth((t - recover) / (time[2] - recover));
    }

    /** @return true if a pose was pushed (the caller must pop it) */
    public static boolean push(HumanoidArm arm, PoseStack pose) {
        if (!sample(Util.getMillis(), Q, OFF)) {
            return false;
        }
        boolean left = arm == HumanoidArm.LEFT;
        // Left hand: mirror x (a quaternion mirrors in x by negating its y and z).
        float side = left ? -1.0F : 1.0F;
        Quaternionf q = left ? TMP_Q.set(Q.x, -Q.y, -Q.z, Q.w) : Q;
        pose.pushPose();
        pose.translate((OFF.x + GRIP.x) * side, OFF.y + GRIP.y, OFF.z + GRIP.z);
        pose.mulPose(q);
        pose.translate(-GRIP.x * side, -GRIP.y, -GRIP.z);
        return true;
    }

    /** Pose at {@code now} (right hand); false when no cut runs. */
    private static boolean sample(long now, Quaternionf q, Vector3f off) {
        if (step == 0) {
            return false;
        }
        int[] time = TIME[step - 1];
        float t = elapsed(now);
        if (t >= time[2]) {
            step = 0;
            return false;
        }
        if (t < time[0]) { // wind-up: from the previous pose into the cocked one
            aim(step, COCK[step - 1], TMP_Q, TMP_OFF);
            float k = smooth(t / time[0]);
            FROM_Q.slerp(TMP_Q, k, q);
            FROM_OFF.lerp(TMP_OFF, k, off);
        } else if (t < time[1]) { // strike: along the path, linear
            aim(step, (t - time[0]) / (time[1] - time[0]), q, off);
        } else if (t < time[1] + FOLLOW_MS) { // follow-through: a little past the end
            aim(step, 1.0F + OVERRUN * easeOut((t - time[1]) / FOLLOW_MS), q, off);
        } else { // recover to rest
            float k = smooth((t - time[1] - FOLLOW_MS) / (time[2] - time[1] - FOLLOW_MS));
            aim(step, 1.0F + OVERRUN, TMP_Q, TMP_OFF);
            TMP_Q.slerp(IDENTITY, k, q);
            TMP_OFF.lerp(ZERO, k, off);
        }
        return true;
    }

    /**
     * Hand offset and turn that point the blade at path position {@code u}
     * with the edge facing the way the path runs there.
     */
    private static void aim(int n, float u, Quaternionf q, Vector3f off) {
        Vector3f target = new Vector3f();
        arc(n, u, target);
        target.z = -target.z; // view frame -> camera space (forward is -z)
        // The hand rides a little toward the cut, and up into view.
        off.set(HAND_IN).add(target.x * 0.12F, target.y * 0.12F, 0.0F);
        Vector3f hand = new Vector3f(GRIP).add(off);
        Vector3f blade = new Vector3f(target).sub(hand).normalize();

        float uc = Mth.clamp(u, 0.02F, 0.98F);
        Vector3f a = new Vector3f();
        Vector3f b = new Vector3f();
        arc(n, uc - 0.02F, a);
        arc(n, uc + 0.02F, b);
        Vector3f travel = b.sub(a);
        travel.z = -travel.z;
        Vector3f edge = travel.sub(new Vector3f(blade).mul(travel.dot(blade)));
        if (edge.lengthSquared() < 1.0E-6F) {
            edge.set(EDGE0);
        }
        edge.normalize();

        Matrix3f m = frame(blade, edge, new Matrix3f()).mul(REST_INV);
        q.setFromNormalized(m);
    }

    /** Columns: blade, edge, blade x edge. */
    private static Matrix3f frame(Vector3f blade, Vector3f edge, Matrix3f out) {
        Vector3f third = new Vector3f(blade).cross(edge);
        return out.set(blade, edge, third);
    }

    private static float slowFactor() {
        try {
            String v = System.getenv("KIMETSU_FPSLOW");
            return v == null ? 1.0F : Math.max(1.0F, Float.parseFloat(v));
        } catch (NumberFormatException e) {
            return 1.0F;
        }
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float easeOut(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - (1.0F - x) * (1.0F - x);
    }
}
