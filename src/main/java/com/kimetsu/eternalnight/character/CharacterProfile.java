
package com.kimetsu.eternalnight.character;

import com.kimetsu.eternalnight.progression.StatBalance;
import com.kimetsu.eternalnight.progression.StatType;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CharacterProfile {

    // Identity
    public String characterId;
    public String playerUuid;
    public String playerName;
    /**
     * Character name picked on the creation screen (3-16 letters, numbers or _).
     * Everyone sees this instead of the account name. Null in older saves.
     * Only an admin can change it ({@code /kimetsu core <player> rename}).
     */
    public String displayName;
    /** Look picked on the creation screen. Null in older saves = own Minecraft skin. */
    public Appearance appearance;

    // Faction and Rank
    public String faction;
    public String rank;

    // Progression
    public int level;
    public int experience;
    /** Stat points earned but not spent yet. */
    public int unspentPoints;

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

    // ----- Character Core (save v2) -----

    public static final String STATUS_ALIVE = "ALIVE";
    /** Out of lives: kept in the graveyard, the player must make a new character. */
    public static final String STATUS_DEAD = "DEAD";
    /** Dropped by a faction reset scroll: kept in the graveyard. */
    public static final String STATUS_RESET = "RESET";


    /** {@link #STATUS_ALIVE} for every character in the live map. */
    public String status = STATUS_ALIVE;

    /** Mastery points per art id ({@code water}, {@code flame}, {@code thread}). */
    public Map<String, Integer> mastery = new HashMap<>();

    /** Skill ids ({@code SkillIds}) this character may cast. Not enforced yet (Core part 5). */
    public List<Integer> unlockedSkills = new ArrayList<>();

    /** Lasting wounds, e.g. a severed arm (only from a rare critical hit). Not applied yet (Core part 4). */
    public List<Injury> injuries = new ArrayList<>();

    /** Reserved for safe time (on hold, not used by any rule yet). Always 0 for now. */
    public int safeTicksLeft;

    /** Deaths of this character (every death, safe or not). */
    public int deaths;

    /** How many characters this player had before this one (carried over on rebirth). */
    public int rebirths;

    /** Epoch ms of retirement; only set in the graveyard. */
    public long endedAt;

    /** One lasting wound. */
    public static class Injury {
        /** e.g. {@code severed_arm}. */
        public String type;
        /** e.g. {@code left_arm}, {@code right_arm}. */
        public String part;
        /** Epoch ms when it happened. */
        public long since;

        public Injury() {
        }

        public Injury(String type, String part, long since) {
            this.type = type;
            this.part = part;
            this.since = since;
        }
    }

    /** Name everyone sees: the character name, or the account name for older saves. */
    public String characterName() {
        return displayName != null && !displayName.isEmpty() ? displayName : playerName;
    }

    public int mastery(String art) {
        return mastery == null ? 0 : mastery.getOrDefault(art, 0);
    }

    public boolean isUnlocked(int skillId) {
        return unlockedSkills != null && unlockedSkills.contains(skillId);
    }

    public boolean isSafe() {
        return safeTicksLeft > 0;
    }

    /**
     * Learned skill art: {@code water} (Water Breathing, human), {@code thread}
     * (Thread Blood Demon Art, demon) or {@code none} (removed). One art at a
     * time: the skill keys 1..11 cast only this art's forms, so they never
     * overlap. New characters start with {@code none}. Null in older saves = the
     * faction's old default ({@link #art()}).
     */
    public String art;

    /**
     * The learned art. New characters are saved with {@code none}. A null art only
     * comes from saves made before arts existed: those humans keep Water Breathing
     * (what they always had), so old characters do not lose their skills.
     */
    public String art() {
        return art == null ? defaultArt(faction) : art;
    }

    public static String defaultArt(String faction) {
        return Faction.DEMON.name().equals(faction) ? "none" : "water";
    }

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

        character.level = StatBalance.START_LEVEL;
        character.experience = 0;
        character.unspentPoints = 0;

        for (StatType stat : StatType.values()) {
            character.setStat(stat, StatBalance.START_STAT);
        }

        character.lives = faction.getStartingLives();

        character.createdAt = System.currentTimeMillis();
        // New characters start with no art: learn one from an art scroll or /kimetsu art learn.
        character.art = "none";
        character.status = STATUS_ALIVE;
        // Safe time is on hold (Tin 2026-12-03): new characters get none for now.
        character.safeTicksLeft = 0;

        return character;
    }

    public int getStat(StatType stat) {
        return switch (stat) {
            case STRENGTH -> strength;
            case AGILITY -> agility;
            case VITALITY -> vitality;
            case STAMINA -> stamina;
            case TECHNIQUE -> technique;
        };
    }

    public void setStat(StatType stat, int value) {
        switch (stat) {
            case STRENGTH -> strength = value;
            case AGILITY -> agility = value;
            case VITALITY -> vitality = value;
            case STAMINA -> stamina = value;
            case TECHNIQUE -> technique = value;
        }
    }

    public int[] statArray() {
        int[] values = new int[StatType.COUNT];
        for (StatType stat : StatType.values()) {
            values[stat.ordinal()] = getStat(stat);
        }
        return values;
    }

    /**
     * Fixes old or hand-edited data: prototype profiles started every stat at
     * 1, the sheet starts at 10. Returns true when something changed.
     */
    public boolean normalize() {
        boolean changed = false;
        // Hand-edited saves may hold null for Core fields.
        if (status == null) {
            status = STATUS_ALIVE;
            changed = true;
        }
        if (mastery == null) {
            mastery = new HashMap<>();
            changed = true;
        }
        if (unlockedSkills == null) {
            unlockedSkills = new ArrayList<>();
            changed = true;
        }
        if (injuries == null) {
            injuries = new ArrayList<>();
            changed = true;
        }
        if (safeTicksLeft < 0 || lives < 0 || deaths < 0 || rebirths < 0) {
            safeTicksLeft = Math.max(0, safeTicksLeft);
            lives = Math.max(0, lives);
            deaths = Math.max(0, deaths);
            rebirths = Math.max(0, rebirths);
            changed = true;
        }
        if (level < StatBalance.START_LEVEL) {
            level = StatBalance.START_LEVEL;
            changed = true;
        }
        if (level > StatBalance.MAX_LEVEL) {
            level = StatBalance.MAX_LEVEL;
            changed = true;
        }
        if (experience < 0 || unspentPoints < 0) {
            experience = Math.max(0, experience);
            unspentPoints = Math.max(0, unspentPoints);
            changed = true;
        }
        for (StatType stat : StatType.values()) {
            int value = getStat(stat);
            int fixed = Math.max(StatBalance.START_STAT, Math.min(StatBalance.HARD_CAP, value));
            if (fixed != value) {
                setStat(stat, fixed);
                changed = true;
            }
        }
        return changed;
    }
}
