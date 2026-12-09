package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON of the twelve data-driven breathings
 * ({@code kimetsu-eternal-night/ability/<art>/form_<slot>.json}, written by
 * {@code tools/breath/gen_breath_data.py} from the design doc). Shared by server,
 * client and tests; no server code is loaded by reading it.
 *
 * <p>A form is a list of timed steps (move, capsule, sector, sphere, projectile,
 * zone, counter, guard, buff). The server runs them ({@link BreathEngine}), the
 * client draws them ({@code client/vfx/BreathFx}) with the same geometry
 * ({@link BreathGeometry}), the animation builder keys the clip on them.</p>
 */
public final class BreathData {

    public static final int MOVE = 0;
    public static final int CAPSULE = 1;
    public static final int SECTOR = 2;
    public static final int SPHERE = 3;
    public static final int PROJECTILE = 4;
    public static final int ZONE = 5;
    public static final int COUNTER = 6;
    public static final int GUARD = 7;
    public static final int BUFF = 8;

    /** Visual codes (client/vfx/BreathFx, tools/breath/gen_breath_data.py VIS). */
    public static final int V_NONE = 0;
    public static final int V_LINE = 1;
    public static final int V_HCUT = 2;
    public static final int V_VCUT = 3;
    public static final int V_RISE = 4;
    public static final int V_DIAG = 5;
    public static final int V_SPIN = 6;
    public static final int V_THRUST = 7;
    public static final int V_BOLT = 8;
    public static final int V_CURVE = 9;
    public static final int V_SLAM = 10;
    public static final int V_CONE = 11;
    public static final int V_CLAW = 12;
    public static final int V_XCUT = 13;
    public static final int V_WAVE = 14;
    public static final int V_FAN = 15;
    public static final int V_ORBIT = 16;
    public static final int V_CRACK = 17;
    public static final int V_CRESCENT = 18;

    private static final Map<Integer, Spec> CACHE = new HashMap<>();
    private static final Map<Integer, Boolean> FAILED = new HashMap<>();

    private BreathData() {
    }

    /** One step of a form. Missing JSON keys read as 0 (the generator writes every used key). */
    public static final class Step {
        public final int index;
        public final int kind;
        public final int tick;
        public final int vis;
        public final int side;
        private final Map<String, Double> values;
        private final String prefix;

        Step(int index, Map<String, Double> values) {
            this.index = index;
            this.values = values;
            this.prefix = "s" + index + ".";
            this.kind = i("kind");
            this.tick = Math.max(0, i("tick"));
            this.vis = i("vis");
            int s = i("side");
            this.side = s < 0 ? -1 : 1;
        }

        public double d(String key) {
            Double value = values.get(prefix + key);
            return value == null ? 0.0D : value;
        }

        public int i(String key) {
            return (int) Math.round(d(key));
        }

        public boolean hits() {
            return d("coef") > 0.0D;
        }
    }

    /** One form: element, slot, numbers and steps. */
    public record Spec(int id, BreathElement element, int slot, AbilityDefinition def, List<Step> steps,
                       boolean ultimate, int maxTargets, int maxHits, int lockTicks, int endTick) {

        public double num(String key, double fallback) {
            Double value = def.values().get(key);
            return value == null ? fallback : value;
        }
    }

    /** Spec of a breath skill id, or null (unknown id or broken file, logged once). */
    public static synchronized Spec get(int id) {
        boolean basic = SkillIds.isDemonBasic(id);
        if (!SkillIds.isBreath(id) && !basic) {
            return null;
        }
        Spec cached = CACHE.get(id);
        if (cached != null || FAILED.containsKey(id)) {
            return cached;
        }
        BreathElement el = BreathElement.ofSkill(id);
        int slot = basic ? id % 100 : SkillIds.slot(id);
        // Blood Demon Art right-click combo steps live in basic_<1..4>.json (ids base + 96..99).
        String file = "kimetsu-eternal-night/ability/" + el.art + (basic ? "/basic_" + (slot - 95) : "/form_" + slot) + ".json";
        try {
            AbilityDefinition def = AbilityDefinition.load(file, "steps", "max_targets", "max_hits");
            if (def.form() != id) {
                throw new IllegalArgumentException(file + ": form " + def.form() + " is not " + id);
            }
            int count = def.ticks("steps");
            List<Step> steps = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                steps.add(new Step(i, def.values()));
            }
            Spec spec = new Spec(id, el, slot, def, Collections.unmodifiableList(steps),
                    def.values().getOrDefault("ult", 0.0D) != 0.0D, Math.max(1, def.ticks("max_targets")),
                    Math.max(1, def.ticks("max_hits")), (int) Math.round(def.values().getOrDefault("lock_ticks", 10.0D)),
                    (int) Math.round(def.values().getOrDefault("end_tick", 10.0D)));
            CACHE.put(id, spec);
            return spec;
        } catch (Exception exception) {
            FAILED.put(id, Boolean.TRUE);
            KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU breath data invalid, {} disabled: {}", file, exception.getMessage());
            return null;
        }
    }
}
