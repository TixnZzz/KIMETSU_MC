package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.AbilityRegistry;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.BreathStyle;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.charge.ChargeServer;
import com.kimetsu.eternalnight.charge.ChargeSpec;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The twelve data-driven breathings (Thunder .. Moon), eleven forms each, ids
 * {@link SkillIds#breathBase(int)} + slot. Every form runs {@link BreathEngine}
 * on its JSON steps; a broken file only disables that form.
 */
public final class BreathForms {

    private static final Map<Integer, BreathForm> FORMS = new LinkedHashMap<>();

    static {
        for (BreathElement el : BreathElement.values()) {
            Map<Integer, BreathForm> forms = new LinkedHashMap<>();
            for (int slot = 1; slot <= 11; slot++) {
                BreathData.Spec spec = BreathData.get(el.skillId(slot));
                if (spec != null) {
                    Form form = new Form(spec.id(), SkillIds.nameKey(spec.id()), spec.def().cooldownTicks());
                    forms.put(spec.id(), form);
                    FORMS.put(spec.id(), form);
                }
            }
            AbilityRegistry.register(new Style(el.art, forms));
        }
    }

    private BreathForms() {
    }

    /** Loads every style (call once at mod init). */
    public static void bootstrap() {
        BreathGuard.register();
    }

    public static BreathForm get(int id) {
        return FORMS.get(id);
    }

    private record Form(int id, String nameKey, int cooldownTicks) implements BreathForm {
        @Override
        public void cast(ServerLevel level, ServerPlayer player) {
            BreathData.Spec spec = BreathData.get(id);
            if (spec == null) {
                return;
            }
            float power = 0.0F;
            if (ChargeSpec.isChargeable(spec.def())) {
                power = (float) ChargeSpec.from(spec.def()).power(ChargeServer.heldTicks(player));
            }
            BreathEngine.cast(level, player, spec, power);
        }
    }

    private record Style(String id, Map<Integer, BreathForm> map) implements BreathStyle {
        @Override
        public String nameKey() {
            return "kimetsu.style." + id;
        }

        @Override
        public int formCount() {
            return map.size();
        }

        @Override
        public List<BreathForm> forms() {
            return new ArrayList<>(map.values());
        }

        @Override
        public BreathForm getForm(int formId) {
            return map.get(formId);
        }
    }
}
