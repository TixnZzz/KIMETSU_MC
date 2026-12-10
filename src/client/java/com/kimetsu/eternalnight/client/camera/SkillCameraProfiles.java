package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.camera.SkillFrame;

import java.util.HashMap;
import java.util.Map;

/**
 * Hand-tuned camera frames per skill clip ({@code skill.<style>_<n>}), in blocks.
 *
 * <p>These override the automatic frame from the ability data ({@link SkillFrames}).
 * Use them where the VFX is bigger than the hitbox (dragons, tigers, domes) or
 * where the form has no data file (Water 2..10, Flame, Thread). Ticks follow the
 * server schedule; {@code holdEnd} is when the slow return starts. Distance is
 * 4.5 (rest) .. 10; the ULT flag turns on the side shift.
 */
public final class SkillCameraProfiles {

    private static final Map<String, SkillFrame> FRAMES = new HashMap<>();

    static {
        // Thread (demon). 11 is the ULT.
        put("skill.thread_1", SkillFrame.of(4.8F, 0.1F, 1.03F, 8, false).punch(3, -0.02F, 3));
        put("skill.thread_2", SkillFrame.of(5.2F, 0.15F, 1.02F, 10, false));
        put("skill.thread_3", SkillFrame.of(6.5F, 0.3F, 1.04F, 16, false)); // wheel rolls out to 14 blocks
        put("skill.thread_4", SkillFrame.of(6.5F, 0.8F, 1.02F, 14, false).punch(8, -0.05F, 5)); // dome
        put("skill.thread_5", SkillFrame.of(4.8F, 0.05F, 1.05F, 6, false).punch(2, -0.03F, 3));
        put("skill.thread_6", SkillFrame.of(5.6F, 0.2F, 1.02F, 12, false));
        put("skill.thread_7", SkillFrame.of(4.6F, 0F, 1.0F, 10, false));
        put("skill.thread_8", SkillFrame.of(4.5F, 0.1F, 0.98F, 12, false).punch(6, -0.03F, 4));
        put("skill.thread_9", SkillFrame.of(5.6F, 0.1F, 1.04F, 14, false).punch(8, -0.04F, 4));
        put("skill.thread_10", SkillFrame.of(8.5F, 0.9F, 1.03F, 18, false)); // sky spears over an area
        put("skill.thread_11", SkillFrame.of(9F, 1.0F, 1.05F, 18, true).punch(4, -0.07F, 6));

        // Flame. 9 is the ULT (Rengoku dragon).
        put("skill.flame_1", SkillFrame.of(4.8F, 0.05F, 1.07F, 8, false));
        put("skill.flame_2", SkillFrame.of(5.4F, 0.45F, 1.02F, 10, false));
        put("skill.flame_3", SkillFrame.of(6.5F, 0.6F, 1.03F, 12, false).punch(4, -0.06F, 6));
        put("skill.flame_4", SkillFrame.of(6F, 0.3F, 1.02F, 14, false));
        put("skill.flame_5", SkillFrame.of(8.5F, 0.5F, 1.05F, 14, false).punch(12, -0.06F, 7)); // tiger
        put("skill.flame_6", SkillFrame.of(6.2F, 0.5F, 1.03F, 14, false));
        put("skill.flame_7", SkillFrame.of(5.4F, 0.2F, 1.02F, 12, false).punch(6, -0.04F, 5));
        put("skill.flame_8", SkillFrame.of(6.5F, 0.5F, 1.03F, 16, false));
        put("skill.flame_9", SkillFrame.of(9.5F, 0.7F, 1.06F, 18, true).punch(6, -0.08F, 8)); // dragon
        put("skill.flame_10", SkillFrame.of(4.6F, 0F, 1.06F, 4, false));

        // Water. 10 is the dragon, 11 (Dead Calm) the ULT.
        put("skill.water_1", SkillFrame.of(5.2F, 0.1F, 1.03F, 12, false));
        put("skill.water_2", SkillFrame.of(7F, 0.4F, 1.04F, 18, false).punch(6, -0.04F, 5));
        put("skill.water_3", SkillFrame.of(6.5F, 0.25F, 1.05F, 14, false));
        put("skill.water_4", SkillFrame.of(6.2F, 0.5F, 1.03F, 16, false).punch(10, -0.05F, 6));
        put("skill.water_5", SkillFrame.of(4.5F, 0.4F, 0.96F, 10, false));
        put("skill.water_6", SkillFrame.of(8F, 0.7F, 1.05F, 24, false).punch(20, 0.05F, 6)); // whirlpool
        put("skill.water_7", SkillFrame.of(5F, 0F, 1.09F, 8, false));
        put("skill.water_8", SkillFrame.of(8F, 0.8F, 1.06F, 14, false).punch(10, -0.07F, 7)); // basin slam
        put("skill.water_9", SkillFrame.of(6.2F, 0.2F, 1.08F, 16, false));
        put("skill.water_10", SkillFrame.of(10F, 0.9F, 1.05F, 28, false).punch(26, 0.07F, 8)); // dragon
        put("skill.water_11", SkillFrame.of(7.5F, 0.45F, 1.05F, 12, true).punch(3, 0.06F, 6));
    }

    private SkillCameraProfiles() {
    }

    public static void put(String clip, SkillFrame frame) {
        FRAMES.put(clip, frame);
    }

    /** Hand-tuned frame for a clip, or null. */
    public static SkillFrame get(String clip) {
        return FRAMES.get(clip);
    }
}
