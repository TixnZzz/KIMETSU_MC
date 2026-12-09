package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeathRulesTest {

    @Test
    void moreThanOneLifeCostsOne() {
        assertEquals(DeathRules.Outcome.LOSE_LIFE, DeathRules.outcome(3));
        assertEquals(DeathRules.Outcome.LOSE_LIFE, DeathRules.outcome(2));
    }

    @Test
    void lastLifeIsPermanent() {
        assertEquals(DeathRules.Outcome.PERMADEATH, DeathRules.outcome(1));
        assertEquals(DeathRules.Outcome.PERMADEATH, DeathRules.outcome(0));
        assertEquals(DeathRules.Outcome.PERMADEATH, DeathRules.outcome(-1));
    }

    @Test
    void humanDiesThreeTimesDemonTwice() {
        assertEquals(3, deathsUntilRebirth(3));
        assertEquals(2, deathsUntilRebirth(2));
    }

    private static int deathsUntilRebirth(int lives) {
        int deaths = 0;
        while (true) {
            deaths++;
            if (DeathRules.outcome(lives) == DeathRules.Outcome.PERMADEATH) {
                return deaths;
            }
            lives--;
        }
    }
}
