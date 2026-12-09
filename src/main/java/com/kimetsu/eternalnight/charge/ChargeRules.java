package com.kimetsu.eternalnight.charge;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.pvp.ActionConfig;

import java.util.HashMap;
import java.util.Map;

/**
 * Hold rules per form, shared by client and server.
 *
 * <p>Every breathing form is hold-and-release: key down = the body holds the
 * form's ready pose, key up = the form fires. Holding does not make a form
 * stronger. A form whose own JSON has {@code charge.*} values (Dead Calm)
 * also charges: its power grows with the hold. Forms without them use the
 * shared {@code hold.*} values of {@code action_rules.json}.</p>
 */
public final class ChargeRules {

    static final String[] HOLD_REQUIRED = {"hold.limit_ticks", "hold.move_slow"};

    private static Map<Integer, ChargeSpec> specs;
    private static ChargeSpec holdDefaults;

    private ChargeRules() {
    }

    private static synchronized void load() {
        if (specs != null) {
            return;
        }
        Map<Integer, ChargeSpec> map = new HashMap<>();
        if (ChargeSpec.isChargeable(DeadCalm.definition())) {
            map.put(DeadCalm.definition().form(), ChargeSpec.from(DeadCalm.definition()));
        }
        var rengoku = com.kimetsu.eternalnight.ability.flame.FlameData.D9.get();
        if (ChargeSpec.isChargeable(rengoku)) {
            map.put(rengoku.form(), ChargeSpec.from(rengoku));
        }
        var ult = com.kimetsu.eternalnight.ability.thread.AyameKago.DATA.get();
        if (ChargeSpec.isChargeable(ult)) {
            map.put(ult.form(), ChargeSpec.from(ult));
        }
        try {
            AbilityDefinition rules = AbilityDefinition.load(ActionConfig.RESOURCE, HOLD_REQUIRED);
            holdDefaults = ChargeSpec.holdOnly(0, rules.ticks("hold.limit_ticks"), rules.num("hold.move_slow"));
        } catch (Exception exception) {
            KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU hold rules invalid, forms cast on press: {}", exception.getMessage());
        }
        specs = map;
    }

    /** The form's hold rules, or null when it casts on press (unknown form, broken data). */
    public static ChargeSpec spec(int formId) {
        load();
        ChargeSpec spec = specs.get(formId);
        if (spec != null) {
            return spec;
        }
        if (holdDefaults == null || !com.kimetsu.eternalnight.ability.SkillIds.isValid(formId)) {
            return null;
        }
        return new ChargeSpec(formId, holdDefaults.minTicks(), holdDefaults.maxTicks(),
                holdDefaults.holdLimitTicks(), holdDefaults.moveSlow(), holdDefaults.hitPenaltyTicks(), false);
    }

    public static boolean isHoldable(int formId) {
        return spec(formId) != null;
    }

    /** True when holding this form builds power (Dead Calm), not just a pose. */
    public static boolean isCharging(int formId) {
        ChargeSpec spec = spec(formId);
        return spec != null && spec.charges();
    }
}
