package com.kimetsu.eternalnight.client.anim;

import net.minecraft.util.Mth;

/**
 * One animation clip read from a Blockbench {@code .bbmodel}, already in model
 * space: rotations in radians, positions in pixels, y down, character's right
 * = -x, front = -z (the same space as {@link net.minecraft.client.model.geom.ModelPart}).
 *
 * <p>Bones are the fixed {@link Rig} slots. A clip only drives the bones it
 * has keyframes for; {@link #keys(int)} tells which.</p>
 */
public final class AnimClip {

    public enum Interp { LINEAR, CATMULLROM, STEP }

    /** One keyframe: time in seconds, value in model space, how to reach the next key. */
    record Key(float time, float x, float y, float z, Interp interp) {
    }

    /** Sorted keys of one channel (rotation or position) of one bone. */
    static final class Channel {
        final Key[] keys;

        Channel(Key[] keys) {
            this.keys = keys;
        }

        void sample(float t, float[] out, int offset) {
            Key[] k = keys;
            if (t <= k[0].time()) {
                out[offset] = k[0].x();
                out[offset + 1] = k[0].y();
                out[offset + 2] = k[0].z();
                return;
            }
            int last = k.length - 1;
            if (t >= k[last].time()) {
                out[offset] = k[last].x();
                out[offset + 1] = k[last].y();
                out[offset + 2] = k[last].z();
                return;
            }
            int i = 0;
            while (i < last - 1 && k[i + 1].time() <= t) {
                i++;
            }
            Key a = k[i];
            Key b = k[i + 1];
            float span = b.time() - a.time();
            float f = span <= 0.0F ? 1.0F : (t - a.time()) / span;
            switch (a.interp()) {
                case STEP -> {
                    out[offset] = a.x();
                    out[offset + 1] = a.y();
                    out[offset + 2] = a.z();
                }
                case CATMULLROM -> {
                    Key p0 = k[Math.max(0, i - 1)];
                    Key p3 = k[Math.min(last, i + 2)];
                    out[offset] = Mth.catmullrom(f, p0.x(), a.x(), b.x(), p3.x());
                    out[offset + 1] = Mth.catmullrom(f, p0.y(), a.y(), b.y(), p3.y());
                    out[offset + 2] = Mth.catmullrom(f, p0.z(), a.z(), b.z(), p3.z());
                }
                default -> {
                    out[offset] = Mth.lerp(f, a.x(), b.x());
                    out[offset + 1] = Mth.lerp(f, a.y(), b.y());
                    out[offset + 2] = Mth.lerp(f, a.z(), b.z());
                }
            }
        }
    }

    public final String name;
    /** Length in seconds. */
    public final float length;
    /** Loops forever (locomotion, reading) instead of playing once. */
    public final boolean loop;
    final Channel[] rotation = new Channel[Rig.COUNT];
    final Channel[] position = new Channel[Rig.COUNT];

    AnimClip(String name, float length, boolean loop) {
        this.name = name;
        this.length = Math.max(0.05F, length);
        this.loop = loop;
    }

    /** True if the clip moves this bone at all. */
    public boolean keys(int bone) {
        return rotation[bone] != null || position[bone] != null;
    }

    /**
     * Writes the clip's pose at {@code seconds} into {@code pose} for every bone
     * the clip keys, and marks them. Looping clips wrap; others hold the end.
     */
    public void sample(float seconds, Pose pose) {
        float t = loop ? Mth.positiveModulo(seconds, length) : Mth.clamp(seconds, 0.0F, length);
        for (int bone = 0; bone < Rig.COUNT; bone++) {
            if (rotation[bone] != null) {
                rotation[bone].sample(t, pose.values[bone], 0);
                pose.keyed[bone] = true;
            }
            if (position[bone] != null) {
                position[bone].sample(t, pose.values[bone], 3);
                pose.keyed[bone] = true;
            }
        }
    }
}
