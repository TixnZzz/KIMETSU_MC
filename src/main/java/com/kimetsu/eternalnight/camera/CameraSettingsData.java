package com.kimetsu.eternalnight.camera;

import java.util.Locale;
import java.util.Properties;

/**
 * Player camera settings, kept apart from storage so a future settings screen
 * or launcher can read and write the same model.
 *
 * @param rigEnabled cinematic normal third-person camera (off = vanilla framing)
 * @param skillZoom  strength of skill pull-out, FOV and lift (0..1)
 * @param shake      camera shake strength (0..1)
 * @param vfxFade    fade effects and the player model close to the camera
 * @param ultShift   ULT side shift
 * @param crosshair  third-person crosshair on the real aim point
 */
public record CameraSettingsData(boolean rigEnabled, float skillZoom, float shake, boolean vfxFade,
                                 boolean ultShift, boolean crosshair) {

    public static final CameraSettingsData DEFAULTS = new CameraSettingsData(true, 1, 1, true, true, true);

    public CameraSettingsData {
        skillZoom = clamp01(skillZoom);
        shake = clamp01(shake);
    }

    public static CameraSettingsData parse(Properties p) {
        float zoom = DEFAULTS.skillZoom;
        // Old file: skill_camera=off|low|full
        String old = p.getProperty("skill_camera");
        if (old != null) {
            zoom = switch (old.trim().toLowerCase(Locale.ROOT)) {
                case "off" -> 0;
                case "low" -> 0.5F;
                default -> 1;
            };
        }
        return new CameraSettingsData(
                bool(p, "rig", DEFAULTS.rigEnabled),
                num(p, "skill_zoom", zoom),
                num(p, "shake", DEFAULTS.shake),
                bool(p, "vfx_fade", DEFAULTS.vfxFade),
                bool(p, "ult_shift", DEFAULTS.ultShift),
                bool(p, "crosshair", DEFAULTS.crosshair));
    }

    public Properties write() {
        Properties p = new Properties();
        p.setProperty("rig", Boolean.toString(rigEnabled));
        p.setProperty("skill_zoom", Float.toString(skillZoom));
        p.setProperty("shake", Float.toString(shake));
        p.setProperty("vfx_fade", Boolean.toString(vfxFade));
        p.setProperty("ult_shift", Boolean.toString(ultShift));
        p.setProperty("crosshair", Boolean.toString(crosshair));
        return p;
    }

    public CameraSettingsData withRig(boolean v) {
        return new CameraSettingsData(v, skillZoom, shake, vfxFade, ultShift, crosshair);
    }

    public CameraSettingsData withSkillZoom(float v) {
        return new CameraSettingsData(rigEnabled, v, shake, vfxFade, ultShift, crosshair);
    }

    public CameraSettingsData withShake(float v) {
        return new CameraSettingsData(rigEnabled, skillZoom, v, vfxFade, ultShift, crosshair);
    }

    public CameraSettingsData withVfxFade(boolean v) {
        return new CameraSettingsData(rigEnabled, skillZoom, shake, v, ultShift, crosshair);
    }

    public CameraSettingsData withUltShift(boolean v) {
        return new CameraSettingsData(rigEnabled, skillZoom, shake, vfxFade, v, crosshair);
    }

    public CameraSettingsData withCrosshair(boolean v) {
        return new CameraSettingsData(rigEnabled, skillZoom, shake, vfxFade, ultShift, v);
    }

    private static boolean bool(Properties p, String key, boolean fallback) {
        String v = p.getProperty(key);
        if (v == null) {
            return fallback;
        }
        v = v.trim().toLowerCase(Locale.ROOT);
        return v.equals("true") || v.equals("on") || (!v.equals("false") && !v.equals("off") && fallback);
    }

    private static float num(Properties p, String key, float fallback) {
        String v = p.getProperty(key);
        if (v == null) {
            return fallback;
        }
        try {
            float f = Float.parseFloat(v.trim());
            return Float.isNaN(f) ? fallback : f;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float clamp01(float v) {
        return Float.isNaN(v) ? 1 : Math.max(0, Math.min(1, v));
    }
}
