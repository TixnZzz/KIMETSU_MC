
package com.kimetsu.eternalnight.character;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;

import java.lang.reflect.Type;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class CharacterStorage {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Type DATA_TYPE =
            new TypeToken<Map<String, CharacterProfile>>() {
            }.getType();

    private static Path currentFile;

    private static Map<String, CharacterProfile> characters =
            new HashMap<>();

    private static final Type GRAVEYARD_TYPE =
            new TypeToken<List<CharacterProfile>>() {
            }.getType();

    /** Ended characters (out of lives, or faction reset). Kept, never deleted. */
    private static List<CharacterProfile> graveyard =
            new ArrayList<>();

    private CharacterStorage() {
    }

    private static void loadIfNeeded(
            MinecraftServer server
    ) throws IOException {

        Path file = server.getWorldPath(LevelResource.ROOT)
                .resolve("data")
                .resolve("kimetsu")
                .resolve("characters.json");

        if (file.equals(currentFile)) {
            return;
        }

        Map<String, CharacterProfile> loaded =
                new HashMap<>();
        List<CharacterProfile> loadedGraveyard =
                new ArrayList<>();
        boolean migrated = false;

        if (Files.exists(file)) {

            try (Reader reader =
                         Files.newBufferedReader(
                                 file,
                                 StandardCharsets.UTF_8
                         )) {

                JsonElement root = JsonParser.parseReader(reader);
                CharacterSaveFormat.Loaded read = CharacterSaveFormat.read(root);

                Map<String, CharacterProfile> data =
                        GSON.fromJson(read.characters(), DATA_TYPE);

                if (data != null) {
                    loaded.putAll(data);
                }

                List<CharacterProfile> dead =
                        GSON.fromJson(read.graveyard(), GRAVEYARD_TYPE);

                if (dead != null) {
                    loadedGraveyard.addAll(dead);
                }

                if (read.migrated()) {
                    backup(file, read.fromVersion());
                    migrated = true;
                }

            } catch (JsonParseException | IllegalStateException exception) {

                throw new IOException(
                        "KIMETSU character data is invalid.",
                        exception
                );
            }
        }

        currentFile = file;
        characters = loaded;
        graveyard = loadedGraveyard;

        if (migrated) {
            // Backup is on disk; write the current format once so the next
            // start does not migrate (and back up) again.
            save();
        }
    }

    public static Optional<CharacterProfile> find(
            MinecraftServer server,
            UUID playerUuid
    ) throws IOException {

        loadIfNeeded(server);

        return Optional.ofNullable(
                characters.get(playerUuid.toString())
        );
    }

    /** True when a live character other than {@code exceptPlayer}'s already uses this name (any case). */
    public static boolean isNameTaken(
            MinecraftServer server,
            String name,
            UUID exceptPlayer
    ) throws IOException {

        loadIfNeeded(server);

        for (CharacterProfile profile : characters.values()) {
            if (profile.displayName != null
                    && profile.displayName.equalsIgnoreCase(name)
                    && !exceptPlayer.toString().equals(profile.playerUuid)) {
                return true;
            }
        }
        return false;
    }

    public static boolean create(
            MinecraftServer server,
            CharacterProfile character
    ) throws IOException {

        loadIfNeeded(server);

        if (characters.containsKey(character.playerUuid)) {
            return false;
        }

        characters.put(
                character.playerUuid,
                character
        );

        try {
            save();

        } catch (IOException exception) {

            characters.remove(character.playerUuid);
            throw exception;
        }

        // Apply stat attributes and sync the book right away, not on next join.
        net.minecraft.server.level.ServerPlayer online = server.getPlayerList()
                .getPlayer(java.util.UUID.fromString(character.playerUuid));
        if (online != null) {
            com.kimetsu.eternalnight.progression.Progression.refresh(online);
        }

        return true;
    }

    /**
     * Faction reset: ends the player's character so they have no faction again
     * (level, stats, rank, lives and art all go; a new pick starts fresh).
     * The old profile moves to the graveyard, it is not deleted.
     * Returns false when there was no profile. Restores it if the save fails.
     */
    public static boolean delete(
            MinecraftServer server,
            UUID playerUuid
    ) throws IOException {
        return retire(server, playerUuid, CharacterProfile.STATUS_RESET);
    }

    /**
     * Ends the live character: it moves to the graveyard with {@code status}
     * ({@link CharacterProfile#STATUS_DEAD} or {@link CharacterProfile#STATUS_RESET}).
     * The player has no character afterwards. Restores it if the save fails.
     */
    public static boolean retire(
            MinecraftServer server,
            UUID playerUuid,
            String status
    ) throws IOException {

        loadIfNeeded(server);

        CharacterProfile removed = characters.remove(playerUuid.toString());
        if (removed == null) {
            return false;
        }
        String oldStatus = removed.status;
        long oldEndedAt = removed.endedAt;
        removed.status = status;
        removed.endedAt = System.currentTimeMillis();
        graveyard.add(removed);

        try {
            save();

        } catch (IOException exception) {

            graveyard.remove(graveyard.size() - 1);
            removed.status = oldStatus;
            removed.endedAt = oldEndedAt;
            characters.put(playerUuid.toString(), removed);
            throw exception;
        }

        // Clear stat attributes and tell the book there is no character.
        net.minecraft.server.level.ServerPlayer online = server.getPlayerList().getPlayer(playerUuid);
        if (online != null) {
            com.kimetsu.eternalnight.progression.Progression.refresh(online);
        }

        return true;
    }

    /** Ended characters of one player, oldest first. */
    public static List<CharacterProfile> graveyardOf(
            MinecraftServer server,
            UUID playerUuid
    ) throws IOException {

        loadIfNeeded(server);

        String key = playerUuid.toString();
        List<CharacterProfile> result = new ArrayList<>();
        for (CharacterProfile profile : graveyard) {
            if (key.equals(profile.playerUuid)) {
                result.add(profile);
            }
        }
        return result;
    }

    /** Writes all profiles after an in-place change (level, stats). */
    public static void save(
            MinecraftServer server
    ) throws IOException {

        loadIfNeeded(server);
        save();
    }

    /**
     * Copy of the old file before the first write in a newer format
     * ({@code docs/data/SAVE_MIGRATION_POLICY.md} rule 3).
     */
    private static void backup(Path file, int fromVersion) throws IOException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path copy = file.resolveSibling(file.getFileName() + ".v" + fromVersion + "." + stamp + ".bak");
        Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
        com.kimetsu.eternalnight.KIMETSUETERNALNIGHT.LOGGER.info(
                "KIMETSU character data is v{}; backup written to {}", fromVersion, copy.getFileName());
    }

    private static void save() throws IOException {

        Files.createDirectories(currentFile.getParent());

        Path temporaryFile = currentFile.resolveSibling(
                currentFile.getFileName() + ".tmp"
        );

        try (Writer writer =
                     Files.newBufferedWriter(
                             temporaryFile,
                             StandardCharsets.UTF_8
                     )) {

            GSON.toJson(CharacterSaveFormat.write(
                    GSON.toJsonTree(characters, DATA_TYPE),
                    GSON.toJsonTree(graveyard, GRAVEYARD_TYPE)), writer);
        }

        try {

            Files.move(
                    temporaryFile,
                    currentFile,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );

        } catch (AtomicMoveNotSupportedException exception) {

            Files.move(
                    temporaryFile,
                    currentFile,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }
}
