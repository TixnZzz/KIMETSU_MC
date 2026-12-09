package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.pvp.ActionConfig;
import com.kimetsu.eternalnight.pvp.ActionState;
import com.kimetsu.eternalnight.pvp.ActionState.Kind;
import com.kimetsu.eternalnight.pvp.ActionState.MeleeResult;
import com.kimetsu.eternalnight.pvp.ActionState.SkillResult;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChargeRulesTest {

    private static ActionConfig cfg;
    private static AbilityDefinition calm;

    @BeforeAll
    static void load() throws Exception {
        cfg = ActionConfig.load();
        calm = AbilityDefinition.load(DeadCalm.FILE);
    }

    @Test
    void everyFormHoldsButOnlyDeadCalmCharges() {
        for (int form = 1; form <= ActionConfig.FORM_SLOTS; form++) {
            ChargeSpec spec = ChargeRules.spec(form);
            assertNotNull(spec, "form " + form);
            assertEquals(form == DeadCalm.FORM, spec.charges(), "form " + form);
        }
        assertNull(ChargeRules.spec(0));
        assertNull(ChargeRules.spec(99));
        assertEquals(60, ChargeRules.spec(1).holdLimitTicks());
    }

    @Test
    void deadCalmPowerIsLinearAndCapped() {
        ChargeSpec spec = ChargeRules.spec(DeadCalm.FORM);
        assertEquals(4, spec.minTicks());
        assertEquals(40, spec.maxTicks());
        assertEquals(0.0, spec.power(0), 1e-9);
        assertEquals(0.0, spec.power(4), 1e-9);
        assertEquals(0.5, spec.power(22), 1e-9);
        assertEquals(1.0, spec.power(40), 1e-9);
        assertEquals(1.0, spec.power(80), 1e-9); // cap: holding longer adds nothing

        assertEquals(calm.num("radius.min"), DeadCalm.radius(calm, spec.power(0)), 1e-9);
        assertEquals(calm.num("radius.max"), DeadCalm.radius(calm, spec.power(500)), 1e-9);
        assertEquals(1.85, ChargeSpec.lerp(1.1, 2.6, 0.5), 1e-9);
        assertEquals(2.6, ChargeSpec.lerp(1.1, 2.6, 7.0), 1e-9);
    }

    @Test
    void holdLocksLikeASkillAndOnlyItsReleaseCasts() {
        ActionState s = new ActionState();
        assertTrue(s.beginCharge(100, 11, 80));
        assertEquals(Kind.CHARGE, s.kind(100));
        assertTrue(s.locked(150));
        // No melee, no other form while holding.
        assertEquals(MeleeResult.LOCKED, s.requestMelee(110, 1.0, cfg));
        assertEquals(SkillResult.LOCKED, s.requestSkill(110, 3, cfg, false));
        assertEquals(0, s.pendingForm());
        // The release of the same form casts.
        assertEquals(SkillResult.ALLOW, s.requestSkill(130, 11, cfg, false));
        s.onSkillCast(130, 11, cfg);
        assertEquals(0, s.chargeForm());
        assertEquals(Kind.SKILL, s.kind(130));
        assertFalse(s.locked(130 + cfg.skillLock(11)));
    }

    @Test
    void holdNeedsAFreePlayer() {
        ActionState s = new ActionState();
        s.onSkillCast(0, 1, cfg); // locked, then GCD
        assertFalse(s.beginCharge(5, 2, 60));
        assertFalse(s.beginCharge(cfg.skillLock(1), 2, 60)); // still in the global cooldown
        assertTrue(s.beginCharge(cfg.skillLock(1) + cfg.skillGlobalCooldownTicks(), 2, 60));
        assertFalse(s.beginCharge(100, 3, 60)); // one hold at a time
    }

    @Test
    void cancelFreesAndStaggerBreaksTheHold() {
        ActionState s = new ActionState();
        assertTrue(s.beginCharge(0, 4, 60));
        s.cancelCharge(10);
        assertFalse(s.locked(10));
        assertEquals(SkillResult.ALLOW, s.requestSkill(10, 5, cfg, false));

        ActionState t = new ActionState();
        assertTrue(t.beginCharge(0, 11, 80));
        t.stagger(20, cfg);
        assertEquals(0, t.chargeForm());
        assertEquals(Kind.STAGGER, t.kind(20));
        assertTrue(t.locked(21));
        assertNotEquals(SkillResult.ALLOW, t.requestSkill(21, 11, cfg, false));
    }
}
