
package com.kimetsu.eternalnight.character;

public enum Faction {

    HUMAN(3, "MIZUNOTO"),
    DEMON(2, "UNRANKED");

    private final int startingLives;
    private final String startingRank;

    Faction(int startingLives, String startingRank) {
        this.startingLives = startingLives;
        this.startingRank = startingRank;
    }

    public int getStartingLives() {
        return startingLives;
    }

    public String getStartingRank() {
        return startingRank;
    }

    public String getDisplayName() {
        return switch (this) {
            case HUMAN -> "Demon Slayer Corps";
            case DEMON -> "Demon";
        };
    }
}
