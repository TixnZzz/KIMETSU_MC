package com.kimetsu.eternalnight.guard;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.guard.GuardRules.Outcome;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class GuardRulesTest {

    private static GuardConfig cfg;

    @BeforeAll
    static void load() throws Exception {
        // The real shipped file, so a bad edit to guard.json fails here.
        cfg = GuardConfig.load();
    }

    private static GuardState guardUpAt(long tick, boolean sword) {
        GuardState s = new GuardState();
        assertTrue(s.press(tick, sword, cfg));
        return s;
    }

    @Test
    void shippedNumbersAreTheDocumentedDefaults() {
        assertEquals(0.70, cfg.swordReduction(), 1e-9);
        assertEquals(0.40, cfg.fistReduction(), 1e-9);
        assertEquals(6, cfg.swordPerfectWindow());
        assertEquals(4, cfg.fistPerfectWindow());
        assertEquals(6, cfg.perfectRearmTicks());
    }

    @Test
    void perfectOnlyInsideTheWindowSword() {
        GuardState s = guardUpAt(100, true);
        assertEquals(Outcome.PERFECT, GuardRules.resolve(cfg, s, 100, true, true));
        assertEquals(Outcome.PERFECT, GuardRules.resolve(cfg, s, 105, true, true)); // last window tick
        GuardState late = guardUpAt(100, true);
        assertEquals(Outcome.BLOCK, GuardRules.resolve(cfg, late, 106, true, true)); // 0.30 s
    }

    @Test
    void fistWindowIsShorter() {
        GuardState s = guardUpAt(0, false);
        assertEquals(Outcome.PERFECT, GuardRules.resolve(cfg, s, 3, true, true));
        GuardState t = guardUpAt(0, false);
        assertEquals(Outcome.BLOCK, GuardRules.resolve(cfg, t, 4, true, true));
    }

    @Test
    void mashingTheKeyDoesNotReopenTheWindow() {
        GuardState s = guardUpAt(0, true);
        s.release(2);
        assertTrue(s.press(5, true, cfg)); // up again after 3 ticks: not re-armed
        assertFalse(s.perfectArmed());
        assertEquals(Outcome.BLOCK, GuardRules.resolve(cfg, s, 5, true, true));

        s.release(10);
        assertTrue(s.press(10 + cfg.perfectRearmTicks(), true, cfg)); // waited long enough
        assertEquals(Outcome.PERFECT, GuardRules.resolve(cfg, s, 10 + cfg.perfectRearmTicks(), true, true));
    }

    @Test
    void hitsRightAfterAPerfectAreAlsoPerfect() {
        GuardState s = guardUpAt(0, true);
        s.onPerfect(2);
        // Window long gone, but a multi-hit move keeps hitting.
        assertEquals(Outcome.PERFECT, GuardRules.resolve(cfg, s, 2 + cfg.perfectChainTicks(), true, true));
        assertEquals(Outcome.BLOCK, GuardRules.resolve(cfg, s, 3 + cfg.perfectChainTicks(), true, true));
    }

    @Test
    void noGuardBehindOrUnblockableOrDown() {
        GuardState s = guardUpAt(0, true);
        assertEquals(Outcome.NONE, GuardRules.resolve(cfg, s, 1, false, true));
        assertEquals(Outcome.NONE, GuardRules.resolve(cfg, s, 1, true, false));
        s.release(2);
        assertEquals(Outcome.NONE, GuardRules.resolve(cfg, s, 3, true, true));
    }

    @Test
    void damageTakenAway() {
        assertEquals(7.0F, GuardRules.absorbed(cfg, true, Outcome.BLOCK, 10.0F), 1e-5);
        assertEquals(4.0F, GuardRules.absorbed(cfg, false, Outcome.BLOCK, 10.0F), 1e-5);
        assertEquals(10.0F, GuardRules.absorbed(cfg, false, Outcome.PERFECT, 10.0F), 1e-5);
        assertEquals(0.0F, GuardRules.absorbed(cfg, true, Outcome.NONE, 10.0F), 1e-5);
        assertEquals(0.0F, GuardRules.absorbed(cfg, true, Outcome.BLOCK, 0.0F), 1e-5);
    }

    @Test
    void frontArcIsTheFrontHalf() {
        // Facing +Z, arc 180: in front and exactly at the side count, behind does not.
        assertTrue(GuardRules.frontal(0, 1, 0, 5, 180));
        assertTrue(GuardRules.frontal(0, 1, 3, 0, 180));
        assertFalse(GuardRules.frontal(0, 1, 0.5, -3, 180));
        assertTrue(GuardRules.frontal(0, 1, 0, 0, 180)); // inside each other
        assertFalse(GuardRules.frontal(0, 1, 3, 0.1, 90)); // 88 deg off with a 90 deg arc
        assertTrue(GuardRules.frontal(0, 1, 0, -1, 360));
    }

    @Test
    void weaponSwapWhileGuardingKeepsTheGuard() {
        GuardState s = guardUpAt(0, true);
        assertEquals(GuardStatePayload.SWORD, s.stance());
        assertTrue(s.setSword(false));
        assertEquals(GuardStatePayload.FIST, s.stance());
        assertFalse(s.setSword(false));
    }

    @Test
    void badJsonValueIsRejected() {
        String json = """
                {"schema_version":1,"id":"t","faction":"any","style":"guard","form":0,"cooldown_ticks":0,
                 "values":{"arc_degrees":180,"move_slow":0.35,"sword.reduction":1.5,"sword.perfect_window_ticks":6,
                 "fist.reduction":0.4,"fist.perfect_window_ticks":4,"perfect.rearm_ticks":12,"perfect.chain_ticks":8,
                 "stagger.ticks":20,"stagger.slowness_level":3,"stagger.weakness_level":1,"stagger.knockback":0.6,
                 "stagger.max_distance":5,"stamina.block_cost":0,"input.max_toggles_per_second":10}}""";
        AbilityDefinition def = AbilityDefinition.parse(new StringReader(json), "test", GuardConfig.REQUIRED);
        assertThrows(IllegalArgumentException.class, () -> GuardConfig.from(def));
    }
}
