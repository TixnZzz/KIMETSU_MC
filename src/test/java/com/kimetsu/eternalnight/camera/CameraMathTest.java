package com.kimetsu.eternalnight.camera;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CameraMathTest {

    @Test
    void easingHitsEndsAndRises() {
        assertEquals(0, CameraMath.easeOutCubic(0), 1e-6);
        assertEquals(1, CameraMath.easeOutCubic(1), 1e-6);
        assertEquals(0, CameraMath.easeInOutSine(0), 1e-6);
        assertEquals(1, CameraMath.easeInOutSine(1), 1e-6);
        assertEquals(0.5, CameraMath.easeInOutSine(0.5F), 1e-6);
        float last = -1;
        for (int i = 0; i <= 20; i++) {
            float v = CameraMath.easeOutCubic(i / 20F);
            assertTrue(v >= last);
            last = v;
        }
        // Fast out: more than half way after a third of the time.
        assertTrue(CameraMath.easeOutCubic(1 / 3F) > 0.6F);
    }

    @Test
    void envelopeOutFastHoldReturnSlow() {
        assertEquals(0, CameraMath.envelope(0, 6, 20, 20), 1e-6);
        assertEquals(1, CameraMath.envelope(6, 6, 20, 20), 1e-6);
        assertEquals(1, CameraMath.envelope(19, 6, 20, 20), 1e-6);
        assertEquals(0.5, CameraMath.envelope(30, 6, 20, 20), 1e-6);
        assertEquals(0, CameraMath.envelope(41, 6, 20, 20), 1e-6);
    }

    @Test
    void distanceClampsBetweenBaseAndMax() {
        assertEquals(CameraMath.BASE_DISTANCE, CameraMath.distanceFor(0, 70, 10), 1e-6);
        assertEquals(CameraMath.BASE_DISTANCE, CameraMath.distanceFor(1, 70, 10), 1e-6);
        assertEquals(10, CameraMath.distanceFor(50, 70, 10), 1e-6);
        assertEquals(CameraMath.BASIC_MAX_DISTANCE, CameraMath.distanceFor(50, 70, CameraMath.BASIC_MAX_DISTANCE), 1e-6);
        assertTrue(CameraMath.distanceFor(4, 70, 10) < CameraMath.distanceFor(5, 70, 10));
        assertEquals(CameraMath.BASE_DISTANCE, CameraMath.distanceFor(Float.NaN, 70, 10), 1e-6);
    }

    @Test
    void springNeverPassesTheWallAndGrowsSlowly() {
        assertEquals(0.3F, CameraMath.spring(1, 0.3F, 0.05F, 4), 1e-6); // wall: snap in
        float v = CameraMath.spring(0.3F, 1, 0.05F, 4);
        assertTrue(v > 0.3F && v < 0.5F);
        float x = 0.3F;
        for (int i = 0; i < 200; i++) {
            x = CameraMath.spring(x, 1, 0.016F, 4);
            assertTrue(x <= 1);
        }
        assertEquals(1, x, 1e-3);
        assertEquals(0.3F, CameraMath.spring(0.3F, 1, 0, 4), 1e-6);
    }

    @Test
    void reachOfStepsAndProjectileCap() {
        Map<String, Double> v = new HashMap<>();
        v.put("steps", 3.0);
        v.put("s0.kind", 0.0);
        v.put("s0.dist", 2.0);
        v.put("s1.kind", 2.0);
        v.put("s1.r", 3.5);
        v.put("s2.kind", 4.0);
        v.put("s2.f", 1.0);
        v.put("s2.range", 30.0);
        // move 2 + projectile capped at 6
        assertEquals(8, SkillReach.of(v), 1e-6);
        v.put("steps", 2.0);
        assertEquals(5.5, SkillReach.of(v), 1e-6);
        assertEquals(0, SkillReach.of(Map.of()), 1e-6);
    }

    @Test
    void everyShippedFormGivesASaneDistance() throws IOException {
        Path root = Path.of("src/main/resources/kimetsu-eternal-night/ability");
        int count = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.getFileName().toString().matches("(form|basic)_\\d+\\.json"))::iterator) {
                String res = root.getParent().getParent().relativize(file).toString().replace('\\', '/');
                AbilityDefinition def = AbilityDefinition.load(res, "steps");
                float reach = SkillReach.of(def.values());
                float d = CameraMath.distanceFor(reach, 70, CameraMath.MAX_DISTANCE);
                assertFalse(Float.isNaN(reach), res);
                assertTrue(d >= CameraMath.BASE_DISTANCE && d <= CameraMath.MAX_DISTANCE, res + " " + d);
                count++;
            }
        }
        assertTrue(count > 200, "forms found: " + count);
    }

    @Test
    void frameClampsAndPunches() {
        SkillFrame f = SkillFrame.of(40, 5, 2, 0, true).punch(4, 1, 6);
        assertEquals(CameraMath.MAX_DISTANCE, f.distance(), 1e-6);
        assertEquals(1.2F, f.lift(), 1e-6);
        assertEquals(1.12F, f.fov(), 1e-6);
        assertEquals(CameraMath.OUT_TICKS, f.holdEnd());
        assertEquals(0.08F, f.punchAt(5), 1e-6);
        assertEquals(0, f.punchAt(20), 1e-6);
    }

    @Test
    void settingsParseMigrateAndRoundTrip() {
        Properties old = new Properties();
        old.setProperty("skill_camera", "low");
        CameraSettingsData s = CameraSettingsData.parse(old);
        assertEquals(0.5F, s.skillZoom(), 1e-6);
        assertTrue(s.rigEnabled());

        old.setProperty("skill_camera", "off");
        assertEquals(0, CameraSettingsData.parse(old).skillZoom(), 1e-6);

        CameraSettingsData custom = CameraSettingsData.DEFAULTS.withRig(false).withShake(0.25F).withCrosshair(false)
                .withShoulder(-0.5F);
        assertEquals(custom, CameraSettingsData.parse(custom.write()));

        Properties bad = new Properties();
        bad.setProperty("shake", "lots");
        bad.setProperty("skill_zoom", "7");
        CameraSettingsData parsed = CameraSettingsData.parse(bad);
        assertEquals(1, parsed.shake(), 1e-6);
        assertEquals(1, parsed.skillZoom(), 1e-6);
        assertEquals(CameraSettingsData.MAX_SHOULDER, CameraSettingsData.DEFAULTS.withShoulder(9).shoulder(), 1e-6);
        assertEquals(0.75F, CameraSettingsData.DEFAULTS.shoulder(), 1e-6);
    }
}
