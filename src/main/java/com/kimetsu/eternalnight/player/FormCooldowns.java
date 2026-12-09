package com.kimetsu.eternalnight.player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-form cooldown table. Server authoritative; the client only receives a copy
 * for the form wheel display.
 */
public final class FormCooldowns {

    public static final int FORM_COUNT = 11;

    private static final Map<UUID, long[]> READY_AT = new HashMap<>();

    private FormCooldowns() {
    }

    private static long[] table(UUID playerId) {
        return READY_AT.computeIfAbsent(playerId, ignored -> new long[FORM_COUNT + 1]);
    }

    public static boolean isReady(UUID playerId, int formId, long gameTime) {
        // One art at a time (SkillArts): Thread forms 101..111 share the slot table 1..11.
        formId = com.kimetsu.eternalnight.ability.SkillIds.slot(formId);
        if (formId < 1 || formId > FORM_COUNT) {
            return false;
        }

        return table(playerId)[formId] <= gameTime;
    }

    public static void set(UUID playerId, int formId, int ticks, long gameTime) {
        formId = com.kimetsu.eternalnight.ability.SkillIds.slot(formId);
        if (formId < 1 || formId > FORM_COUNT) {
            return;
        }

        table(playerId)[formId] = gameTime + Math.max(0, ticks);
    }

    /** Remaining ticks, index 0 = form 1. */
    public static int[] remaining(UUID playerId, long gameTime) {
        long[] stored = table(playerId);
        int[] result = new int[FORM_COUNT];

        for (int formId = 1; formId <= FORM_COUNT; formId++) {
            result[formId - 1] = (int) Math.max(0L, stored[formId] - gameTime);
        }

        return result;
    }

    public static void clear(UUID playerId) {
        READY_AT.remove(playerId);
    }
}
