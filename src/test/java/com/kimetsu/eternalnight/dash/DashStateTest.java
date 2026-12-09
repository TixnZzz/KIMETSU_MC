package com.kimetsu.eternalnight.dash;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashStateTest {

    private static DashConfig cfg;

    @BeforeAll
    static void load() throws Exception {
        try (Reader reader = new InputStreamReader(
                DashStateTest.class.getClassLoader().getResourceAsStream(DashConfig.RESOURCE), StandardCharsets.UTF_8)) {
            cfg = DashConfig.from(AbilityDefinition.parse(reader, DashConfig.RESOURCE, DashConfig.REQUIRED));
        }
    }

    @Test
    void speedCurveAddsUpToDistanceAndEasesOut() {
        double sum = 0.0D;
        for (int i = 0; i < cfg.moveTicks(); i++) {
            sum += cfg.speedAt(i, 1.0D);
            if (i > 0) {
                assertTrue(cfg.speedAt(i, 1.0D) < cfg.speedAt(i - 1, 1.0D));
            }
        }
        assertEquals(cfg.distance(), sum, 1.0E-9);
        assertEquals(0.0D, cfg.speedAt(cfg.moveTicks(), 1.0D));
        // Under vanilla's "moved too quickly" limit by far.
        assertTrue(cfg.speedAt(0, 1.0D) < 3.0D);
    }

    @Test
    void chargesSpendAndRefillOneAtATime() {
        DashState s = new DashState();
        long t = 1000;
        for (int i = 0; i < cfg.maxCharges(); i++) {
            assertEquals(DashState.Result.OK, s.request(t, true, cfg));
            t += Math.max(cfg.minIntervalTicks(), cfg.lockTicks());
        }
        assertEquals(DashState.Result.NO_CHARGE, s.request(t, true, cfg));
        assertEquals(0, s.charges(t, cfg));
        // One refill after recharge_ticks from the first spend.
        long firstSpend = 1000;
        assertEquals(1, s.charges(firstSpend + cfg.rechargeTicks(), cfg));
        assertEquals(cfg.maxCharges(), s.charges(firstSpend + (long) cfg.rechargeTicks() * cfg.maxCharges(), cfg));
    }

    @Test
    void spamIsRefusedInsideTheInterval() {
        DashState s = new DashState();
        assertEquals(DashState.Result.OK, s.request(500, true, cfg));
        assertEquals(DashState.Result.TOO_SOON, s.request(501, true, cfg));
        assertEquals(DashState.Result.TOO_SOON, s.request(500 + cfg.minIntervalTicks() - 1, true, cfg));
    }

    @Test
    void lockAndIframeWindows() {
        DashState s = new DashState();
        s.request(200, true, cfg);
        assertTrue(s.locked(200, cfg));
        assertTrue(s.invulnerable(200 + cfg.iframeStartTicks(), cfg));
        assertFalse(s.invulnerable(200 + cfg.iframeStartTicks() + cfg.iframeTicks(), cfg));
        assertFalse(s.locked(200 + cfg.lockTicks(), cfg));
        assertTrue(cfg.iframeTicks() <= cfg.lockTicks(), "i-frames must not outlast the body lock");
    }

    @Test
    void airDashLimitResetsOnLanding() {
        DashState s = new DashState();
        long t = 100;
        assertEquals(DashState.Result.OK, s.request(t, false, cfg));
        t += 40;
        assertEquals(DashState.Result.AIR_LIMIT, s.request(t, false, cfg));
        s.landed();
        assertEquals(DashState.Result.OK, s.request(t, false, cfg));
    }

    @Test
    void worldDirMatchesVanillaInput() {
        // Yaw 0 faces +Z: forward = +Z, strafe left (+1) = +X.
        double[] f = DashFxPayload.worldDir(1, 0, 0.0F);
        assertEquals(0.0D, f[0], 1.0E-9);
        assertEquals(1.0D, f[1], 1.0E-9);
        double[] l = DashFxPayload.worldDir(0, 1, 0.0F);
        assertEquals(1.0D, l[0], 1.0E-9);
        assertEquals(0.0D, l[1], 1.0E-9);
        double[] d = DashFxPayload.worldDir(1, 1, 90.0F);
        assertEquals(1.0D, Math.hypot(d[0], d[1]), 1.0E-9);
        assertEquals("move.dash_left_fist", DashFxPayload.clip(DashFxPayload.dirOf(0, 1), false));
        assertEquals("move.dash_back", DashFxPayload.clip(DashFxPayload.dirOf(-1, 1), true));
    }
}
