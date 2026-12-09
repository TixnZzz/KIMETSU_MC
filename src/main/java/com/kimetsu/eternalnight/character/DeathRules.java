package com.kimetsu.eternalnight.character;

/**
 * What a death does to a character. Pure, unit tested.
 *
 * <p>Lives = lives the character has, counting the current one (Tin 2026-12-03).
 * Human starts with 3, demon with 2. A death with more than 1 life costs one;
 * a death on the last life (1, or 0 from bad data) is permanent: rebirth.</p>
 */
public final class DeathRules {

    public enum Outcome { LOSE_LIFE, PERMADEATH }

    private DeathRules() {
    }

    public static Outcome outcome(int livesBefore) {
        return livesBefore > 1 ? Outcome.LOSE_LIFE : Outcome.PERMADEATH;
    }
}
