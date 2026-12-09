package com.kimetsu.eternalnight.pvp;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.pvp.ActionState.Kind;
import com.kimetsu.eternalnight.pvp.ActionState.MeleeResult;
import com.kimetsu.eternalnight.pvp.ActionState.SkillResult;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class ActionStateTest {

    private static ActionConfig cfg;

    @BeforeAll
    static void load() throws Exception {
        // The real shipped file, so a bad edit to action_rules.json fails here.
        cfg = ActionConfig.load();
    }

    @Test
    void shippedNumbers() {
        assertEquals(0.45, cfg.meleeMinCharge(), 1e-9);
        assertEquals(3, cfg.meleeMinIntervalTicks());
        assertEquals(6, cfg.skillBufferTicks());
        assertEquals(2, cfg.skillGlobalCooldownTicks());
        assertEquals(8, cfg.skillLock(1));
        assertEquals(18, cfg.skillLock(10));
        assertEquals(cfg.skillLockDefaultTicks(), cfg.skillLock(99));
        assertTrue(cfg.staggerInterruptsSkill());
    }

    @Test
    void skillLocksUntilTheMoveEndsThenGlobalCooldown() {
        ActionState s = new ActionState();
        assertEquals(SkillResult.ALLOW, s.requestSkill(100, 1, cfg, false));
        s.onSkillCast(100, 1, cfg);
        assertEquals(Kind.SKILL, s.kind(100));
        assertTrue(s.locked(107));
        assertFalse(s.locked(108)); // lock 8 ticks
        // Too early for the buffer: dropped.
        assertEquals(SkillResult.LOCKED, s.requestSkill(101, 2, cfg, false));
        assertEquals(0, s.pendingForm());
        // Free again after lock + GCD = 110.
        assertEquals(SkillResult.ALLOW, s.requestSkill(110, 2, cfg, false));
    }

    @Test
    void lateSkillPressIsBufferedAndFiresOnTime() {
        ActionState s = new ActionState();
        s.onSkillCast(0, 1, cfg); // ready at 10
        assertEquals(SkillResult.BUFFERED, s.requestSkill(4, 3, cfg, false));
        assertEquals(SkillResult.BUFFERED, s.requestSkill(5, 4, cfg, false)); // latest press wins
        assertEquals(0, s.takeDue(9));
        assertEquals(4, s.takeDue(10));
        assertEquals(0, s.takeDue(11)); // fires once
        assertEquals(SkillResult.ALLOW, s.requestSkill(10, 4, cfg, true));
    }

    @Test
    void noMeleeDuringASkill() {
        ActionState s = new ActionState();
        s.onSkillCast(0, 7, cfg); // 8 ticks
        assertEquals(MeleeResult.LOCKED, s.requestMelee(5, 1.0, cfg));
        assertEquals(MeleeResult.ALLOW, s.requestMelee(8, 1.0, cfg));
    }

    @Test
    void meleeSpamIsDropped() {
        ActionState s = new ActionState();
        assertEquals(MeleeResult.ALLOW, s.requestMelee(100, 1.0, cfg));
        assertEquals(MeleeResult.TOO_SOON, s.requestMelee(101, 1.0, cfg));
        assertEquals(MeleeResult.NOT_CHARGED, s.requestMelee(103, 0.3, cfg));
        assertEquals(MeleeResult.ALLOW, s.requestMelee(103, 0.45, cfg));
    }

    @Test
    void meleeIntoSkillGoesThroughTheBuffer() {
        ActionState s = new ActionState();
        s.requestMelee(50, 1.0, cfg); // recovery 2
        assertEquals(SkillResult.BUFFERED, s.requestSkill(51, 2, cfg, false));
        assertEquals(2, s.takeDue(52));
    }

    @Test
    void staggerCutsTheSkillAndItsLaterSteps() {
        ActionState s = new ActionState();
        s.onSkillCast(0, 10, cfg); // 18 tick move
        assertEquals(SkillResult.BUFFERED, s.requestSkill(17, 2, cfg, false));
        int epoch = s.epoch();
        assertTrue(s.stagger(5, cfg));
        assertNotEquals(epoch, s.epoch());
        assertEquals(Kind.STAGGER, s.kind(5));
        assertEquals(0, s.pendingForm());
        assertTrue(s.locked(10));
        assertFalse(s.locked(11)); // 6 tick stagger replaces the rest of the move
        assertEquals(SkillResult.ALLOW, s.requestSkill(11, 2, cfg, false));
    }

    @Test
    void staggerOutsideASkillOnlyLocks() {
        ActionState s = new ActionState();
        int epoch = s.epoch();
        assertFalse(s.stagger(0, cfg));
        assertEquals(epoch, s.epoch());
        assertEquals(MeleeResult.LOCKED, s.requestMelee(5, 1.0, cfg));
    }

    @Test
    void useFormRateLimitPerSecond() {
        ActionState s = new ActionState();
        for (int i = 0; i < cfg.maxUseFormPerSecond(); i++) {
            assertNotEquals(SkillResult.RATE_LIMITED, s.requestSkill(40, 1, cfg, false));
        }
        assertEquals(SkillResult.RATE_LIMITED, s.requestSkill(41, 1, cfg, false));
        assertNotEquals(SkillResult.RATE_LIMITED, s.requestSkill(41, 1, cfg, true)); // buffer replay is free
        assertNotEquals(SkillResult.RATE_LIMITED, s.requestSkill(60, 1, cfg, false)); // next second
    }

    @Test
    void deathClearsEverything() {
        ActionState s = new ActionState();
        s.onSkillCast(0, 6, cfg);
        int epoch = s.epoch();
        s.reset();
        assertNotEquals(epoch, s.epoch());
        assertFalse(s.locked(1));
        assertEquals(SkillResult.ALLOW, s.requestSkill(1, 1, cfg, false));
    }

    @Test
    void badJsonValueIsRejected() {
        String json = """
                {"schema_version":1,"id":"t","faction":"any","style":"action","form":0,"cooldown_ticks":0,
                 "values":{"melee.min_charge":1.5,"melee.charge_tolerance_ticks":2,"melee.min_interval_ticks":6,
                 "melee.recovery_ticks":4,"melee.buffer_ticks":5,"skill.global_cooldown_ticks":4,
                 "skill.buffer_ticks":6,"skill.lock_default_ticks":20,"stagger.lock_ticks":12,
                 "stagger.interrupts_skill":1,"input.max_use_form_per_second":8}}""";
        AbilityDefinition def = AbilityDefinition.parse(new StringReader(json), "test", ActionConfig.REQUIRED);
        assertThrows(IllegalArgumentException.class, () -> ActionConfig.from(def));
    }
}
