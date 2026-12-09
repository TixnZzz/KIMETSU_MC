package com.kimetsu.eternalnight.character;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CharacterSaveFormatTest {

    private static final String HUMAN = "11111111-1111-1111-1111-111111111111";
    private static final String DEMON = "22222222-2222-2222-2222-222222222222";

    private static final String V0 = """
            { "11111111-1111-1111-1111-111111111111": {
                "characterId": "c1", "playerUuid": "11111111-1111-1111-1111-111111111111",
                "playerName": "Tin", "faction": "HUMAN", "rank": "MIZUNOTO",
                "level": 7, "experience": 12, "unspentPoints": 3,
                "strength": 14, "agility": 10, "vitality": 11, "stamina": 10, "technique": 16,
                "lives": 3, "createdAt": 1796110000000 } }
            """;

    /** Real v1 shape (written by the mod 2026-12-02): flame human + demon with no art. */
    private static final String V1 = """
            { "schema_version": 1, "characters": {
              "11111111-1111-1111-1111-111111111111": {
                "characterId": "c1", "playerUuid": "11111111-1111-1111-1111-111111111111",
                "playerName": "Tin", "faction": "HUMAN", "rank": "UNRANKED",
                "level": 12, "experience": 40, "unspentPoints": 0,
                "strength": 20, "agility": 12, "vitality": 15, "stamina": 10, "technique": 18,
                "lives": 2, "createdAt": 1796110000000, "art": "flame" },
              "22222222-2222-2222-2222-222222222222": {
                "characterId": "c2", "playerUuid": "22222222-2222-2222-2222-222222222222",
                "playerName": "Oni", "faction": "DEMON", "rank": "UNRANKED",
                "level": 1, "experience": 0, "unspentPoints": 0,
                "strength": 10, "agility": 10, "vitality": 10, "stamina": 10, "technique": 10,
                "lives": 2, "createdAt": 1796110000000, "art": "none" } } }
            """;

    private static void assertKeepsOldFields(JsonObject before, JsonObject after) {
        for (Map.Entry<String, JsonElement> field : before.entrySet()) {
            assertEquals(field.getValue(), after.get(field.getKey()), "field " + field.getKey() + " must survive");
        }
    }

    @Test
    void v0MigratesWithoutLosingFields() throws IOException {
        JsonElement root = JsonParser.parseString(V0);
        CharacterSaveFormat.Loaded loaded = CharacterSaveFormat.read(root);

        assertEquals(0, loaded.fromVersion());
        assertTrue(loaded.migrated());
        assertKeepsOldFields(root.getAsJsonObject().getAsJsonObject(HUMAN),
                loaded.characters().getAsJsonObject(HUMAN));

        // v0 human had no art field = old Water Breathing: keeps all 11 water forms.
        JsonArray unlocked = loaded.characters().getAsJsonObject(HUMAN).getAsJsonArray("unlockedSkills");
        assertEquals(11, unlocked.size());
        assertEquals(1, unlocked.get(0).getAsInt());

        JsonObject written = CharacterSaveFormat.write(loaded.characters(), loaded.graveyard());
        assertEquals(CharacterSaveFormat.CURRENT, written.get("schema_version").getAsInt());

        CharacterSaveFormat.Loaded again = CharacterSaveFormat.read(written);
        assertFalse(again.migrated());
        assertEquals(loaded.characters(), again.characters());
    }

    @Test
    void v1MigratesToV2WithCoreDefaults() throws IOException {
        JsonObject root = JsonParser.parseString(V1).getAsJsonObject();
        CharacterSaveFormat.Loaded loaded = CharacterSaveFormat.read(root);

        assertEquals(1, loaded.fromVersion());
        assertTrue(loaded.migrated());
        assertEquals(0, loaded.graveyard().size());

        JsonObject human = loaded.characters().getAsJsonObject(HUMAN);
        assertKeepsOldFields(root.getAsJsonObject("characters").getAsJsonObject(HUMAN), human);
        assertEquals("ALIVE", human.get("status").getAsString());
        assertEquals(0, human.get("safeTicksLeft").getAsInt(), "old characters get no new-character safe time");
        assertEquals(0, human.get("deaths").getAsInt());
        assertEquals(0, human.get("rebirths").getAsInt());
        assertEquals(0, human.getAsJsonObject("mastery").size());
        assertEquals(0, human.getAsJsonArray("injuries").size());
        JsonArray flame = human.getAsJsonArray("unlockedSkills");
        assertEquals(11, flame.size(), "flame user keeps every flame form");
        assertEquals(301, flame.get(0).getAsInt());

        JsonObject demon = loaded.characters().getAsJsonObject(DEMON);
        assertEquals(0, demon.getAsJsonArray("unlockedSkills").size(), "no art = nothing unlocked");
    }

    @Test
    void v2RoundTripKeepsGraveyard() throws IOException {
        JsonObject root = JsonParser.parseString("""
                { "schema_version": 2, "characters": {},
                  "graveyard": [ { "characterId": "old", "playerUuid": "x", "status": "DEAD" } ] }
                """).getAsJsonObject();
        CharacterSaveFormat.Loaded loaded = CharacterSaveFormat.read(root);

        assertFalse(loaded.migrated());
        assertEquals(1, loaded.graveyard().size());
        assertEquals(root, CharacterSaveFormat.write(loaded.characters(), loaded.graveyard()));
    }

    @Test
    void futureVersionIsRefused() {
        JsonElement root = JsonParser.parseString("{\"schema_version\": 99, \"characters\": {}}");
        assertThrows(IOException.class, () -> CharacterSaveFormat.read(root));
    }

    @Test
    void brokenDataIsRefusedNotEmptied() {
        assertThrows(IOException.class, () -> CharacterSaveFormat.read(JsonParser.parseString("[1,2]")));
        assertThrows(IOException.class, () -> CharacterSaveFormat.read(JsonParser.parseString("{\"x\": 5}")));
        assertThrows(IOException.class, () -> CharacterSaveFormat.read(JsonParser.parseString("{\"schema_version\": 1}")));
        assertThrows(IOException.class, () -> CharacterSaveFormat.read(JsonParser.parseString(
                "{\"schema_version\": 2, \"characters\": {}, \"graveyard\": 5}")));
    }

    @Test
    void emptyFileIsEmptyCurrent() throws IOException {
        CharacterSaveFormat.Loaded loaded = CharacterSaveFormat.read(null);
        assertEquals(CharacterSaveFormat.CURRENT, loaded.fromVersion());
        assertEquals(0, loaded.characters().size());
        assertEquals(0, loaded.graveyard().size());
    }
}
