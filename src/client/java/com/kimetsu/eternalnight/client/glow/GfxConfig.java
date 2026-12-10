package com.kimetsu.eternalnight.client.glow;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Graphics quality for all in-mod effects (glow, skill lights, screen fx, shadows).
 * Saved in config/kimetsu-graphics.json as {"quality":"LOW"}. Every pass must check
 * {@link #active()} first: it is false while an Iris shaderpack is on.
 */
public final class GfxConfig {

    public enum Quality { LOW, MID, HIGH }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kimetsu-graphics.json");
    private static Quality quality = Quality.LOW;
    private static boolean loaded;

    private GfxConfig() {}

    public static Quality quality() {
        if (!loaded) load();
        return quality;
    }

    public static void setQuality(Quality q) {
        quality = q;
        loaded = true;
        try {
            JsonObject o = new JsonObject();
            o.addProperty("quality", q.name());
            Files.writeString(FILE, new Gson().toJson(o));
        } catch (Exception ignored) {
            // config dir not writable: keep the value for this session
        }
    }

    /** False while an Iris shaderpack is in use; then all in-mod passes skip. */
    public static boolean active() {
        return !irisShaderOn();
    }

    private static void load() {
        loaded = true;
        try {
            if (Files.exists(FILE)) {
                JsonObject o = new Gson().fromJson(Files.readString(FILE), JsonObject.class);
                quality = Quality.valueOf(o.get("quality").getAsString().toUpperCase(java.util.Locale.ROOT));
            }
        } catch (Exception ignored) {
            quality = Quality.LOW; // broken file: default
        }
    }

    private static boolean irisChecked, irisPresent;
    private static java.lang.reflect.Method irisInUse;
    private static Object irisApi;

    private static boolean irisShaderOn() {
        if (!irisChecked) {
            irisChecked = true;
            irisPresent = FabricLoader.getInstance().isModLoaded("iris");
            if (irisPresent) {
                try {
                    // Iris public API through reflection so Iris stays optional.
                    Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    irisApi = api.getMethod("getInstance").invoke(null);
                    irisInUse = api.getMethod("isShaderPackInUse");
                } catch (Exception e) {
                    irisPresent = false;
                }
            }
        }
        if (!irisPresent) return false;
        try {
            return (Boolean) irisInUse.invoke(irisApi);
        } catch (Exception e) {
            return false;
        }
    }
}
