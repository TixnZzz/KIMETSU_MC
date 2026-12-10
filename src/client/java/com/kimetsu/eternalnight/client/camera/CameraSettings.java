package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.camera.CameraSettingsData;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Holds the player's {@link CameraSettingsData}, saved in {@code config/kimetsu-camera.properties}.
 * Changed with {@code /kcamera}; a settings screen can call {@link #set} later.
 */
public final class CameraSettings {

    private static CameraSettingsData data = CameraSettingsData.DEFAULTS;

    private CameraSettings() {
    }

    public static CameraSettingsData get() {
        return data;
    }

    public static void set(CameraSettingsData next) {
        data = next;
        if (next.skillZoom() <= 0) {
            SkillCamera.stop();
        }
        save();
    }

    public static boolean rig() {
        return data.rigEnabled();
    }

    public static float skillZoom() {
        return data.skillZoom();
    }

    public static float shake() {
        return data.shake();
    }

    public static boolean vfxFade() {
        return data.vfxFade();
    }

    public static boolean ultShift() {
        return data.ultShift();
    }

    /** Over-the-shoulder side offset in blocks (+ right), 0 when the rig is off. */
    public static float shoulder() {
        return data.rigEnabled() ? data.shoulder() : 0;
    }

    public static boolean crosshair() {
        return data.crosshair();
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
            data = CameraSettingsData.parse(props);
        } catch (IOException | IllegalArgumentException e) {
            data = CameraSettingsData.DEFAULTS;
        }
    }

    private static void save() {
        try (Writer out = Files.newBufferedWriter(file())) {
            data.write().store(out, "KIMETSU camera (see /kcamera)");
        } catch (IOException ignored) {
            // Setting still applies for this session.
        }
    }
}
