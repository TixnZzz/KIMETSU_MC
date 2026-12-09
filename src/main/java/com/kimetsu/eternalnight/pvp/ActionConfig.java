package com.kimetsu.eternalnight.pvp;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import java.io.IOException;

/**
 * Action timing numbers from {@code kimetsu-eternal-night/ability/common/action_rules.json}.
 * Client and server read the same file from the mod jar. No Minecraft types,
 * so the rules are unit tested.
 *
 * <p>{@code skill.lock.N} = ticks form N holds the player (cast + active +
 * recovery). It matches the length of the {@code skill.water_N} clip, which
 * starts and ends at guard (ANIMATION_GUIDE).</p>
 */
public record ActionConfig(
        double meleeMinCharge,
        int meleeChargeToleranceTicks,
        int meleeMinIntervalTicks,
        int meleeRecoveryTicks,
        int meleeBufferTicks,
        int skillGlobalCooldownTicks,
        int skillBufferTicks,
        int skillLockDefaultTicks,
        int[] skillLockTicks,
        int staggerLockTicks,
        boolean staggerInterruptsSkill,
        int maxUseFormPerSecond
) {

    public static final String RESOURCE = "kimetsu-eternal-night/ability/common/action_rules.json";
    public static final int FORM_SLOTS = 11;

    static final String[] REQUIRED = {
            "melee.min_charge", "melee.charge_tolerance_ticks", "melee.min_interval_ticks",
            "melee.recovery_ticks", "melee.buffer_ticks",
            "skill.global_cooldown_ticks", "skill.buffer_ticks", "skill.lock_default_ticks",
            "stagger.lock_ticks", "stagger.interrupts_skill",
            "input.max_use_form_per_second"
    };

    private static ActionConfig cached;

    public static ActionConfig from(AbilityDefinition def) {
        int fallback = def.ticks("skill.lock_default_ticks");
        // Water 1..11, Thread 101..111, Flame 301..311 (SkillIds), one array.
        int[] locks = new int[SkillIds.MAX_ID];
        for (int form = 1; form < locks.length; form++) {
            String key = "skill.lock." + form;
            locks[form] = def.values().containsKey(key) ? def.ticks(key) : fallback;
        }
        ActionConfig config = new ActionConfig(
                def.num("melee.min_charge"),
                def.ticks("melee.charge_tolerance_ticks"),
                def.ticks("melee.min_interval_ticks"),
                def.ticks("melee.recovery_ticks"),
                def.ticks("melee.buffer_ticks"),
                def.ticks("skill.global_cooldown_ticks"),
                def.ticks("skill.buffer_ticks"),
                fallback,
                locks,
                def.ticks("stagger.lock_ticks"),
                def.num("stagger.interrupts_skill") != 0.0D,
                def.ticks("input.max_use_form_per_second"));
        config.validate(def.id());
        return config;
    }

    public static ActionConfig load() throws IOException {
        return from(AbilityDefinition.load(RESOURCE, REQUIRED));
    }

    /** Shared copy for client and server. A broken file is a startup error, not a silent default. */
    public static ActionConfig get() {
        if (cached == null) {
            try {
                cached = load();
            } catch (Exception exception) {
                throw new IllegalStateException("Cannot load " + RESOURCE, exception);
            }
        }
        return cached;
    }

    /** Ticks the form holds the player. Unknown form = the default. */
    public int skillLock(int formId) {
        if (SkillIds.isBreath(formId)) {
            com.kimetsu.eternalnight.ability.breath.BreathData.Spec spec =
                    com.kimetsu.eternalnight.ability.breath.BreathData.get(formId);
            if (spec != null) {
                return Math.max(1, Math.min(200, spec.lockTicks()));
            }
        }
        return SkillIds.isValid(formId) && formId < skillLockTicks.length ? skillLockTicks[formId] : skillLockDefaultTicks;
    }

    private void validate(String source) {
        check(source, "melee.min_charge", meleeMinCharge >= 0 && meleeMinCharge <= 1);
        check(source, "melee.charge_tolerance_ticks", meleeChargeToleranceTicks >= 0 && meleeChargeToleranceTicks <= 10);
        check(source, "melee.min_interval_ticks", meleeMinIntervalTicks >= 0);
        check(source, "melee.recovery_ticks", meleeRecoveryTicks >= 0);
        check(source, "melee.buffer_ticks", meleeBufferTicks >= 0 && meleeBufferTicks <= 20);
        check(source, "skill.global_cooldown_ticks", skillGlobalCooldownTicks >= 0);
        check(source, "skill.buffer_ticks", skillBufferTicks >= 0 && skillBufferTicks <= 20);
        check(source, "skill.lock_default_ticks", skillLockDefaultTicks > 0);
        for (int form = 1; form < skillLockTicks.length; form++) {
            if (SkillIds.isValid(form)) {
                check(source, "skill.lock." + form, skillLockTicks[form] > 0 && skillLockTicks[form] <= 200);
            }
        }
        check(source, "stagger.lock_ticks", staggerLockTicks >= 0);
        check(source, "input.max_use_form_per_second", maxUseFormPerSecond > 0);
    }

    private static void check(String source, String key, boolean ok) {
        if (!ok) {
            throw new IllegalArgumentException(source + ": value '" + key + "' out of range");
        }
    }
}
