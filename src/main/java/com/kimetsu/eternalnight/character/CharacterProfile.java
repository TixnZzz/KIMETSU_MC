
package com.kimetsu.eternalnight.character;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class CharacterProfile {

    // Identity
    public String characterId;
    public String playerUuid;
    public String playerName;

    // Faction and Rank
    public String faction;
    public String rank;

    // Progression
    public int level;
    public int experience;

    // Character Stats
    public int strength;
    public int agility;
    public int vitality;
    public int stamina;
    public int technique;

    // Hardcore System
    public int lives;

    // Character creation timestamp
    public long createdAt;

    // Required for Gson
    public CharacterProfile() {
    }

    public static CharacterProfile create(
            ServerPlayer player,
            Faction faction
    ) {

        CharacterProfile character = new CharacterProfile();

        character.characterId = UUID.randomUUID().toString();
        character.playerUuid = player.getUUID().toString();
        character.playerName = player.getName().getString();

        character.faction = faction.name();
        character.rank = faction.getStartingRank();

        character.level = 1;
        character.experience = 0;

        // Prototype starting stats
        character.strength = 1;
        character.agility = 1;
        character.vitality = 1;
        character.stamina = 1;
        character.technique = 1;

        character.lives = faction.getStartingLives();

        character.createdAt = System.currentTimeMillis();

        return character;
    }
}
