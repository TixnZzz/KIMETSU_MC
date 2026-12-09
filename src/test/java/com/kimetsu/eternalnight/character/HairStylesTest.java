package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HairStylesTest {

    @Test
    void twentyFiveStylesPerBodyWithUniqueNames() {
        for (List<HairStyles.Style> list : List.of(HairStyles.MALE, HairStyles.FEMALE)) {
            assertEquals(HairStyles.COUNT, list.size());
            Set<String> names = new HashSet<>();
            for (HairStyles.Style style : list) {
                assertTrue(names.add(style.name()), "duplicate name " + style.name());
            }
        }
        assertEquals(HairStyles.COUNT, Appearance.hairNames(0).length);
        assertEquals(HairStyles.COUNT, Appearance.hairNames(1).length);
    }

    @Test
    void everyStyleHasShapeAndBoxesFitTheirTextureBlock() {
        for (List<HairStyles.Style> list : List.of(HairStyles.MALE, HairStyles.FEMALE)) {
            for (HairStyles.Style style : list) {
                assertFalse(style.boxes().isEmpty(), style.name() + " has no 3D hair");
                assertTrue(style.back() >= 0 && style.back() <= 8, style.name());
                assertTrue(style.fringeLen() >= 0 && style.fringeLen() <= 5, style.name());
                for (HairStyles.Box b : style.boxes()) {
                    assertTrue(b.w() > 0 && b.h() > 0 && b.d() > 0, style.name() + " empty box");
                    // The hair layer gives each colour a 40x32 texture block: a cube's net is 2(w+d) x (h+d).
                    assertTrue(2 * (b.w() + b.d()) <= 40.01F, style.name() + " box too wide for its block");
                    assertTrue(b.h() + b.d() <= 32.01F, style.name() + " box too tall for its block");
                }
            }
        }
    }

    @Test
    void outOfRangeIndexFallsBackToTheFirstStyle() {
        assertEquals(HairStyles.MALE.get(0), HairStyles.get(false, -1));
        assertEquals(HairStyles.FEMALE.get(0), HairStyles.get(true, 99));
    }
}
