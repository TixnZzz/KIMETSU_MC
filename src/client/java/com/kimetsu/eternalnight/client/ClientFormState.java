package com.kimetsu.eternalnight.client;

/**
 * Client copy of the form cooldowns, display only.
 */
public final class ClientFormState {

    public static final int FORM_COUNT = 11;

    private static final int[] REMAINING = new int[FORM_COUNT];

    private ClientFormState() {
    }

    public static void update(int[] values) {
        for (int index = 0; index < FORM_COUNT; index++) {
            REMAINING[index] = index < values.length ? Math.max(0, values[index]) : 0;
        }
    }

    public static int remaining(int formId) {
        formId = com.kimetsu.eternalnight.ability.SkillIds.slot(formId); // Thread 101..111 -> slot
        if (formId < 1 || formId > FORM_COUNT) {
            return 0;
        }

        return REMAINING[formId - 1];
    }

    public static void tick() {
        for (int index = 0; index < FORM_COUNT; index++) {
            if (REMAINING[index] > 0) {
                REMAINING[index]--;
            }
        }
    }
}
