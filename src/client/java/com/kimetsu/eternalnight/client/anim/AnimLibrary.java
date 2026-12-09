package com.kimetsu.eternalnight.client.anim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every player animation clip, read straight from the Blockbench files in
 * {@code assets/kimetsu-eternal-night/rigs/player/}. Clip names are the
 * Blockbench animation names ({@code loco.walk}, {@code skill.water_7} ...).
 *
 * <p>Conversion from Blockbench (y up, right = +X, degrees) to model space
 * (y down, right = -x, radians) happens here and nowhere else:
 * rotation (x, y, z) to (-x, -y, z), position (x, y, z) to (-x, -y, z).</p>
 */
public final class AnimLibrary {

    /** The Blockbench sources, one per animation group. */
    public static final List<String> FILES = List.of(
            "rigs/player/locomotion.bbmodel",
            "rigs/player/combat.bbmodel",
            "rigs/player/water.bbmodel",
            "rigs/player/misc.bbmodel",
            "rigs/player/guard.bbmodel",
            "rigs/player/thread.bbmodel",
            "rigs/player/flame.bbmodel",
            "rigs/player/breath.bbmodel",
            "rigs/player/bda.bbmodel",
            "rigs/player/scroll.bbmodel",
            "rigs/player/sheath.bbmodel",
            "rigs/player/dash.bbmodel");

    private static Map<String, AnimClip> clips;

    private AnimLibrary() {
    }

    public static Optional<AnimClip> get(String name) {
        if (clips == null) {
            reload();
        }
        return Optional.ofNullable(clips.get(name));
    }

    public static List<String> names() {
        if (clips == null) {
            reload();
        }
        List<String> list = new ArrayList<>(clips.keySet());
        list.sort(String::compareTo);
        return list;
    }

    /** Reads every file again (dev command {@code /kanim reload}). */
    public static void reload() {
        Map<String, AnimClip> loaded = new HashMap<>();
        for (String file : FILES) {
            ResourceLocation id = KIMETSUETERNALNIGHT.id(file);
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                KIMETSUETERNALNIGHT.LOGGER.warn("[anim] missing {}", id);
                continue;
            }
            try (Reader reader = resource.get().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                for (AnimClip clip : parse(root, file)) {
                    loaded.put(clip.name, clip);
                }
            } catch (Exception exception) {
                KIMETSUETERNALNIGHT.LOGGER.error("[anim] cannot read {}", id, exception);
            }
        }
        clips = loaded;
        KIMETSUETERNALNIGHT.LOGGER.info("[anim] {} player clips loaded", loaded.size());
    }

    static List<AnimClip> parse(JsonObject root, String source) {
        List<AnimClip> out = new ArrayList<>();
        if (!root.has("animations")) {
            return out;
        }
        for (JsonElement element : root.getAsJsonArray("animations")) {
            JsonObject anim = element.getAsJsonObject();
            String name = anim.get("name").getAsString();
            String loop = anim.has("loop") ? anim.get("loop").getAsString() : "once";
            AnimClip clip = new AnimClip(name, anim.get("length").getAsFloat(), "loop".equals(loop));
            JsonObject animators = anim.has("animators") ? anim.getAsJsonObject("animators") : new JsonObject();
            for (Map.Entry<String, JsonElement> entry : animators.entrySet()) {
                JsonObject animator = entry.getValue().getAsJsonObject();
                int slot = Rig.slot(animator.get("name").getAsString());
                if (slot < 0) {
                    continue; // not a player bone (anchors, effects ...)
                }
                List<AnimClip.Key> rot = new ArrayList<>();
                List<AnimClip.Key> pos = new ArrayList<>();
                for (JsonElement k : animator.getAsJsonArray("keyframes")) {
                    JsonObject key = k.getAsJsonObject();
                    String channel = key.get("channel").getAsString();
                    if (!channel.equals("rotation") && !channel.equals("position")) {
                        continue;
                    }
                    JsonObject point = key.getAsJsonArray("data_points").get(0).getAsJsonObject();
                    float x = number(point, "x", name, source);
                    float y = number(point, "y", name, source);
                    float z = number(point, "z", name, source);
                    float time = key.get("time").getAsFloat();
                    AnimClip.Interp interp = interp(key);
                    if (channel.equals("rotation")) {
                        rot.add(new AnimClip.Key(time, -x * Mth.DEG_TO_RAD, -y * Mth.DEG_TO_RAD, z * Mth.DEG_TO_RAD, interp));
                    } else {
                        pos.add(new AnimClip.Key(time, -x, -y, z, interp));
                    }
                }
                if (!rot.isEmpty()) {
                    clip.rotation[slot] = channel(rot);
                }
                if (!pos.isEmpty()) {
                    clip.position[slot] = channel(pos);
                }
            }
            out.add(clip);
        }
        return out;
    }

    private static AnimClip.Channel channel(List<AnimClip.Key> keys) {
        keys.sort((a, b) -> Float.compare(a.time(), b.time()));
        return new AnimClip.Channel(keys.toArray(new AnimClip.Key[0]));
    }

    private static AnimClip.Interp interp(JsonObject key) {
        String value = key.has("interpolation") ? key.get("interpolation").getAsString() : "linear";
        return switch (value) {
            case "catmullrom" -> AnimClip.Interp.CATMULLROM;
            case "step" -> AnimClip.Interp.STEP;
            default -> AnimClip.Interp.LINEAR; // bezier is read as linear
        };
    }

    private static float number(JsonObject point, String axis, String anim, String source) {
        JsonElement value = point.get(axis);
        if (value == null) {
            return 0.0F;
        }
        try {
            return Float.parseFloat(value.getAsString().trim());
        } catch (NumberFormatException exception) {
            KIMETSUETERNALNIGHT.LOGGER.warn("[anim] {} in {}: '{}' is not a number (Molang is not supported), using 0",
                    anim, source, value.getAsString());
            return 0.0F;
        }
    }
}
