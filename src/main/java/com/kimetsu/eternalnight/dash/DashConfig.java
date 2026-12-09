package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import java.io.IOException;

/**
 * Dash numbers from {@code kimetsu-eternal-night/ability/common/dash.json}.
 * No Minecraft types, so the rules are unit tested. Server and client read
 * the same file: the server decides, the client only predicts its own move.
 */
public record DashConfig(
        double distance,
        int moveTicks,
        double easePower,
        double backScale,
        double sideScale,
        double airScale,
        boolean noInputBack,
        int maxCharges,
        int rechargeTicks,
        int minIntervalTicks,
        int iframeStartTicks,
        int iframeTicks,
        int lockTicks,
        int maxAirDashes,
        double foodExhaustion,
        int maxPerSecond
) {

    public static final String RESOURCE = "kimetsu-eternal-night/ability/common/dash.json";

    static final String[] REQUIRED = {
            "move.distance", "move.ticks", "move.ease_power", "move.back_scale", "move.side_scale",
            "move.air_scale", "move.no_input_back",
            "charges.max", "charges.recharge_ticks", "min_interval_ticks",
            "iframe.start_ticks", "iframe.ticks", "lock.ticks",
            "air.max_dashes", "food.exhaustion", "input.max_per_second"
    };

    private static DashConfig loaded;

    public static DashConfig from(AbilityDefinition def) {
        DashConfig config = new DashConfig(
                def.num("move.distance"),
                def.ticks("move.ticks"),
                def.num("move.ease_power"),
                def.num("move.back_scale"),
                def.num("move.side_scale"),
                def.num("move.air_scale"),
                def.num("move.no_input_back") != 0.0D,
                def.ticks("charges.max"),
                def.ticks("charges.recharge_ticks"),
                def.ticks("min_interval_ticks"),
                def.ticks("iframe.start_ticks"),
                def.ticks("iframe.ticks"),
                def.ticks("lock.ticks"),
                def.ticks("air.max_dashes"),
                def.num("food.exhaustion"),
                def.ticks("input.max_per_second"));
        config.validate(def.id());
        return config;
    }

    public static DashConfig get() {
        if (loaded == null) {
            try {
                loaded = from(AbilityDefinition.load(RESOURCE, REQUIRED));
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot load " + RESOURCE, exception);
            }
        }
        return loaded;
    }

    /**
     * Horizontal speed (blocks per tick) for move tick {@code i} of the dash:
     * an ease-out curve whose ticks add up to {@code distance * scale}.
     */
    public double speedAt(int i, double scale) {
        if (i < 0 || i >= moveTicks) {
            return 0.0D;
        }
        double sum = 0.0D;
        for (int k = 0; k < moveTicks; k++) {
            sum += weight(k);
        }
        return distance * scale * weight(i) / sum;
    }

    private double weight(int k) {
        return Math.pow(1.0D - (double) k / moveTicks, easePower);
    }

    /** Distance scale for an input direction (forward/strafe in -1..1). */
    public double scaleFor(int forward, int strafe, boolean air) {
        double scale = forward < 0 ? backScale : forward == 0 && strafe != 0 ? sideScale : 1.0D;
        return air ? scale * airScale : scale;
    }

    private void validate(String source) {
        check(source, "move.distance", distance > 0 && distance <= 12);
        check(source, "move.ticks", moveTicks >= 1 && moveTicks <= 20);
        check(source, "move.ease_power", easePower >= 0);
        check(source, "charges.max", maxCharges >= 1);
        check(source, "charges.recharge_ticks", rechargeTicks >= 1);
        check(source, "min_interval_ticks", minIntervalTicks >= 0);
        check(source, "iframe.ticks", iframeTicks >= 0 && iframeStartTicks >= 0);
        check(source, "lock.ticks", lockTicks >= 0);
        check(source, "air.max_dashes", maxAirDashes >= 0);
        check(source, "input.max_per_second", maxPerSecond > 0);
    }

    private static void check(String source, String key, boolean ok) {
        if (!ok) {
            throw new IllegalArgumentException(source + ": value '" + key + "' out of range");
        }
    }
}
