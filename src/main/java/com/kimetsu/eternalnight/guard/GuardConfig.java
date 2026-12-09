package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import java.io.IOException;

/**
 * Guard numbers from {@code kimetsu-eternal-night/ability/common/guard.json}.
 * No Minecraft types, so the rules are unit tested.
 */
public record GuardConfig(
        double arcDegrees,
        double moveSlow,
        double swordReduction,
        int swordPerfectWindow,
        double fistReduction,
        int fistPerfectWindow,
        int perfectRearmTicks,
        int perfectChainTicks,
        int staggerTicks,
        int staggerSlownessLevel,
        int staggerWeaknessLevel,
        double staggerKnockback,
        double staggerMaxDistance,
        double blockStaminaCost,
        int maxTogglesPerSecond
) {

    public static final String RESOURCE = "kimetsu-eternal-night/ability/common/guard.json";

    static final String[] REQUIRED = {
            "arc_degrees", "move_slow",
            "sword.reduction", "sword.perfect_window_ticks",
            "fist.reduction", "fist.perfect_window_ticks",
            "perfect.rearm_ticks", "perfect.chain_ticks",
            "stagger.ticks", "stagger.slowness_level", "stagger.weakness_level",
            "stagger.knockback", "stagger.max_distance",
            "stamina.block_cost", "input.max_toggles_per_second"
    };

    public static GuardConfig from(AbilityDefinition def) {
        GuardConfig config = new GuardConfig(
                def.num("arc_degrees"),
                def.num("move_slow"),
                def.num("sword.reduction"),
                def.ticks("sword.perfect_window_ticks"),
                def.num("fist.reduction"),
                def.ticks("fist.perfect_window_ticks"),
                def.ticks("perfect.rearm_ticks"),
                def.ticks("perfect.chain_ticks"),
                def.ticks("stagger.ticks"),
                def.ticks("stagger.slowness_level"),
                def.ticks("stagger.weakness_level"),
                def.num("stagger.knockback"),
                def.num("stagger.max_distance"),
                def.num("stamina.block_cost"),
                def.ticks("input.max_toggles_per_second"));
        config.validate(def.id());
        return config;
    }

    public static GuardConfig load() throws IOException {
        return from(AbilityDefinition.load(RESOURCE, REQUIRED));
    }

    public double reduction(boolean sword) {
        return sword ? swordReduction : fistReduction;
    }

    public int perfectWindow(boolean sword) {
        return sword ? swordPerfectWindow : fistPerfectWindow;
    }

    private void validate(String source) {
        check(source, "arc_degrees", arcDegrees > 0 && arcDegrees <= 360);
        check(source, "move_slow", moveSlow >= 0 && moveSlow < 1);
        check(source, "sword.reduction", swordReduction >= 0 && swordReduction <= 1);
        check(source, "fist.reduction", fistReduction >= 0 && fistReduction <= 1);
        check(source, "perfect_window_ticks", swordPerfectWindow >= 0 && fistPerfectWindow >= 0);
        check(source, "perfect.rearm_ticks", perfectRearmTicks >= 0);
        check(source, "input.max_toggles_per_second", maxTogglesPerSecond > 0);
    }

    private static void check(String source, String key, boolean ok) {
        if (!ok) {
            throw new IllegalArgumentException(source + ": value '" + key + "' out of range");
        }
    }
}
