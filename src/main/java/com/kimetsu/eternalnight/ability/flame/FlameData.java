package com.kimetsu.eternalnight.ability.flame;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;

/**
 * JSON of every Flame Breathing form ({@code kimetsu-eternal-night/ability/flame/*.json}).
 * Kept apart from {@link FlameForms} so reading numbers (client, charge rules,
 * tests) does not load the server form code.
 */
public final class FlameData {

    public static final Data D1 = new Data("unknowing_fire");
    public static final Data D2 = new Data("rising_scorching_sun");
    public static final Data D3 = new Data("blazing_universe");
    public static final Data D4 = new Data("blooming_flame_undulation");
    public static final Data D5 = new Data("flame_tiger");
    public static final Data D6 = new Data("cinder_crescent");
    public static final Data D7 = new Data("scorching_cross");
    public static final Data D8 = new Data("blazing_cyclone");
    public static final Data D9 = new Data("rengoku");
    public static final Data D10 = new Data("blazing_step");
    public static final Data D11 = new Data("searing_parry");

    private FlameData() {
    }

    /** Lazily loaded JSON of one form (client and server share it). */
    public static final class Data {
        private final String file;
        private AbilityDefinition def;
        private boolean loaded;

        public Data(String name) {
            this.file = "kimetsu-eternal-night/ability/flame/" + name + ".json";
        }

        public synchronized AbilityDefinition get() {
            if (!loaded) {
                loaded = true;
                try {
                    def = AbilityDefinition.load(file);
                } catch (Exception exception) {
                    KIMETSUETERNALNIGHT.LOGGER.error("KIMETSU flame data invalid, {} disabled: {}", file, exception.getMessage());
                }
            }
            return def;
        }
    }

    /** Data of a flame skill id, or null. */
    public static AbilityDefinition data(int id) {
        return switch (id - SkillIds.FLAME_BASE) {
            case 1 -> D1.get();
            case 2 -> D2.get();
            case 3 -> D3.get();
            case 4 -> D4.get();
            case 5 -> D5.get();
            case 6 -> D6.get();
            case 7 -> D7.get();
            case 8 -> D8.get();
            case 9 -> D9.get();
            case 10 -> D10.get();
            case 11 -> D11.get();
            default -> null;
        };
    }

}
