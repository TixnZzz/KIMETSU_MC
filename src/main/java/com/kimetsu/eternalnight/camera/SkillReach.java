package com.kimetsu.eternalnight.camera;

import java.util.Map;

/**
 * How far a data-driven form reaches around the caster, from its step values
 * ({@code s<i>.kind}, {@code s<i>.dist}, {@code s<i>.r} ... as in {@code ability/<art>/form_N.json}).
 *
 * <p>Kinds follow {@code BreathData}: 0 move, 1 capsule, 2 sector, 3 sphere,
 * 4 projectile, 5 zone. Reach = forward movement so far + the largest step extent.
 */
public final class SkillReach {

    private static final int MOVE = 0, CAPSULE = 1, SECTOR = 2, SPHERE = 3, PROJECTILE = 4, ZONE = 5;

    private SkillReach() {
    }

    /** Reach in blocks (0 when the file has no steps). */
    public static float of(Map<String, Double> values) {
        int steps = (int) Math.round(get(values, "steps"));
        double moved = 0, reach = 0;
        for (int i = 0; i < steps; i++) {
            String p = "s" + i + ".";
            int kind = (int) Math.round(get(values, p + "kind"));
            double ext = switch (kind) {
                case MOVE -> {
                    moved += Math.max(0, get(values, p + "dist"));
                    yield 0;
                }
                case CAPSULE -> Math.max(Math.hypot(get(values, p + "f0"), get(values, p + "s0")),
                        Math.hypot(get(values, p + "f1"), get(values, p + "s1"))) + get(values, p + "r");
                case SECTOR -> get(values, p + "r");
                case SPHERE, ZONE -> Math.hypot(get(values, p + "f"), get(values, p + "s")) + get(values, p + "r");
                case PROJECTILE -> Math.min(CameraMath.PROJECTILE_REACH_CAP, get(values, p + "f") + get(values, p + "range"));
                default -> 0;
            };
            double up = get(values, p + "up") + get(values, p + "h");
            reach = Math.max(reach, Math.max(moved + ext, up));
        }
        return (float) reach;
    }

    private static double get(Map<String, Double> values, String key) {
        Double v = values.get(key);
        return v == null || v.isNaN() ? 0 : v;
    }
}
