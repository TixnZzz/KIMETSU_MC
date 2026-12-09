package com.kimetsu.eternalnight.client.camera;

import java.util.HashMap;
import java.util.Map;

/**
 * Camera profile per skill clip name ({@code skill.<style>_<n>}).
 *
 * <p>Ticks match the server schedule in {@code WaterForms} / {@code surface_slash.json};
 * the comment on each line names the server tick it follows. Rules of thumb:
 * pull out (dist up) for wide AoE so the whole VFX fits; push in (dist down)
 * for a single-target strike; widen FOV a little for speed (dash, thrust);
 * punch only on the heavy hits that already have camera shake.
 * A {@code skill.*} clip with no entry gets {@link #FALLBACK}.
 */
public final class SkillCameraProfiles {

    private static final Map<String, CameraProfile> PROFILES = new HashMap<>();

    /** Gentle pull-out for any skill without its own profile. */
    public static final CameraProfile FALLBACK = CameraProfile.builder()
            .key(5, 1.12F, 1.02F, 0.15F)
            .hold(14)
            .restBy(28);

    static {
        // Thread 1 Thread Cut: three threads t0..2, hits t2..4 -> small push, tiny punch
        register("skill.thread_1", CameraProfile.builder()
                .key(3, 1.06F, 1.03F, 0.1F)
                .punch(3, -0.02F, 3)
                .hold(8)
                .restBy(20));

        // Thread 3 Cutting Wheel: forms t0..3 at the hand, rolls out to 14 blocks by ~t17 -> pull back to see it leave
        register("skill.thread_3", CameraProfile.builder()
                .key(4, 1.14F, 1.03F, 0.2F)
                .key(10, 1.22F, 1.04F, 0.3F)
                .hold(16)
                .restBy(30));

        // Thread 4 Cutting Cage: dome rises t0..4 at the aim point, cut t8 (server shake) -> lift and look down
        register("skill.thread_4", CameraProfile.builder()
                .key(4, 1.2F, 1.02F, 0.8F)
                .punch(8, -0.05F, 5)
                .hold(14)
                .restBy(28));

        // Thread 2 Spider Web: ball flies, web lands -> small push
        register("skill.thread_2", CameraProfile.builder().key(4, 1.1F, 1.02F, 0.15F).hold(10).restBy(22));
        // Thread 5 Thread Pull: yank at t2 -> quick punch
        register("skill.thread_5", CameraProfile.builder().key(2, 1.05F, 1.05F, 0.05F).punch(2, -0.03F, 3).hold(6).restBy(16));
        // Thread 6 Web Wall: net opens t0..4 in front -> pull back to frame it
        register("skill.thread_6", CameraProfile.builder().key(4, 1.15F, 1.02F, 0.2F).hold(12).restBy(24));
        // Thread 7 Snare: crouch, low and close
        register("skill.thread_7", CameraProfile.builder().key(3, 1.05F, 1.0F, -0.1F).hold(10).restBy(20));
        // Thread 8 Blood Thread: palm cut, clench t6 -> push in, small punch
        register("skill.thread_8", CameraProfile.builder().key(4, 0.92F, 0.98F, 0.1F).punch(6, -0.03F, 4).hold(12).restBy(24));
        // Thread 9 Whip: lashes t0, t4, t8 (finisher) -> widen, punch on the finisher
        register("skill.thread_9", CameraProfile.builder().key(3, 1.1F, 1.04F, 0.1F).punch(8, -0.04F, 4).hold(14).restBy(26));
        // Thread 10 Sky Threads: spears land t5..t17 -> lift high to see the area
        register("skill.thread_10", CameraProfile.builder().key(5, 1.25F, 1.03F, 0.9F).hold(18).restBy(32));
        // Thread 11 ULT Cage of Death: cut t4 (server shake) -> big pull out and lift, heavy punch
        register("skill.thread_11", CameraProfile.builder().key(2, 1.35F, 1.05F, 1.0F).punch(4, -0.07F, 6).hold(18).restBy(34));

        // Flame Breathing (FlameForms + ability/flame/*.json timing).
        // 1 Unknowing Fire: dash t0, cut t2 -> speed feel, quick settle
        register("skill.flame_1", CameraProfile.builder().key(2, 1.0F, 1.07F, 0.05F).key(8, 1.1F, 1.02F, 0.15F).restBy(20));
        // 2 Rising Scorching Sun: rising cut t1 -> small lift to see the arc
        register("skill.flame_2", CameraProfile.builder().key(3, 1.1F, 1.02F, 0.45F).hold(10).restBy(22));
        // 3 Blazing Universe: leap, slam t4 (shake)
        register("skill.flame_3", CameraProfile.builder().key(3, 1.25F, 1.03F, 0.6F).punch(4, -0.06F, 6).hold(12).restBy(26));
        // 4 Blooming Flame Undulation: waves t0..10 around the user
        register("skill.flame_4", CameraProfile.builder().key(4, 1.18F, 1.02F, 0.3F).hold(14).restBy(26));
        // 5 Flame Tiger: wind-up t0..4, tiger pounces 8 blocks, bite t12 (shake)
        register("skill.flame_5", CameraProfile.builder().key(4, 1.3F, 1.04F, 0.45F).key(10, 1.42F, 1.05F, 0.5F)
                .punch(12, -0.06F, 7).restBy(34));
        // 6 Cinder Crescent: low wave rolls t1..11
        register("skill.flame_6", CameraProfile.builder().key(4, 1.2F, 1.03F, 0.5F).hold(14).restBy(26));
        // 7 Scorching Cross: cuts t1 and t6, X at t8
        register("skill.flame_7", CameraProfile.builder().key(3, 1.1F, 1.02F, 0.2F).punch(6, -0.04F, 5).hold(12).restBy(24));
        // 8 Blazing Cyclone: spins t0/5/10
        register("skill.flame_8", CameraProfile.builder().key(6, 1.32F, 1.03F, 0.5F).hold(16).restBy(30));
        // 9 Rengoku ULT: dragon + dash t1..5, strike t6 (shake 2.0-2.6)
        register("skill.flame_9", CameraProfile.builder().key(3, 1.35F, 1.08F, 0.6F).punch(6, -0.08F, 8)
                .key(10, 1.5F, 1.05F, 0.7F).restBy(40));
        // 10 Blazing Step: quick dash
        register("skill.flame_10", CameraProfile.builder().key(2, 1.0F, 1.06F, 0.0F).restBy(14));

        // 1 Surface Slash: wave flies 3..15, cooldown 30 -> small, quick
        register("skill.water_1", CameraProfile.builder()
                .key(3, 1.08F, 1.03F, 0.1F)
                .hold(12)
                .restBy(24));

        // 2 Water Wheel: somersault, wheel lands t6, rolls ahead t8..16
        register("skill.water_2", CameraProfile.builder()
                .key(5, 1.18F, 1.02F, 0.35F)
                .punch(6, -0.04F, 5)
                .key(10, 1.28F, 1.04F, 0.4F)
                .hold(18)
                .restBy(32));

        // 3 Flowing Dance: 3 lunges t0/5/10 reaching ~7-8 blocks ahead
        register("skill.water_3", CameraProfile.builder()
                .key(5, 1.2F, 1.05F, 0.25F)
                .hold(14)
                .restBy(28));

        // 4 Striking Tide: rising cuts t0/5/10, biggest at t10 (shake)
        register("skill.water_4", CameraProfile.builder()
                .key(4, 1.1F, 1.02F, 0.2F)
                .key(9, 1.3F, 1.03F, 0.5F)
                .punch(10, -0.05F, 6)
                .hold(16)
                .restBy(30));

        // 5 Blessed Rain: one merciful cut on the nearest target -> small push in,
        // lifted so the player's back does not hide the target
        register("skill.water_5", CameraProfile.builder()
                .key(3, 0.93F, 0.96F, 0.4F)
                .hold(10)
                .restBy(22));

        // 6 Whirlpool: vortex t0..16, erupts t20 (shake) -> pull out and up
        register("skill.water_6", CameraProfile.builder()
                .key(8, 1.35F, 1.04F, 0.6F)
                .hold(19)
                .punch(20, 0.05F, 6)
                .key(24, 1.4F, 1.05F, 0.7F)
                .restBy(38));

        // 7 Drop Ripple Thrust: dash + jet t0 -> speed feel (wide FOV), then settle
        register("skill.water_7", CameraProfile.builder()
                .key(2, 0.95F, 1.09F, 0)
                .key(8, 1.12F, 1.03F, 0.15F)
                .restBy(20));

        // 8 Waterfall Basin: leap t0, slam down t6, impact t10 (shake 2.4)
        register("skill.water_8", CameraProfile.builder()
                .key(5, 1.3F, 1.04F, 0.8F)
                .key(9, 1.4F, 1.06F, 0.6F)
                .punch(10, -0.07F, 7)
                .key(14, 1.32F, 1.02F, 0.35F)
                .restBy(30));

        // 9 Splashing Water Flow: glide dash, 6 steps t0..15
        register("skill.water_9", CameraProfile.builder()
                .key(4, 1.2F, 1.08F, 0.2F)
                .hold(16)
                .restBy(28));

        // 10 Constant Flux: dragon coils t0..20, dives t26 (shake 2.6)
        register("skill.water_10", CameraProfile.builder()
                .key(8, 1.42F, 1.03F, 0.6F)
                .key(24, 1.55F, 1.05F, 0.9F)
                .punch(26, 0.07F, 8)
                .key(28, 1.45F, 1.1F, 0.7F)
                .restBy(44));

        // 11 Dead Calm: the calm is now the hold (key held, charge ring grows);
        // the clip starts at its sweep on release and the ring bursts at t3.
        register("skill.water_11", CameraProfile.builder()
                .key(2, 1.1F, 1.0F, 0.25F)
                .punch(3, 0.06F, 6)
                .key(6, 1.35F, 1.05F, 0.45F)
                .hold(12)
                .restBy(26));
    }

    private SkillCameraProfiles() {
    }

    public static void register(String clip, CameraProfile profile) {
        PROFILES.put(clip, profile);
    }

    /** Profile for a clip, the fallback for other {@code skill.*} clips, or null. */
    public static CameraProfile forClip(String clip) {
        CameraProfile p = PROFILES.get(clip);
        if (p == null && clip.startsWith("skill.")) {
            return FALLBACK;
        }
        return p;
    }
}
