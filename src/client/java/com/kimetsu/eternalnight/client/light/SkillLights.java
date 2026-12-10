package com.kimetsu.eternalnight.client.light;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client-side coloured point lights spawned by skills. The colored-light pass reads
 * {@link #pick}. Lights fade out over their last ticks instead of switching off.
 */
public final class SkillLights {

    /** One light. {@code age} counts up in ticks; rgb is 0xRRGGBB. */
    public static final class Light {
        public final Vec3 pos;
        public final int rgb;
        public final float radius, intensity;
        public final int duration;
        int age;

        Light(Vec3 pos, int rgb, float radius, float intensity, int duration) {
            this.pos = pos; this.rgb = rgb; this.radius = radius; this.intensity = intensity; this.duration = duration;
        }

        /** Current strength at partial tick {@code pt}: quick fade-in, smooth fade-out over the last 40%. */
        public float strength(float pt) {
            float t = (age + pt) / duration;
            float in = Math.min(1f, (age + pt) / 2f);
            float out = t < 0.6f ? 1f : Math.max(0f, 1f - (t - 0.6f) / 0.4f);
            return intensity * in * out * out;
        }
    }

    private static final int MAX_ALIVE = 64;
    private static final List<Light> LIGHTS = new ArrayList<>();

    private SkillLights() {}

    /** Spawn a light at {@code pos}. Safe to call often; oldest lights drop past 64. */
    public static void spawn(Vec3 pos, int rgb, float radius, float intensity, int durationTicks) {
        if (durationTicks <= 0 || radius <= 0f || intensity <= 0f) return;
        if (LIGHTS.size() >= MAX_ALIVE) LIGHTS.remove(0);
        // Floor so every skill light reaches the ground around it and lingers long enough to see (in-game feedback).
        LIGHTS.add(new Light(pos, rgb, Math.max(radius, 7f), intensity, Math.max(durationTicks, 30)));
    }

    /** Called once per client tick. */
    public static void tick() {
        LIGHTS.removeIf(l -> ++l.age >= l.duration);
    }

    public static boolean isEmpty() {
        return LIGHTS.isEmpty();
    }

    /** Up to {@code max} lights nearest the camera, nearest first. */
    public static List<Light> pick(Vec3 camera, int max) {
        List<Light> sorted = new ArrayList<>(LIGHTS);
        sorted.sort(Comparator.comparingDouble(l -> l.pos.distanceToSqr(camera)));
        return sorted.size() <= max ? sorted : sorted.subList(0, max);
    }
}
