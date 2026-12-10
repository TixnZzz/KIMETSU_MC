package com.kimetsu.eternalnight.client.light;

import com.kimetsu.eternalnight.ability.SkillIds;

import java.util.Map;

/**
 * Light colour (0xRRGGBB) of every Breathing style and Blood Demon Art, for {@link SkillLights}.
 * Hues follow each art's VFX palette ({@code BreathElement}, saturated a little so they read as light).
 */
public final class PowerColors {

    public static final int DEFAULT = 0xFFE8C8;

    private static final Map<String, Integer> COLORS = Map.ofEntries(
            // Breathing styles
            Map.entry("water", 0x2FA8E0),
            Map.entry("flame", 0xFF8A1E),
            Map.entry("thunder", 0xFFD91A),
            Map.entry("wind", 0x5CE0A8),
            Map.entry("stone", 0xC8A070),
            Map.entry("mist", 0x7AE0EC),
            Map.entry("serpent", 0xA088E0),
            Map.entry("sound", 0xFFB43C),
            Map.entry("insect", 0x8C8CFF),
            Map.entry("flower", 0xF77AB0),
            Map.entry("love", 0xFF5AC8),
            Map.entry("beast", 0x7CB8F0),
            Map.entry("sun", 0xFF7A1E),
            Map.entry("moon", 0xA86CFF),
            // Blood Demon Arts
            Map.entry("thread", 0xB07CE8),
            Map.entry("blood_thread", 0xE0203C),
            Map.entry("compass", 0x4FA8FF),
            Map.entry("cryo", 0x7CC8F4),
            Map.entry("sickle", 0xE01818),
            Map.entry("obi", 0xC860A0),
            Map.entry("emotion", 0xE0A040),
            Map.entry("spatial", 0xD8A860),
            Map.entry("bloodfire", 0xF0306A),
            Map.entry("vector", 0xFF3C64),
            Map.entry("dream", 0xE070D8));

    private PowerColors() {
    }

    /** Colour of an art id ("water", "bloodfire" ...), or {@link #DEFAULT}. */
    public static int of(String id) {
        return id == null ? DEFAULT : COLORS.getOrDefault(id, DEFAULT);
    }

    /** Colour of a skill / fx id on the wire (water 1..11, thread 101.., flame 301.., data-driven 401..). */
    public static int ofSkill(int form) {
        if (form >= 1 && form <= SkillIds.SLOTS) {
            return of("water");
        }
        if (form > SkillIds.THREAD_BASE && form < SkillIds.FLAME_BASE) {
            return of("thread");
        }
        if (form > SkillIds.FLAME_BASE && form < SkillIds.BREATH_BASE) {
            return of("flame");
        }
        if (form > SkillIds.BREATH_BASE && form < SkillIds.MAX_ID) {
            return of(SkillIds.BREATHS[(form - SkillIds.BREATH_BASE) / 100]);
        }
        return DEFAULT;
    }
}
