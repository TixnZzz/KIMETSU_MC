package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.ability.SkillIds;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Hold pose of a hold-and-release breathing form (third person), run by
 * {@code PlayerAnimator} after the guard layer (step 3c).
 *
 * <p>While a form key is held the body freezes in that form's ready pose:
 * the form's own clip {@code skill.water_N} sampled at {@link #HOLD_AT}
 * (its wind-up), with slow breathing on top. On release the server plays the
 * clip; {@link #releaseOffset} starts it at {@link #RELEASE_AT} so it picks up
 * from the held pose instead of snapping back to guard first. Dead Calm holds
 * its still, upright blade and releases straight into the sweep.</p>
 */
public final class ChargeAnimLayer {

    /** Seconds into {@code skill.water_N} that is held (index = form). */
    static final float[] HOLD_AT = {0, 0.0F, 0.05F, 0.0F, 0.0F, 0.06F, 0.0F, 0.05F, 0.10F, 0.0F, 0.0F, 0.5F};
    /** Where the clip starts on release (Dead Calm skips its old 1 s stand: the hold replaced it). */
    static final float[] RELEASE_AT = {0, 0.0F, 0.05F, 0.0F, 0.0F, 0.06F, 0.0F, 0.05F, 0.10F, 0.0F, 0.0F, 0.95F};

    /** Thread and Flame clips ({@code skill.thread_N}, {@code skill.flame_N}): every one holds its wind-up at 0.1 s and releases from there. */
    static final float THREAD_HOLD_AT = 0.10F;

    static float holdAt(int form) {
        if (SkillIds.isThread(form) || SkillIds.isFlame(form) || SkillIds.isBreath(form)) {
            return THREAD_HOLD_AT;
        }
        return form > 0 && form < HOLD_AT.length ? HOLD_AT[form] : 0.0F;
    }

    static float releaseAt(int form) {
        if (SkillIds.isThread(form) || SkillIds.isFlame(form) || SkillIds.isBreath(form)) {
            return THREAD_HOLD_AT;
        }
        return form > 0 && form < RELEASE_AT.length ? RELEASE_AT[form] : 0.0F;
    }

    private static final float IN_FADE = 0.08F;
    private static final float OUT_FADE = 0.12F;
    /** A release clip may start up to this long after the key came up (packet latency). */
    private static final float RELEASE_WINDOW = 0.8F;

    private static final class Hold {
        int form;
        float since;
        boolean active;
        float endedAt = -10.0F;
        boolean clipStarted;
    }

    private static final Map<Integer, Hold> HOLDS = new HashMap<>();
    private static final Pose TMP = new Pose();

    private ChargeAnimLayer() {
    }

    /** Entity starts (or keeps) holding {@code form}. */
    public static void hold(Entity entity, int form) {
        Hold h = HOLDS.computeIfAbsent(entity.getId(), id -> new Hold());
        float now = entity.tickCount / 20.0F;
        if (!h.active || h.form != form) {
            h.since = now;
        }
        h.form = form;
        h.active = true;
        h.clipStarted = false;
    }

    /** The hold ended (released, cancelled, broken). */
    public static void stop(Entity entity) {
        Hold h = HOLDS.get(entity.getId());
        if (h != null && h.active) {
            h.active = false;
            h.endedAt = entity.tickCount / 20.0F;
        }
    }

    public static boolean holding(int entityId) {
        Hold h = HOLDS.get(entityId);
        return h != null && h.active;
    }

    public static void clear() {
        HOLDS.clear();
    }

    /**
     * {@code PlayerAnimator.play}: a clip starts on this entity. Returns how
     * many seconds into the clip to start (the held pose), and ends the hold.
     */
    public static float releaseOffset(Entity entity, String clip) {
        if (clip.startsWith("skill.")) {
            com.kimetsu.eternalnight.client.charge.ChargeClient.onCast(entity.getId());
        }
        Hold h = HOLDS.get(entity.getId());
        if (h == null || h.clipStarted || !clip.equals(SkillIds.clip(h.form))) {
            return 0.0F;
        }
        float now = entity.tickCount / 20.0F;
        if (!h.active && now - h.endedAt > RELEASE_WINDOW) {
            return 0.0F;
        }
        h.active = false;
        h.clipStarted = true;
        h.endedAt = now - OUT_FADE; // the clip takes over at once
        return releaseAt(h.form);
    }

    /** Called by {@code PlayerAnimator.apply} after the guard layer. */
    public static void apply(LivingEntity entity, AvatarRenderState state, float now, Pose pose) {
        Hold h = HOLDS.get(entity.getId());
        if (h == null || !SkillIds.isValid(h.form)) {
            return;
        }
        float weight;
        if (h.active) {
            weight = Mth.clamp((now - h.since) / IN_FADE, 0.0F, 1.0F);
        } else {
            // Released: keep the pose until the clip arrives (or fade out if it never does).
            float t = now - h.endedAt;
            if (h.clipStarted) {
                weight = 1.0F - Mth.clamp(t / OUT_FADE, 0.0F, 1.0F);
            } else if (t < RELEASE_WINDOW) {
                weight = 1.0F;
            } else {
                weight = 1.0F - Mth.clamp((t - RELEASE_WINDOW) / OUT_FADE, 0.0F, 1.0F);
            }
            if (weight <= 0.0F) {
                return;
            }
        }
        AnimClip clip = AnimLibrary.get(SkillIds.clip(h.form)).orElse(null);
        if (clip == null) {
            return;
        }
        TMP.clear();
        clip.sample(holdAt(h.form), TMP);

        // Breathing: slow rise and fall of the chest, the blade steady.
        float held = now - h.since;
        float breath = Mth.sin(held * 2.6F);
        if (TMP.keyed[Rig.TORSO]) {
            TMP.values[Rig.TORSO][0] += breath * 1.4F * Mth.DEG_TO_RAD;
        }
        if (TMP.keyed[Rig.ROOT]) {
            TMP.values[Rig.ROOT][4] += breath * 0.25F;
        }
        if (TMP.keyed[Rig.HEAD]) {
            TMP.values[Rig.HEAD][0] -= breath * 0.8F * Mth.DEG_TO_RAD;
        }

        boolean ground = entity.onGround();
        float still = ground ? 1.0F - Mth.clamp(state.walkAnimationSpeed * 1.6F, 0.0F, 1.0F) : 0.0F;
        pose.blendBone(TMP, Rig.RIGHT_ARM, weight);
        pose.blendBone(TMP, Rig.LEFT_ARM, weight);
        pose.blendBone(TMP, Rig.RIGHT_WRIST, weight);
        pose.blendBone(TMP, Rig.LEFT_WRIST, weight);
        pose.blendBone(TMP, Rig.TORSO, weight);
        pose.blendBone(TMP, Rig.HEAD, weight * 0.8F);
        // Legs and hips only while standing: a slow walk while holding keeps the walk.
        pose.blendBone(TMP, Rig.RIGHT_LEG, weight * still);
        pose.blendBone(TMP, Rig.LEFT_LEG, weight * still);
        pose.blendBone(TMP, Rig.ROOT, weight * still);
    }
}
