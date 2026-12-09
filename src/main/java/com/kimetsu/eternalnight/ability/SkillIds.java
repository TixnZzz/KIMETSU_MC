package com.kimetsu.eternalnight.ability;

/**
 * One number space for every skill on the wire, in cooldowns, locks and fx.
 *
 * <p>Human Water Breathing forms are 1..11. Demon Thread Blood Art forms are
 * {@link #THREAD_BASE} + slot (101..111), so a demon's skill key N sends 100+N.
 * Same slot keys, different style, no clash in cooldowns or lock config.
 * Human Flame Breathing forms are {@link #FLAME_BASE} + slot (301..311).
 * The twelve other breathings ({@link #BREATHS}) take {@link #BREATH_BASE} + 100 per
 * style + slot: Thunder 401..411, Wind 501..511 ... Moon 1501..1511.</p>
 */
public final class SkillIds {

    public static final int SLOTS = 11;
    public static final int THREAD_BASE = 100;
    public static final int FLAME_BASE = 300;
    /** First of the twelve data-driven breathings (ability/breath). */
    public static final int BREATH_BASE = 400;
    /** Art ids of the data-driven breathings, in id order (index i = base 400 + 100 i). */
    public static final String[] BREATHS = {
            "thunder", "wind", "stone", "mist", "serpent", "sound",
            "insect", "flower", "love", "beast", "sun", "moon",
            // Blood Demon Arts on the same engine (demons only, bare hands): 1601..2411.
            "compass", "cryo", "sickle", "obi", "emotion", "spatial", "bloodfire", "vector", "dream"};
    /** Index in {@link #BREATHS} of the first Blood Demon Art (Compass 1601). */
    public static final int DEMON_FIRST = 12;
    /** Highest skill id + 1 (array sizes). */
    public static final int MAX_ID = BREATH_BASE + 100 * BREATHS.length;

    private SkillIds() {
    }

    public static boolean isWater(int id) {
        return id >= 1 && id <= SLOTS;
    }

    public static boolean isThread(int id) {
        return id > THREAD_BASE && id <= THREAD_BASE + SLOTS;
    }

    public static boolean isFlame(int id) {
        return id > FLAME_BASE && id <= FLAME_BASE + SLOTS;
    }

    /** One of the twelve data-driven breathings (Thunder 401..411 ... Moon 1501..1511). */
    public static boolean isBreath(int id) {
        return id > BREATH_BASE && id < MAX_ID && id % 100 >= 1 && id % 100 <= SLOTS;
    }

    /** Index into {@link #BREATHS} of a breath skill id, or -1. */
    public static int breathIndex(int id) {
        return isBreath(id) ? (id - BREATH_BASE) / 100 : -1;
    }

    /** Index into {@link #BREATHS} of an art id, or -1. */
    public static int breathIndex(String art) {
        for (int i = 0; i < BREATHS.length; i++) {
            if (BREATHS[i].equals(art)) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isBreathArt(String art) {
        return breathIndex(art) >= 0;
    }

    /** A data-driven Blood Demon Art form (Compass 1601..1611 ... Dream 2401..2411). */
    public static boolean isDemonArt(int id) {
        return breathIndex(id) >= DEMON_FIRST;
    }

    /** Right-click basic combo step of a Blood Demon Art: style base + 95 + step (step 1..4 = 96..99). */
    public static boolean isDemonBasic(int id) {
        return id > BREATH_BASE && id < MAX_ID && id % 100 >= 96 && (id - BREATH_BASE) / 100 >= DEMON_FIRST;
    }

    /** Skill id of basic combo step {@code step} (1..4) of a Blood Demon Art, or 0. */
    public static int demonBasic(String art, int step) {
        int index = breathIndex(art);
        return index >= DEMON_FIRST && step >= 1 && step <= 4 ? breathBase(index) + 95 + step : 0;
    }

    /** Art id of a data-driven Blood Demon Art ({@code compass} .. {@code dream}). */
    public static boolean isDemonArtName(String art) {
        return breathIndex(art) >= DEMON_FIRST;
    }

    /** Human breathing art of the data-driven set (Thunder .. Moon). */
    public static boolean isHumanBreathArt(String art) {
        int index = breathIndex(art);
        return index >= 0 && index < DEMON_FIRST;
    }

    /** Skill id base of a breath style index (slot 1 = base + 1). */
    public static int breathBase(int index) {
        return BREATH_BASE + 100 * index;
    }

    public static boolean isValid(int id) {
        return isWater(id) || isThread(id) || isFlame(id) || isBreath(id);
    }

    /** Key slot 1..11 of a skill id. */
    public static int slot(int id) {
        if (isBreath(id)) {
            return id % 100;
        }
        return isThread(id) ? id - THREAD_BASE : isFlame(id) ? id - FLAME_BASE : id;
    }

    /** Skill id for a key slot: demons get thread forms, everyone else water. */
    public static int forSlot(int slot, boolean demon) {
        return demon ? THREAD_BASE + slot : slot;
    }

    /** Skill id for a key slot of an art ({@code water}, {@code thread}, {@code flame}); 0 for none. */
    public static int forArt(int slot, String art) {
        return switch (art) {
            case "water" -> slot;
            case "thread" -> THREAD_BASE + slot;
            case "flame" -> FLAME_BASE + slot;
            default -> breathIndex(art) >= 0 ? breathBase(breathIndex(art)) + slot : 0;
        };
    }

    public static String style(int id) {
        if (isBreath(id)) {
            return BREATHS[breathIndex(id)];
        }
        return isThread(id) ? "thread" : isFlame(id) ? "flame" : "water";
    }

    /** Animation clip played on cast, e.g. {@code skill.water_7}, {@code skill.thread_3}, {@code skill.flame_9}. */
    public static String clip(int id) {
        return "skill." + style(id) + "_" + slot(id);
    }

    /** Lang key base, e.g. {@code kimetsu.form.thread.1}. */
    public static String nameKey(int id) {
        return "kimetsu.form." + style(id) + "." + slot(id);
    }
}
