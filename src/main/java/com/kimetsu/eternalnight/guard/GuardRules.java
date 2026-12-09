package com.kimetsu.eternalnight.guard;

/**
 * Pure guard rules (timing, direction, damage). The server calls these from
 * the damage hook; tests call them directly. See docs/combat/DAMAGE_PIPELINE.md,
 * step 7b.
 */
public final class GuardRules {

    public enum Outcome { NONE, BLOCK, PERFECT }

    private GuardRules() {
    }

    /**
     * What an incoming hit does against this guard.
     *
     * @param frontal   the hit comes from inside the guard arc
     * @param blockable an attack (has an attacker or projectile) that shields could stop
     */
    public static Outcome resolve(GuardConfig config, GuardState state, long now,
                                  boolean frontal, boolean blockable) {
        if (!state.guarding() || !blockable || !frontal) {
            return Outcome.NONE;
        }
        // Multi-hit moves: hits right after a perfect block are perfect too.
        if (now - state.lastPerfectTick() <= config.perfectChainTicks()) {
            return Outcome.PERFECT;
        }
        if (inPerfectWindow(config, state, now)) {
            return Outcome.PERFECT;
        }
        return Outcome.BLOCK;
    }

    /** True during the first {@code perfect_window_ticks} ticks of an armed guard. */
    public static boolean inPerfectWindow(GuardConfig config, GuardState state, long now) {
        long elapsed = now - state.startTick();
        return state.guarding() && state.perfectArmed()
                && elapsed >= 0 && elapsed < config.perfectWindow(state.sword());
    }

    /** Damage the guard takes away (0..amount). The rest goes through. */
    public static float absorbed(GuardConfig config, boolean sword, Outcome outcome, float amount) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return switch (outcome) {
            case NONE -> 0.0F;
            case PERFECT -> amount;
            case BLOCK -> (float) (amount * config.reduction(sword));
        };
    }

    /**
     * True if the attacker stands inside the guard arc in front of the
     * defender (horizontal only). {@code look} is where the defender faces,
     * {@code toAttacker} points from the defender to the attacker.
     */
    public static boolean frontal(double lookX, double lookZ, double toAttackerX, double toAttackerZ,
                                  double arcDegrees) {
        if (arcDegrees >= 360.0) {
            return true;
        }
        double lookLength = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double toLength = Math.sqrt(toAttackerX * toAttackerX + toAttackerZ * toAttackerZ);
        if (lookLength < 1.0E-6 || toLength < 1.0E-6) {
            return true; // standing inside each other: count as in front
        }
        double cos = (lookX * toAttackerX + lookZ * toAttackerZ) / (lookLength * toLength);
        return cos >= Math.cos(Math.toRadians(arcDegrees / 2.0)) - 1.0E-9;
    }
}
