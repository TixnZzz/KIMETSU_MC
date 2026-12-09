package com.kimetsu.eternalnight.ability;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global registry for breathing styles and abilities.
 */
public final class AbilityRegistry {

    private static final Map<String, BreathStyle> STYLES = new LinkedHashMap<>();

    private AbilityRegistry() {
    }

    public static void register(BreathStyle style) {
        STYLES.put(style.id(), style);
    }

    public static BreathStyle get(String id) {
        return STYLES.get(id);
    }

    public static Map<String, BreathStyle> all() {
        return Collections.unmodifiableMap(STYLES);
    }
}
