package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class AppearanceTest {

    @Test
    void nameRule() {
        assertTrue(Appearance.isValidName("Tanji_ro99"));
        assertTrue(Appearance.isValidName("abc"));
        assertFalse(Appearance.isValidName("ab"));
        assertFalse(Appearance.isValidName("abcdefghijklmnopq"));
        assertFalse(Appearance.isValidName("bad name"));
        assertFalse(Appearance.isValidName("ชื่อไทย"));
        assertFalse(Appearance.isValidName(null));
    }

    @Test
    void clampFixesBadIndexesAndDemonEyes() {
        Appearance a = Appearance.fromArray(new int[]{5, -1, 99, 12, Appearance.DEMON_EYES, 3, 6, 8, 40});
        a.clamp(false);
        assertEquals(0, a.body);
        assertEquals(0, a.skin);
        assertEquals(0, a.hair);
        assertEquals(0, a.hairColour);
        assertEquals(0, a.eyes, "humans cannot keep demon eyes");
        assertEquals(0, a.outfit);
        assertEquals(Appearance.MAX_HEIGHT, a.height);

        Appearance d = Appearance.fromArray(new int[]{1, 0, 0, 0, Appearance.DEMON_EYES, 0, 0, 0, -40}).clamp(true);
        assertEquals(Appearance.DEMON_EYES, d.eyes);
        assertEquals(Appearance.MIN_HEIGHT, d.height);
    }

    @Test
    void arrayRoundTripAndRandomInRange() {
        Random random = new Random(7);
        for (int i = 0; i < 200; i++) {
            Appearance a = Appearance.random(random, i % 2, i % 3 == 0);
            Appearance back = Appearance.fromArray(a.toArray());
            assertArrayEquals(a.toArray(), back.toArray());
            assertArrayEquals(a.toArray(), back.copy().clamp(i % 3 == 0).toArray());
            assertEquals(a.key(), back.key());
        }
    }

    @Test
    void secondHairColourIsOptionalAndClamped() {
        Appearance old = Appearance.fromArray(new int[]{0, 0, 0, 2, 0, 0, 0, 0, 0}); // 9 fields: before tip dye
        assertEquals(0, old.hairColour2, "older array = no tip colour");
        Appearance bad = Appearance.fromArray(new int[]{0, 0, 0, 2, 0, 0, 0, 0, 0, 99}).clamp(false);
        assertEquals(0, bad.hairColour2);
        Appearance ok = Appearance.fromArray(new int[]{1, 0, 7, 2, 0, 0, 0, 0, 0, Appearance.HAIR_COLOURS.length}).clamp(false);
        assertEquals(Appearance.HAIR_COLOURS.length, ok.hairColour2);
        assertEquals(7, ok.hair);
        assertEquals(17, Appearance.fromArray(new int[]{1, 0, 17, 0, 0, 0, 0, 0, 0}).clamp(false).hair, "women can wear the last style");
        assertEquals(17, Appearance.fromArray(new int[]{0, 0, 17, 0, 0, 0, 0, 0, 0}).clamp(false).hair, "men can wear the last style");
        assertEquals(0, Appearance.fromArray(new int[]{1, 0, 18, 0, 0, 0, 0, 0, 0}).clamp(false).hair);
        assertEquals(0, Appearance.fromArray(new int[]{0, 0, 18, 0, 0, 0, 0, 0, 0}).clamp(false).hair);
    }

    @Test
    void shortArrayFromOldClientIsSafe() {
        Appearance a = Appearance.fromArray(new int[]{1}).clamp(false);
        assertEquals(1, a.body);
        assertEquals(0, a.height);
    }
}
