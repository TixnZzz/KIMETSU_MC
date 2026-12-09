package com.kimetsu.eternalnight.ability.data;

import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class AbilityDefinitionTest {

    private static final String[] FORM1_KEYS = {
            "size", "lunge.forward", "lunge.up",
            "slash.vfx_radius", "slash.hit_radius", "slash.hit_angle", "slash.coefficient",
            "slash.knockback", "slash.knockback_up",
            "afterimage.delay_ticks", "afterimage.vfx_radius",
            "wave.delay_ticks", "wave.steps", "wave.interval_ticks", "wave.start_distance", "wave.range",
            "wave.radius", "wave.width", "wave.hit_radius_factor", "wave.coefficient",
            "wave.knockback", "wave.knockback_up"
    };

    @Test
    void shippedForm1FileLoads() throws Exception {
        AbilityDefinition def = AbilityDefinition.load(
                "kimetsu-eternal-night/ability/water/surface_slash.json", FORM1_KEYS);
        assertEquals("kimetsu-eternal-night:ability/water/surface_slash", def.id());
        assertEquals(1, def.form());
        assertEquals("human", def.faction());
        assertEquals(15, def.cooldownTicks());
        // Same numbers as the old hardcoded Form 1.
        assertEquals(0.67, def.num("size"), 1e-9);
        assertEquals(5.5, def.num("slash.hit_radius"), 1e-9);
        assertEquals(7, def.ticks("wave.steps"));
    }

    @Test
    void missingValueIsAClearError() {
        String json = "{\"schema_version\":1,\"id\":\"x\",\"faction\":\"human\",\"style\":\"water\",\"form\":1,"
                + "\"cooldown_ticks\":10,\"values\":{\"size\":1}}";
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> AbilityDefinition.parse(new StringReader(json), "test.json", "size", "slash.coefficient"));
        assertTrue(error.getMessage().contains("slash.coefficient"));
        assertTrue(error.getMessage().contains("test.json"));
    }

    @Test
    void wrongSchemaVersionIsRefused() {
        String json = "{\"schema_version\":2,\"id\":\"x\",\"faction\":\"human\",\"style\":\"water\",\"form\":1,"
                + "\"cooldown_ticks\":10,\"values\":{}}";
        assertThrows(IllegalArgumentException.class,
                () -> AbilityDefinition.parse(new StringReader(json), "test.json"));
    }
}
