package com.kimetsu.eternalnight.ability.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One ability definition from JSON (schema in {@code docs/data/DATA_SCHEMA.md}).
 *
 * <p>VS-1 keeps it small: a fixed header plus a flat {@code values} table that
 * the form code reads by name. Generalize after 2-3 abilities use it. Files ship
 * inside the mod jar (classpath), so the client and a dedicated server read the
 * same numbers.</p>
 */
public record AbilityDefinition(
        int schemaVersion,
        String id,
        String faction,
        String style,
        int form,
        int cooldownTicks,
        Map<String, Double> values
) {

    public static final int SCHEMA_VERSION = 1;

    /** Number by name. A missing key is a bug in the JSON, not a default. */
    public double num(String key) {
        Double value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException(id + ": missing value '" + key + "'");
        }
        return value;
    }

    public int ticks(String key) {
        return (int) Math.round(num(key));
    }

    /** Throws with the path and field when the JSON is wrong. */
    public static AbilityDefinition parse(Reader reader, String source, String... requiredValues) {
        JsonObject root;
        try {
            JsonElement element = JsonParser.parseReader(reader);
            root = element.getAsJsonObject();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(source + ": not a JSON object", exception);
        }

        int version = intField(root, "schema_version", source);
        if (version != SCHEMA_VERSION) {
            throw new IllegalArgumentException(source + ": schema_version " + version + " not supported (want " + SCHEMA_VERSION + ")");
        }

        JsonObject valuesJson = root.has("values") && root.get("values").isJsonObject()
                ? root.getAsJsonObject("values") : null;
        if (valuesJson == null) {
            throw new IllegalArgumentException(source + ": missing object 'values'");
        }

        Map<String, Double> values = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : valuesJson.entrySet()) {
            try {
                values.put(entry.getKey(), entry.getValue().getAsDouble());
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException(source + ": value '" + entry.getKey() + "' is not a number", exception);
            }
        }

        for (String key : requiredValues) {
            if (!values.containsKey(key)) {
                throw new IllegalArgumentException(source + ": missing value '" + key + "'");
            }
        }

        int cooldown = intField(root, "cooldown_ticks", source);
        if (cooldown < 0) {
            throw new IllegalArgumentException(source + ": cooldown_ticks must be >= 0");
        }

        return new AbilityDefinition(
                version,
                stringField(root, "id", source),
                stringField(root, "faction", source),
                stringField(root, "style", source),
                intField(root, "form", source),
                cooldown,
                Collections.unmodifiableMap(values)
        );
    }

    /** Loads from the mod jar, e.g. {@code kimetsu-eternal-night/ability/water/surface_slash.json}. */
    public static AbilityDefinition load(String resourcePath, String... requiredValues) throws IOException {
        InputStream stream = AbilityDefinition.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IOException("Ability file not found: " + resourcePath);
        }
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return parse(reader, resourcePath, requiredValues);
        }
    }

    private static String stringField(JsonObject root, String name, String source) {
        if (!root.has(name) || !root.get(name).isJsonPrimitive()) {
            throw new IllegalArgumentException(source + ": missing text '" + name + "'");
        }
        return root.get(name).getAsString();
    }

    private static int intField(JsonObject root, String name, String source) {
        try {
            return root.get(name).getAsInt();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(source + ": missing number '" + name + "'", exception);
        }
    }
}
