package com.kimetsu.eternalnight.character;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Severed arms (Tin 2026-12-03, D-016): a hit between two characters has a 1%
 * critical chance; a critical cuts off one of the <b>target's</b> arms.
 * Human: the off-hand arm only. Demon: off-hand arm first, the sword arm on a second critical. Arms grow back on respawn.
 * Pure, unit tested.
 */
public final class InjuryRules {

    public static final String SEVERED_ARM = "severed_arm";
    public static final String LEFT_ARM = "left_arm";
    public static final String RIGHT_ARM = "right_arm";

    /** 1% per hit. Dev runs may override with {@code -Dkimetsu.critChance=1.0}. */
    public static final double CRIT_CHANCE = 0.01D;

    private InjuryRules() {
    }

    public static double critChance() {
        String override = System.getProperty("kimetsu.critChance");
        if (override != null) {
            try {
                return Math.max(0.0D, Math.min(1.0D, Double.parseDouble(override)));
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return CRIT_CHANCE;
    }

    public static boolean rollCrit(RandomGenerator random, double chance) {
        return random.nextDouble() < chance;
    }

    public static int severedArms(List<CharacterProfile.Injury> injuries) {
        int count = 0;
        if (injuries != null) {
            for (CharacterProfile.Injury injury : injuries) {
                if (SEVERED_ARM.equals(injury.type)) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Human 1 arm, demon 2 (Tin 2026-12-03: demons regenerate, so they can lose both). */
    public static int maxSeveredArms(String faction) {
        return Faction.DEMON.name().equals(faction) ? 2 : 1;
    }

    /**
     * Which arm a critical cuts off, or null when no arm can be cut.
     * First critical: the off-hand arm {@code offArm}, so the sword arm stays.
     * Human: that is all. Demon: a second critical takes the sword arm too.
     */
    public static String armToSever(String faction, List<CharacterProfile.Injury> injuries, String offArm,
                                    RandomGenerator random) {
        int lost = severedArms(injuries);
        if (lost >= maxSeveredArms(faction)) {
            return null;
        }
        if (lost == 0) {
            return offArm;
        }
        return LEFT_ARM.equals(offArm) ? RIGHT_ARM : LEFT_ARM;
    }
    /** Bit mask for the model: bit0 = right arm gone, bit1 = left arm gone. */
    public static int limbMask(List<CharacterProfile.Injury> injuries) {
        int mask = 0;
        if (injuries != null) {
            for (CharacterProfile.Injury injury : injuries) {
                if (SEVERED_ARM.equals(injury.type)) {
                    mask |= RIGHT_ARM.equals(injury.part) ? 1 : LEFT_ARM.equals(injury.part) ? 2 : 0;
                }
            }
        }
        return mask;
    }

    public static boolean isArmGone(int mask, String arm) {
        return (mask & (RIGHT_ARM.equals(arm) ? 1 : 2)) != 0;
    }
}
