package com.kimetsu.eternalnight.client.camera;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.breath.BreathData;
import com.kimetsu.eternalnight.camera.CameraMath;
import com.kimetsu.eternalnight.camera.SkillFrame;
import com.kimetsu.eternalnight.camera.SkillReach;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

/**
 * Camera frame for a cast clip: the hand-tuned table first, else computed from the
 * form's ability data (reach and ULT flag), else a gentle fallback.
 */
public final class SkillFrames {

    /** Any {@code skill.*} clip with nothing better. */
    public static final SkillFrame FALLBACK = SkillFrame.of(5.2F, 0.15F, 1.02F, 14, false);

    private static final Map<String, SkillFrame> AUTO = new HashMap<>();

    private SkillFrames() {
    }

    /** Frame for a clip, or null for clips that are not skills. */
    public static SkillFrame forClip(String clip) {
        if (clip == null || !clip.startsWith("skill.")) {
            return null;
        }
        SkillFrame tuned = SkillCameraProfiles.get(clip);
        if (tuned != null) {
            return tuned;
        }
        return AUTO.computeIfAbsent(clip, SkillFrames::compute);
    }

    private static SkillFrame compute(String clip) {
        String body = clip.substring("skill.".length());
        int cut = body.lastIndexOf('_');
        if (cut <= 0) {
            return FALLBACK;
        }
        String art = body.substring(0, cut);
        String tail = body.substring(cut + 1);
        boolean basic = tail.startsWith("b");
        int id;
        try {
            int n = Integer.parseInt(basic ? tail.substring(1) : tail);
            id = basic ? SkillIds.demonBasic(art, n) : SkillIds.forArt(n, art);
        } catch (NumberFormatException e) {
            return FALLBACK;
        }
        BreathData.Spec spec = id > 0 ? BreathData.get(id) : null;
        if (spec == null) {
            return FALLBACK;
        }
        float reach = SkillReach.of(spec.def().values());
        float fovDeg = Minecraft.getInstance().options.fov().get();
        float dist = CameraMath.distanceFor(reach, fovDeg,
                basic ? CameraMath.BASIC_MAX_DISTANCE : CameraMath.MAX_DISTANCE);
        float lift = Math.min(0.8F, 0.08F * Math.max(0, dist - CameraMath.BASE_DISTANCE));
        float fov = spec.ultimate() ? 1.05F : 1.02F;
        int hold = Math.max(CameraMath.OUT_TICKS + 2, spec.endTick());
        SkillFrame frame = SkillFrame.of(dist, basic ? 0 : lift, basic ? 1 : fov, hold, spec.ultimate() && !basic);
        return spec.ultimate() ? frame.punch(Math.max(2, spec.endTick() / 2F), -0.05F, 6) : frame;
    }
}
