
package com.kimetsu.eternalnight.character;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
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

import java.util.HashMap;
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

        if (Files.exists(file)) {

            try (Reader reader =
                         Files.newBufferedReader(
                                 file,
                                 StandardCharsets.UTF_8
                         )) {

                Map<String, CharacterProfile> data =
                        GSON.fromJson(reader, DATA_TYPE);

                if (data != null) {
                    loaded.putAll(data);
                }

            } catch (JsonParseException exception) {

                throw new IOException(
                        "KIMETSU character data is invalid.",
                        exception
                );
            }
        }

        currentFile = file;
        characters = loaded;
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

        return true;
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

            GSON.toJson(characters, writer);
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
