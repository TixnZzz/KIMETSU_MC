package com.kimetsu.eternalnight.camera;

import java.util.List;
import java.util.OptionalInt;

/**
 * Camera target of one skill cast. Ticks count from the cast.
 *
 * @param distance camera distance in blocks at full weight (base..max)
 * @param lift     extra pivot rise in blocks (0..1.2)
 * @param fov      FOV multiplier at full weight (0.9..1.12)
 * @param holdEnd  tick the slow return starts
 * @param ult      ULT: camera-only side shift and view turn
 * @param punches  short FOV kicks on heavy hits
 * @param focus    entity id that must stay in frame (future lock-on), empty for none
 */
public record SkillFrame(float distance, float lift, float fov, int holdEnd, boolean ult,
                         List<Punch> punches, OptionalInt focus) {

    public record Punch(float tick, float fov, float length) {
    }

    public SkillFrame {
        distance = CameraMath.clamp(distance, CameraMath.BASE_DISTANCE, CameraMath.MAX_DISTANCE);
        lift = CameraMath.clamp(lift, 0, 1.2F);
        fov = CameraMath.clamp(fov, 0.9F, 1.12F);
        holdEnd = Math.max(CameraMath.OUT_TICKS, holdEnd);
        punches = List.copyOf(punches);
    }

    public static SkillFrame of(float distance, float lift, float fov, int holdEnd, boolean ult) {
        return new SkillFrame(distance, lift, fov, holdEnd, ult, List.of(), OptionalInt.empty());
    }

    public SkillFrame punch(float tick, float fovKick, float length) {
        var list = new java.util.ArrayList<>(punches);
        list.add(new Punch(tick, CameraMath.clamp(fovKick, -0.08F, 0.08F), Math.max(3, length)));
        return new SkillFrame(distance, lift, fov, holdEnd, ult, list, focus);
    }

    /** Ticks until the camera is back at rest. */
    public int length() {
        float end = holdEnd + CameraMath.RETURN_TICKS;
        for (Punch p : punches) {
            end = Math.max(end, p.tick() + p.length());
        }
        return (int) Math.ceil(end);
    }

    /** Sum of the FOV kicks at {@code t}. */
    public float punchAt(float t) {
        float out = 0;
        for (Punch p : punches) {
            float dt = t - p.tick();
            if (dt < 0 || dt > p.length()) {
                continue;
            }
            float w = dt < 1 ? CameraMath.easeInOutSine(dt) : sq(1 - (dt - 1) / (p.length() - 1));
            out += p.fov() * w;
        }
        return out;
    }

    private static float sq(float x) {
        return x * x;
    }
}
