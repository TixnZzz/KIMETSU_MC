package com.kimetsu.eternalnight.client.anim;

import net.minecraft.util.Mth;

import java.util.Arrays;

/**
 * Offsets from the bind pose for every {@link Rig} slot:
 * {@code [xRot, yRot, zRot, x, y, z]} in radians and pixels, model space.
 */
public final class Pose {

    final float[][] values = new float[Rig.COUNT][6];
    final boolean[] keyed = new boolean[Rig.COUNT];

    public void clear() {
        for (float[] v : values) {
            Arrays.fill(v, 0.0F);
        }
        Arrays.fill(keyed, false);
    }

    /** this = lerp(this, other, weight) for every bone {@code other} keys. */
    public void blendFrom(Pose other, float weight) {
        if (weight <= 0.0F) {
            return;
        }
        for (int bone = 0; bone < Rig.COUNT; bone++) {
            if (!other.keyed[bone]) {
                continue;
            }
            float[] a = values[bone];
            float[] b = other.values[bone];
            for (int i = 0; i < 6; i++) {
                a[i] = Mth.lerp(weight, a[i], b[i]);
            }
            keyed[bone] = true;
        }
    }

    /** Only one bone: this[bone] = lerp(this[bone], other[bone], weight). */
    public void blendBone(Pose other, int bone, float weight) {
        if (weight <= 0.0F || !other.keyed[bone]) {
            return;
        }
        float[] a = values[bone];
        float[] b = other.values[bone];
        for (int i = 0; i < 6; i++) {
            a[i] = Mth.lerp(weight, a[i], b[i]);
        }
        keyed[bone] = true;
    }

    /** Adds another pose's bone on top of this one (for small offsets such as the stance twist). */
    public void addBone(Pose other, int bone, float weight) {
        if (weight <= 0.0F || !other.keyed[bone]) {
            return;
        }
        float[] a = values[bone];
        float[] b = other.values[bone];
        for (int i = 0; i < 6; i++) {
            a[i] += b[i] * weight;
        }
        keyed[bone] = true;
    }

    /** Mirrors left and right, for left-handed characters (clips are made right-handed). */
    public void mirror() {
        float[][] copy = new float[Rig.COUNT][];
        boolean[] keyCopy = keyed.clone();
        for (int bone = 0; bone < Rig.COUNT; bone++) {
            copy[bone] = values[bone].clone();
        }
        for (int bone = 0; bone < Rig.COUNT; bone++) {
            int from = Rig.mirror(bone);
            float[] src = copy[from];
            float[] dst = values[bone];
            dst[0] = src[0];
            dst[1] = -src[1];
            dst[2] = -src[2];
            dst[3] = -src[3];
            dst[4] = src[4];
            dst[5] = src[5];
            keyed[bone] = keyCopy[from];
        }
    }
}
