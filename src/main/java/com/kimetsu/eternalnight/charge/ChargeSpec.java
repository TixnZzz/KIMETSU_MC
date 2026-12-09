package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

/**
 * How one hold-and-release form holds, and (Dead Calm) charges. Read from the form's own JSON
 * ({@code charge.*} values), so client and server use the same numbers.
 * No Minecraft types: unit tested.
 *
 * <ul>
 *   <li>{@code charge.min_ticks}: held shorter = the weakest version (a tap still casts).</li>
 *   <li>{@code charge.max_ticks}: full power. Holding longer gives nothing more (cap).</li>
 *   <li>{@code charge.hold_limit_ticks}: held this long = the form fires by itself.</li>
 *   <li>{@code charge.move_slow}: movement speed lost while charging (0.7 = 70 % slower).</li>
 *   <li>{@code charge.hit_penalty_ticks}: charge lost when hit by a player or mob.</li>
 * </ul>
 */
public record ChargeSpec(int form, int minTicks, int maxTicks, int holdLimitTicks,
                         double moveSlow, int hitPenaltyTicks, boolean charges) {

    static final String[] REQUIRED = {
            "charge.min_ticks", "charge.max_ticks", "charge.hold_limit_ticks",
            "charge.move_slow", "charge.hit_penalty_ticks"
    };

    public static boolean isChargeable(AbilityDefinition def) {
        return def != null && def.values().containsKey("charge.max_ticks");
    }

    public static ChargeSpec from(AbilityDefinition def) {
        for (String key : REQUIRED) {
            def.num(key);
        }
        ChargeSpec spec = new ChargeSpec(def.form(),
                def.ticks("charge.min_ticks"),
                def.ticks("charge.max_ticks"),
                def.ticks("charge.hold_limit_ticks"),
                def.num("charge.move_slow"),
                def.ticks("charge.hit_penalty_ticks"),
                true);
        spec.validate(def.id());
        return spec;
    }

    /** A form that only holds its pose: no power, no hit penalty. */
    public static ChargeSpec holdOnly(int form, int holdLimitTicks, double moveSlow) {
        ChargeSpec spec = new ChargeSpec(form, 0, 1, holdLimitTicks, moveSlow, 0, false);
        spec.validate("hold rules");
        return spec;
    }

    /** 0..1 power for this many held ticks: 0 up to min, linear to 1 at max, then capped. */
    public double power(int chargedTicks) {
        if (chargedTicks <= minTicks) {
            return 0.0D;
        }
        if (chargedTicks >= maxTicks) {
            return 1.0D;
        }
        return (chargedTicks - minTicks) / (double) (maxTicks - minTicks);
    }

    /** Same as {@link #power(int)} for a fractional tick count (client drawing). */
    public double power(double chargedTicks) {
        if (chargedTicks <= minTicks) {
            return 0.0D;
        }
        if (chargedTicks >= maxTicks) {
            return 1.0D;
        }
        return (chargedTicks - minTicks) / (maxTicks - minTicks);
    }

    /** min + (max - min) * power, power clamped to 0..1 (the cap). */
    public static double lerp(double min, double max, double power) {
        double p = Math.max(0.0D, Math.min(1.0D, power));
        return min + (max - min) * p;
    }

    public boolean full(int chargedTicks) {
        return chargedTicks >= maxTicks;
    }

    private void validate(String source) {
        check(source, "charge.min_ticks", minTicks >= 0);
        check(source, "charge.max_ticks", maxTicks > minTicks && maxTicks <= 200);
        check(source, "charge.hold_limit_ticks", holdLimitTicks >= maxTicks && holdLimitTicks <= 400);
        check(source, "charge.move_slow", moveSlow >= 0.0D && moveSlow <= 1.0D);
        check(source, "charge.hit_penalty_ticks", hitPenaltyTicks >= 0);
    }

    private static void check(String source, String key, boolean ok) {
        if (!ok) {
            throw new IllegalArgumentException(source + ": value '" + key + "' out of range");
        }
    }
}
