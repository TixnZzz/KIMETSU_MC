package com.kimetsu.eternalnight.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * SFX mix numbers (docs/audio/SOUND_STYLE_GUIDE.md). Defaults ship in the jar at
 * {@value #RESOURCE}; a copy is written to {@code config/kimetsu-eternal-night/sfx.json}
 * on first use and any number there wins. The file is re-read when it changes, so the
 * mix can be tuned while the game runs. No Minecraft types: unit tested.
 *
 * <p>Final volume = {@code master * categories[<category>] * events[<event>].volume * call volume}.
 * Event keys are the sound path without {@code sfx/}, e.g. {@code sword/hit}; the
 * category is the part before the slash.</p>
 */
public final class SfxConfig {

    public static final String RESOURCE = "kimetsu-eternal-night/audio/sfx.json";
    public static final int SCHEMA_VERSION = 1;

    private final double master;
    private final double pitchVariation;
    private final boolean replaceVanillaSwordSounds;
    private final int chargeTicks;
    private final Map<String, Double> categories;
    private final Map<String, double[]> events;

    private SfxConfig(double master, double pitchVariation, boolean replaceVanillaSwordSounds, int chargeTicks,
                      Map<String, Double> categories, Map<String, double[]> events) {
        this.master = master;
        this.pitchVariation = pitchVariation;
        this.replaceVanillaSwordSounds = replaceVanillaSwordSounds;
        this.chargeTicks = chargeTicks;
        this.categories = categories;
        this.events = events;
    }

    // ------------------------------------------------------------------ queries

    /** Volume factor for an event key like {@code water/form_3}; 0 = muted. */
    public double volume(String event) {
        int slash = event.indexOf('/');
        String category = slash < 0 ? event : event.substring(0, slash);
        double[] e = events.get(event);
        return master * categories.getOrDefault(category, 1.0D) * (e == null ? 1.0D : e[0]);
    }

    /** Pitch factor for an event (before random variation). */
    public double pitch(String event) {
        double[] e = events.get(event);
        return e == null ? 1.0D : e[1];
    }

    /** Random pitch spread, e.g. 0.06 = +-6 %. */
    public double pitchVariation() {
        return pitchVariation;
    }

    /** Swap vanilla attack sounds for KIMETSU ones while a Nichirin blade is held. */
    public boolean replaceVanillaSwordSounds() {
        return replaceVanillaSwordSounds;
    }

    /** UI ticks while the charge bar fills (before the "full" cue). 0 = off. */
    public int chargeTicks() {
        return chargeTicks;
    }

    public double master() {
        return master;
    }

    public Map<String, Double> categories() {
        return Collections.unmodifiableMap(categories);
    }

    // ------------------------------------------------------------------ parse

    /** Defaults plus an optional override (null = none). Throws with the source on bad JSON. */
    public static SfxConfig parse(Reader defaults, Reader override, String source) {
        JsonObject base = object(defaults, RESOURCE);
        JsonObject over = override == null ? new JsonObject() : object(override, source);
        int version = base.has("schema_version") ? base.get("schema_version").getAsInt() : -1;
        if (version != SCHEMA_VERSION) {
            throw new IllegalArgumentException(RESOURCE + ": schema_version " + version + " not supported");
        }
        double master = clamp(num(over, base, "master", 1.0D), 0.0D, 4.0D);
        double variation = clamp(num(over, base, "pitch_variation", 0.06D), 0.0D, 0.5D);
        boolean replace = num(over, base, "replace_vanilla_sword_sounds", 1.0D) != 0.0D;
        int ticks = (int) clamp(num(over, base, "ui_charge_ticks", 3.0D), 0.0D, 10.0D);

        Map<String, Double> categories = new HashMap<>();
        for (JsonObject src : new JsonObject[]{base, over}) {
            if (src.has("categories") && src.get("categories").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : src.getAsJsonObject("categories").entrySet()) {
                    categories.put(entry.getKey(), clamp(asDouble(entry.getValue(), source, entry.getKey()), 0.0D, 4.0D));
                }
            }
        }

        Map<String, double[]> events = new HashMap<>();
        for (JsonObject src : new JsonObject[]{base, over}) {
            if (src.has("events") && src.get("events").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : src.getAsJsonObject("events").entrySet()) {
                    double[] old = events.getOrDefault(entry.getKey(), new double[]{1.0D, 1.0D});
                    double[] now = old.clone();
                    JsonElement value = entry.getValue();
                    if (value.isJsonPrimitive()) {
                        now[0] = asDouble(value, source, entry.getKey());
                    } else if (value.isJsonObject()) {
                        JsonObject o = value.getAsJsonObject();
                        if (o.has("volume")) {
                            now[0] = asDouble(o.get("volume"), source, entry.getKey() + ".volume");
                        }
                        if (o.has("pitch")) {
                            now[1] = asDouble(o.get("pitch"), source, entry.getKey() + ".pitch");
                        }
                    }
                    now[0] = clamp(now[0], 0.0D, 4.0D);
                    now[1] = clamp(now[1], 0.5D, 2.0D);
                    events.put(entry.getKey(), now);
                }
            }
        }
        return new SfxConfig(master, variation, replace, ticks, categories, events);
    }

    private static JsonObject object(Reader reader, String source) {
        try {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(source + ": not a JSON object", exception);
        }
    }

    private static double num(JsonObject over, JsonObject base, String key, double fallback) {
        JsonObject src = over.has(key) ? over : base.has(key) ? base : null;
        if (src == null) {
            return fallback;
        }
        JsonElement e = src.get(key);
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            return e.getAsBoolean() ? 1.0D : 0.0D;
        }
        return asDouble(e, "sfx.json", key);
    }

    private static double asDouble(JsonElement element, String source, String key) {
        try {
            return element.getAsDouble();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(source + ": '" + key + "' is not a number", exception);
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return Double.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }

    // ------------------------------------------------------------------ live file

    private static SfxConfig loaded;
    private static Path file;
    private static long fileStamp = Long.MIN_VALUE;
    private static long nextCheck;

    /** Current config. Re-reads the override file at most every 2 s when it changed. */
    public static synchronized SfxConfig get() {
        long now = System.currentTimeMillis();
        if (loaded != null && now < nextCheck) {
            return loaded;
        }
        nextCheck = now + 2000L;
        if (file == null) {
            file = configDir().resolve("kimetsu-eternal-night").resolve("sfx.json");
        }
        long stamp;
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                try (InputStream in = defaults()) {
                    Files.copy(in, file);
                }
            }
            stamp = Files.getLastModifiedTime(file).toMillis();
        } catch (IOException | RuntimeException exception) {
            stamp = -1L;
        }
        if (loaded != null && stamp == fileStamp) {
            return loaded;
        }
        fileStamp = stamp;
        try (Reader base = new InputStreamReader(defaults(), StandardCharsets.UTF_8)) {
            if (stamp >= 0) {
                try (Reader over = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    loaded = parse(base, over, file.toString());
                }
            } else {
                loaded = parse(base, null, RESOURCE);
            }
        } catch (IOException | RuntimeException exception) {
            com.kimetsu.eternalnight.KIMETSUETERNALNIGHT.LOGGER.warn("[sfx] bad {}: {} (using defaults)", file, exception.getMessage());
            if (loaded == null) {
                try (Reader base = new InputStreamReader(defaults(), StandardCharsets.UTF_8)) {
                    loaded = parse(base, null, RESOURCE);
                } catch (IOException io) {
                    throw new IllegalStateException("Cannot load " + RESOURCE, io);
                }
            }
        }
        return loaded;
    }

    private static InputStream defaults() throws IOException {
        InputStream in = SfxConfig.class.getClassLoader().getResourceAsStream(RESOURCE);
        if (in == null) {
            throw new IOException("missing " + RESOURCE);
        }
        return in;
    }

    private static Path configDir() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
    }
}
