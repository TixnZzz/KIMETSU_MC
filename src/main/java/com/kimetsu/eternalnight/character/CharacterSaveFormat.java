package com.kimetsu.eternalnight.character;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kimetsu.eternalnight.ability.SkillIds;

import java.io.IOException;

/**
 * Versions of {@code characters.json} (see {@code docs/data/SAVE_MIGRATION_POLICY.md}).
 *
 * <ul>
 *   <li>v0: bare map {@code playerUuid -> profile} (before 2026-12-01)</li>
 *   <li>v1: {@code {"schema_version": 1, "characters": {...}}}</li>
 *   <li>v2: v1 + {@code "graveyard": [...]} (dead or reset characters, kept, not deleted)
 *       and new profile fields: status, mastery, unlockedSkills, injuries,
 *       safeTicksLeft, deaths, rebirths (Character Core, 2026-12-03)</li>
 * </ul>
 * Pure JSON, no Minecraft types, so it is unit tested.
 */
public final class CharacterSaveFormat {

    public static final int CURRENT = 2;
    public static final String VERSION_KEY = "schema_version";
    public static final String CHARACTERS_KEY = "characters";
    public static final String GRAVEYARD_KEY = "graveyard";

    private CharacterSaveFormat() {
    }

    /** What was read: the version on disk, live characters and graveyard in the current shape. */
    public record Loaded(int fromVersion, JsonObject characters, JsonArray graveyard) {
        public boolean migrated() {
            return fromVersion != CURRENT;
        }
    }

    /** Reads any known version and migrates it up. Unknown or broken = IOException (fail closed, never empty). */
    public static Loaded read(JsonElement root) throws IOException {
        if (root == null || root.isJsonNull()) {
            return new Loaded(CURRENT, new JsonObject(), new JsonArray());
        }
        if (!root.isJsonObject()) {
            throw new IOException("KIMETSU character data: root is not a JSON object");
        }
        JsonObject object = root.getAsJsonObject();

        int version;
        JsonObject characters;
        JsonArray graveyard = new JsonArray();

        if (!object.has(VERSION_KEY)) {
            // v0: every entry must be a profile object.
            for (var entry : object.entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    throw new IOException("KIMETSU character data v0: entry '" + entry.getKey() + "' is not an object");
                }
            }
            version = 0;
            characters = object.deepCopy();
        } else {
            try {
                version = object.get(VERSION_KEY).getAsInt();
            } catch (RuntimeException exception) {
                throw new IOException("KIMETSU character data: schema_version is not a number", exception);
            }
            if (version > CURRENT || version < 1) {
                throw new IOException("KIMETSU character data: schema_version " + version
                        + " is not supported by this mod version (max " + CURRENT + ")");
            }
            JsonElement map = object.get(CHARACTERS_KEY);
            if (map == null || !map.isJsonObject()) {
                throw new IOException("KIMETSU character data v" + version + ": missing 'characters' object");
            }
            characters = map.getAsJsonObject().deepCopy();
            for (var entry : characters.entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    throw new IOException("KIMETSU character data v" + version + ": entry '" + entry.getKey() + "' is not an object");
                }
            }
            if (version >= 2) {
                JsonElement dead = object.get(GRAVEYARD_KEY);
                if (dead != null && !dead.isJsonNull()) {
                    if (!dead.isJsonArray()) {
                        throw new IOException("KIMETSU character data v" + version + ": 'graveyard' is not an array");
                    }
                    graveyard = dead.getAsJsonArray().deepCopy();
                }
            }
        }

        // v0 -> v1 is only the wrapper (done above). v1 -> v2 adds Core fields.
        if (version < 2) {
            for (var entry : characters.entrySet()) {
                migrateProfileToV2(entry.getValue().getAsJsonObject());
            }
        }
        return new Loaded(version, characters, graveyard);
    }

    /**
     * v1 -> v2 for one profile. Never removes or changes an old field; only adds
     * the new ones. Characters that already know an art keep every form of it
     * (they could cast all 11 before mastery existed).
     */
    static void migrateProfileToV2(JsonObject profile) {
        addIfMissing(profile, "status", CharacterProfile.STATUS_ALIVE);
        if (!profile.has("mastery") || profile.get("mastery").isJsonNull()) {
            profile.add("mastery", new JsonObject());
        }
        if (!profile.has("unlockedSkills") || profile.get("unlockedSkills").isJsonNull()) {
            JsonArray unlocked = new JsonArray();
            String art = profile.has("art") && !profile.get("art").isJsonNull()
                    ? profile.get("art").getAsString()
                    : legacyDefaultArt(profile.has("faction") ? profile.get("faction").getAsString() : null);
            for (int slot = 1; slot <= SkillIds.SLOTS; slot++) {
                int id = SkillIds.forArt(slot, art);
                if (id > 0) {
                    unlocked.add(id);
                }
            }
            profile.add("unlockedSkills", unlocked);
        }
        if (!profile.has("injuries") || profile.get("injuries").isJsonNull()) {
            profile.add("injuries", new JsonArray());
        }
        // Old characters are past the new-character grace period.
        addIfMissing(profile, "safeTicksLeft", 0);
        addIfMissing(profile, "deaths", 0);
        addIfMissing(profile, "rebirths", 0);
    }

    /** Same rule as {@link CharacterProfile#defaultArt(String)}, kept here so this class stays pure. */
    private static String legacyDefaultArt(String faction) {
        return "DEMON".equals(faction) ? "none" : "water";
    }

    private static void addIfMissing(JsonObject object, String key, String value) {
        if (!object.has(key) || object.get(key).isJsonNull()) {
            object.addProperty(key, value);
        }
    }

    private static void addIfMissing(JsonObject object, String key, int value) {
        if (!object.has(key) || object.get(key).isJsonNull()) {
            object.addProperty(key, value);
        }
    }

    /** Wraps the characters map in the current file shape (empty graveyard). */
    public static JsonObject write(JsonElement characters) {
        return write(characters, null);
    }

    /** Wraps characters and graveyard in the current file shape. */
    public static JsonObject write(JsonElement characters, JsonElement graveyard) {
        JsonObject root = new JsonObject();
        root.addProperty(VERSION_KEY, CURRENT);
        root.add(CHARACTERS_KEY, characters == null ? new JsonObject() : characters);
        root.add(GRAVEYARD_KEY, graveyard == null ? new JsonArray() : graveyard);
        return root;
    }
}
