package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class InjuryRulesTest {

    private static CharacterProfile.Injury arm(String part) {
        return new CharacterProfile.Injury(InjuryRules.SEVERED_ARM, part, 0L);
    }

    @Test
    void critIsAboutOnePercent() {
        Random random = new Random(42);
        int crits = 0;
        int hits = 100_000;
        for (int i = 0; i < hits; i++) {
            if (InjuryRules.rollCrit(random, InjuryRules.CRIT_CHANCE)) {
                crits++;
            }
        }
        assertTrue(crits > 850 && crits < 1150, "crits " + crits);
    }

    @Test
    void humanLosesOnlyTheOffHandArmOnce() {
        List<CharacterProfile.Injury> injuries = new ArrayList<>();
        // Right-handed: off arm = left (D-016a), whatever the dice say.
        for (int seed = 0; seed < 20; seed++) {
            assertEquals(InjuryRules.LEFT_ARM,
                    InjuryRules.armToSever("HUMAN", injuries, InjuryRules.LEFT_ARM, new Random(seed)));
        }
        // Left-handed: off arm = right.
        assertEquals(InjuryRules.RIGHT_ARM,
                InjuryRules.armToSever("HUMAN", injuries, InjuryRules.RIGHT_ARM, new Random(1)));
        injuries.add(arm(InjuryRules.LEFT_ARM));
        assertNull(InjuryRules.armToSever("HUMAN", injuries, InjuryRules.LEFT_ARM, new Random(1)));
    }

    @Test
    void demonLosesOffHandFirstThenSwordArmOnSecondCrit() {
        List<CharacterProfile.Injury> injuries = new ArrayList<>();
        for (int seed = 0; seed < 20; seed++) {
            assertEquals(InjuryRules.LEFT_ARM,
                    InjuryRules.armToSever("DEMON", injuries, InjuryRules.LEFT_ARM, new Random(seed)));
        }
        injuries.add(arm(InjuryRules.LEFT_ARM));
        assertEquals(InjuryRules.RIGHT_ARM,
                InjuryRules.armToSever("DEMON", injuries, InjuryRules.LEFT_ARM, new Random(1)));
        injuries.add(arm(InjuryRules.RIGHT_ARM));
        assertNull(InjuryRules.armToSever("DEMON", injuries, InjuryRules.LEFT_ARM, new Random(1)));
    }

    @Test
    void maskMatchesArms() {
        assertEquals(0, InjuryRules.limbMask(List.of()));
        assertEquals(1, InjuryRules.limbMask(List.of(arm(InjuryRules.RIGHT_ARM))));
        assertEquals(2, InjuryRules.limbMask(List.of(arm(InjuryRules.LEFT_ARM))));
        assertEquals(3, InjuryRules.limbMask(List.of(arm(InjuryRules.LEFT_ARM), arm(InjuryRules.RIGHT_ARM))));
        assertTrue(InjuryRules.isArmGone(2, InjuryRules.LEFT_ARM));
        assertFalse(InjuryRules.isArmGone(2, InjuryRules.RIGHT_ARM));
    }

    @Test
    void zeroChanceNeverCrits() {
        Random random = new Random(7);
        for (int i = 0; i < 1000; i++) {
            assertFalse(InjuryRules.rollCrit(random, 0.0D));
        }
    }
}
