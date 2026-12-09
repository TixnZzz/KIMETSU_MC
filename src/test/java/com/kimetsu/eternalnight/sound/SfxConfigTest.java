package com.kimetsu.eternalnight.sound;

import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SfxConfigTest {

    private static final String BASE = """
            {"schema_version":1,"master":1.0,"pitch_variation":0.05,
             "categories":{"sword":0.5,"ui":0.7},
             "events":{"sword/hit":{"volume":0.8,"pitch":1.1}}}
            """;

    private static SfxConfig parse(String override) {
        return SfxConfig.parse(new StringReader(BASE), override == null ? null : new StringReader(override), "test");
    }

    @Test
    void volumeMultipliesMasterCategoryAndEvent() {
        SfxConfig c = parse(null);
        assertEquals(0.4D, c.volume("sword/hit"), 1e-9);
        assertEquals(0.5D, c.volume("sword/swing"), 1e-9);
        assertEquals(1.0D, c.volume("water/form_1"), 1e-9);
        assertEquals(1.1D, c.pitch("sword/hit"), 1e-9);
        assertEquals(1.0D, c.pitch("ui/click"), 1e-9);
    }

    @Test
    void overrideWinsAndKeepsUntouchedFields() {
        SfxConfig c = parse("""
                {"master":0.5,"categories":{"ui":0.0},"events":{"sword/hit":{"volume":2.0}},
                 "replace_vanilla_sword_sounds":false}
                """);
        assertEquals(0.5D, c.master(), 1e-9);
        assertEquals(0.0D, c.volume("ui/click"), 1e-9);
        assertEquals(0.5D * 0.5D * 2.0D, c.volume("sword/hit"), 1e-9);
        assertEquals(1.1D, c.pitch("sword/hit"), 1e-9); // pitch kept from defaults
        assertFalse(c.replaceVanillaSwordSounds());
    }

    @Test
    void valuesAreClamped() {
        SfxConfig c = parse("{\"master\":99,\"events\":{\"ui/click\":{\"volume\":-3,\"pitch\":9}}}");
        assertEquals(4.0D, c.master(), 1e-9);
        assertEquals(0.0D, c.volume("ui/click"), 1e-9);
        assertEquals(2.0D, c.pitch("ui/click"), 1e-9);
    }

    @Test
    void badJsonNamesTheSource() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SfxConfig.parse(new StringReader(BASE), new StringReader("{\"master\":\"loud\"}"), "my.json"));
        assertNotNull(e.getMessage());
    }

    @Test
    void shippedDefaultsParse() throws Exception {
        try (Reader r = new InputStreamReader(
                SfxConfigTest.class.getClassLoader().getResourceAsStream(SfxConfig.RESOURCE), StandardCharsets.UTF_8)) {
            SfxConfig c = SfxConfig.parse(r, null, SfxConfig.RESOURCE);
            assertEquals(1.0D, c.master(), 1e-9);
        }
    }
}
