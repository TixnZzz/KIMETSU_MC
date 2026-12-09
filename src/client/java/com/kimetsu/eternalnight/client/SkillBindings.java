package com.kimetsu.eternalnight.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Which breathing form each skill key casts. Client only, saved to
 * {@code config/kimetsu-skill-keys.json}.
 *
 * <p>There are 11 skill keys: {@code 1-9}, {@code 0} and {@code -}. Each key
 * holds one form id, or 0 for none. A form sits on at most one key.</p>
 */
public final class SkillBindings {

    public static final int KEY_COUNT = 11;
    private static final String[] LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-"};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int[] FORM_AT_KEY = new int[KEY_COUNT];
    private static boolean loaded;

    private SkillBindings() {
    }

    public static String keyLabel(int key) {
        return key >= 0 && key < KEY_COUNT ? LABELS[key] : "?";
    }

    /** Form on this key, or 0. */
    public static int formAt(int key) {
        ensureLoaded();
        return key >= 0 && key < KEY_COUNT ? FORM_AT_KEY[key] : 0;
    }

    /** Key that casts this form, or -1. */
    public static int keyOf(int formId) {
        ensureLoaded();
        for (int i = 0; i < KEY_COUNT; i++) {
            if (FORM_AT_KEY[i] == formId) {
                return i;
            }
        }
        return -1;
    }

    /** Puts a form on a key. A form already on that key swaps to the old key. */
    public static void bind(int formId, int key) {
        ensureLoaded();
        if (key < 0 || key >= KEY_COUNT) {
            return;
        }
        int oldKey = keyOf(formId);
        int displaced = FORM_AT_KEY[key];
        FORM_AT_KEY[key] = formId;
        if (oldKey >= 0 && oldKey != key) {
            FORM_AT_KEY[oldKey] = displaced;
        }
        save();
    }

    public static void unbind(int formId) {
        int key = keyOf(formId);
        if (key >= 0) {
            FORM_AT_KEY[key] = 0;
            save();
        }
    }

    public static void resetDefaults() {
        for (int i = 0; i < KEY_COUNT; i++) {
            FORM_AT_KEY[i] = i + 1;
        }
        loaded = true;
        save();
    }

    // ---------------------------------------------------------------------

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("kimetsu-skill-keys.json");
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (int i = 0; i < KEY_COUNT; i++) {
            FORM_AT_KEY[i] = i + 1;
        }
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data != null && data.keys != null && data.keys.length == KEY_COUNT) {
                boolean[] seen = new boolean[KEY_COUNT + 2];
                for (int i = 0; i < KEY_COUNT; i++) {
                    int form = data.keys[i];
                    boolean valid = form >= 1 && form <= ClientSkillMode.FORM_COUNT && !seen[form];
                    FORM_AT_KEY[i] = valid ? form : 0;
                    if (valid) {
                        seen[form] = true;
                    }
                }
            }
        } catch (IOException | JsonParseException exception) {
            KIMETSUETERNALNIGHT.LOGGER.warn("Bad skill key file, using defaults", exception);
        }
    }

    private static void save() {
        Data data = new Data();
        data.keys = Arrays.copyOf(FORM_AT_KEY, KEY_COUNT);
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
                GSON.toJson(data, writer);
            }
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.warn("Unable to save skill keys", exception);
        }
    }

    private static final class Data {
        /** Index = key (1-9, 0, -), value = form id or 0. */
        int[] keys;
    }
}
