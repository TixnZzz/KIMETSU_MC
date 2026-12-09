package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactionTest {

    @Test
    void everyFactionStartsUnranked() {
        for (Faction faction : Faction.values()) {
            assertEquals("UNRANKED", faction.getStartingRank(), faction.name());
        }
    }

    @Test
    void startingLivesUnchanged() {
        assertEquals(3, Faction.HUMAN.getStartingLives());
        assertEquals(2, Faction.DEMON.getStartingLives());
    }
}
