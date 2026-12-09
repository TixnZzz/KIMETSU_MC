package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.progression.StatBalance;

/**
 * Pure damage math, steps 5-8 of {@code docs/combat/DAMAGE_PIPELINE.md}.
 * No Minecraft types, so it is unit tested.
 */
public final class DamageMath {

    private DamageMath() {
    }

    /**
     * Breathing hit in Minecraft health points.
     * Power (sheet scale) x coefficient, to MC scale, then armor, PvP/PvE,
     * level adjustment and the per-hit cap (all from {@link StatBalance}).
     */
    public static double breathing(int str, int tec, double coefficient, boolean pvp,
                                   int attackerLevel, int targetLevel, double targetMaxHp) {
        return breathing(str, tec, coefficient, pvp, attackerLevel, targetLevel, targetMaxHp, false);
    }

    /** {@code ultimate} = the ultimate per-hit cap (38 %) instead of 30 %. */
    public static double breathing(int str, int tec, double coefficient, boolean pvp,
                                   int attackerLevel, int targetLevel, double targetMaxHp, boolean ultimate) {
        double raw = StatBalance.rawDamage(StatBalance.breathingPower(str, tec), coefficient)
                * StatBalance.MC_DAMAGE_SCALE;
        // Step 7 (armor/guard) is not built yet: reduction 0.
        return StatBalance.finalDamage(raw, 0.0D, pvp, attackerLevel, targetLevel, targetMaxHp, ultimate);
    }

    /** Blood Demon Art hit: same pipeline, Blood Art power (StatBalance 2.3). */
    public static double bloodArt(int str, int tec, double coefficient, boolean pvp,
                                  int attackerLevel, int targetLevel, double targetMaxHp) {
        return bloodArt(str, tec, coefficient, pvp, attackerLevel, targetLevel, targetMaxHp, false);
    }

    /** {@code ultimate} = the ultimate per-hit cap (38 %) instead of 30 %. */
    public static double bloodArt(int str, int tec, double coefficient, boolean pvp,
                                  int attackerLevel, int targetLevel, double targetMaxHp, boolean ultimate) {
        double raw = StatBalance.rawDamage(StatBalance.bloodArtPower(str, tec), coefficient)
                * StatBalance.MC_DAMAGE_SCALE;
        return StatBalance.finalDamage(raw, 0.0D, pvp, attackerLevel, targetLevel, targetMaxHp, ultimate);
    }
}
