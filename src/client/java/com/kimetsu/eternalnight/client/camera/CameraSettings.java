package com.kimetsu.eternalnight.client.camera;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Player setting for the skill camera: off, low (half) or full.
 * Saved in {@code config/kimetsu-camera.properties}; changed with {@code /kcamera}.
 */
public final class CameraSettings {

    public enum Mode {
        OFF(0F), LOW(0.5F), FULL(1F);

        final float strength;

        Mode(float strength) {
            this.strength = strength;
        }
    }

    private static Mode mode = Mode.FULL;

    private CameraSettings() {
    }

    public static float strength() {
        return mode.strength;
    }

    public static Mode mode() {
        return mode;
    }

    public static void set(Mode next) {
        mode = next;
        if (next == Mode.OFF) {
            SkillCamera.stop();
        }
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("kimetsu-camera.properties");
    }

    static void load() {
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        Properties props = new Properties();
        try (Reader in = Files.newBufferedReader(file)) {
            props.load(in);
            mode = Mode.valueOf(props.getProperty("skill_camera", "full").trim().toUpperCase(Locale.ROOT));
        } catch (IOException | IllegalArgumentException e) {
            mode = Mode.FULL;
        }
    }

    private static void save() {
        Properties props = new Properties();
        props.setProperty("skill_camera", mode.name().toLowerCase(Locale.ROOT));
        try (Writer out = Files.newBufferedWriter(file())) {
            props.store(out, "KIMETSU skill camera: off | low | full");
        } catch (IOException ignored) {
            // Setting still applies for this session.
        }
    }
}
