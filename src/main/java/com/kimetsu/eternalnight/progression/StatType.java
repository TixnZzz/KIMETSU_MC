package com.kimetsu.eternalnight.progression;

/**
 * The five character stats from the balance sheet (Stat.txt v0.1).
 * Order matters: it is the wire order of every stat array.
 */
public enum StatType {
    // Short texts: they sit on one line of the Stats page at 0.75 scale.
    STRENGTH("STR", "Strength", "Physical attack", "guard break"),
    AGILITY("AGI", "Agility", "Move speed", "attack speed, dodge"),
    VITALITY("VIT", "Vitality", "Max HP", "stagger resist"),
    STAMINA("STA", "Stamina", "Max stamina", "recovery"),
    TECHNIQUE("TEC", "Technique", "Skill power", "breathing or Blood Art");

    public static final int COUNT = values().length;

    private final String shortName;
    private final String displayName;
    private final String mainEffect;
    private final String sideEffect;

    StatType(String shortName, String displayName, String mainEffect, String sideEffect) {
        this.shortName = shortName;
        this.displayName = displayName;
        this.mainEffect = mainEffect;
        this.sideEffect = sideEffect;
    }

    public String shortName() {
        return shortName;
    }

    public String displayName() {
        return displayName;
    }

    public String mainEffect() {
        return mainEffect;
    }

    public String sideEffect() {
        return sideEffect;
    }
}
