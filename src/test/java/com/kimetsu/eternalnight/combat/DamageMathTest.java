package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.progression.StatBalance;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DamageMathTest {

    private static final int S = StatBalance.START_STAT;

    @Test
    void freshCharacterKeepsOldForm1DamageOnBigTarget() {
        // Old Form 1 did a flat 8.0 (slash) and 6.0 (wave). Coefficients were
        // picked so a fresh character still does that when no cap applies.
        assertEquals(8.0, DamageMath.breathing(S, S, 1.94, false, 1, 1, 1000), 0.01);
        assertEquals(6.0, DamageMath.breathing(S, S, 1.455, false, 1, 1, 1000), 0.01);
    }

    @Test
    void perHitCapIs30PercentOfTargetMaxHp() {
        assertEquals(6.0, DamageMath.breathing(S, S, 1.94, false, 1, 1, 20), 1e-9);
    }

    @Test
    void pvpMultiplierApplies() {
        double pve = DamageMath.breathing(S, S, 1.94, false, 1, 1, 1000);
        double pvp = DamageMath.breathing(S, S, 1.94, true, 1, 1, 1000);
        assertEquals(pve * StatBalance.PVP_MULTIPLIER, pvp, 1e-9);
    }

    @Test
    void techniqueRaisesDamageAndLevelGapIsClamped() {
        assertTrue(DamageMath.breathing(S, 60, 1.94, false, 1, 1, 1000)
                > DamageMath.breathing(S, S, 1.94, false, 1, 1, 1000));
        double far = DamageMath.breathing(S, S, 1.0, false, 99, 1, 1000);
        double same = DamageMath.breathing(S, S, 1.0, false, 1, 1, 1000);
        assertEquals(same * StatBalance.LEVEL_ADJUST_MAX, far, 1e-9);
    }
}
