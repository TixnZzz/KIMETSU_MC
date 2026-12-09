package com.kimetsu.eternalnight.client.guard;

import com.kimetsu.eternalnight.client.anim.AnimClip;
import com.kimetsu.eternalnight.client.anim.AnimLibrary;
import com.kimetsu.eternalnight.client.anim.Pose;
import com.kimetsu.eternalnight.client.anim.Rig;
import com.kimetsu.eternalnight.guard.GuardFxPayload;
import com.kimetsu.eternalnight.guard.GuardStatePayload;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Guard pose layer, run by {@code PlayerAnimator} after the action layer
 * (step 3b). Clips (rigs/player/guard.bbmodel):
 * {@code guard.<sword|fist>_in / _hold / _out / _hit / _perfect}.
 *
 * <p>In: the entry clip plays while the weight snaps up in {@link #IN_FADE}.
 * Hold loops. A blocked hit plays {@code _hit}, a perfect block
 * {@code _perfect}; both start and end on the hold pose. Out: the release
 * clip plays while the weight eases to zero, so it lands on whatever pose is
 * underneath (sword stance or idle) without a pop.</p>
 */
public final class GuardAnimLayer {

    static final float IN_FADE = 0.06F;

    static final class Guard {
        int stance;
        float since = -10.0F;
        int prevStance;
        float offSince = -10.0F;
        int hitKind = -1;
        float hitAt = -10.0F;
    }

    private static final Map<Integer, Guard> GUARDS = new HashMap<>();
    private static final Pose TMP = new Pose();
    private static final Pose HIT = new Pose();

    private GuardAnimLayer() {
    }

    static Guard guard(int entityId) {
        return GUARDS.computeIfAbsent(entityId, id -> new Guard());
    }

    public static int stance(int entityId) {
        Guard g = GUARDS.get(entityId);
        return g == null ? GuardStatePayload.NONE : g.stance;
    }

    static void setStance(Entity entity, int stance) {
        Guard g = guard(entity.getId());
        if (g.stance == stance) {
            return;
        }
        float now = entity.tickCount / 20.0F;
        if (stance != GuardStatePayload.NONE) {
            // Sword <-> fist while guarding: skip the entry, straight to the new hold.
            g.since = g.stance == GuardStatePayload.NONE ? now : now - 1.0F;
        } else {
            g.prevStance = g.stance;
            g.offSince = now;
        }
        g.stance = stance;
    }

    static void onHit(Entity entity, int kind) {
        Guard g = guard(entity.getId());
        g.hitKind = kind;
        g.hitAt = entity.tickCount / 20.0F;
    }

    /** Seconds since the last blocked hit and its kind, for first person. */
    static float sinceHit(int entityId, float now) {
        Guard g = GUARDS.get(entityId);
        return g == null || g.hitKind < 0 ? 99.0F : now - g.hitAt;
    }

    static int lastHitKind(int entityId) {
        Guard g = GUARDS.get(entityId);
        return g == null ? -1 : g.hitKind;
    }

    /** Guard weight 0..1 (in fade, out ease), for first person. */
    static float weight(int entityId, float now) {
        Guard g = GUARDS.get(entityId);
        if (g == null) {
            return 0.0F;
        }
        if (g.stance != GuardStatePayload.NONE) {
            return Mth.clamp((now - g.since) / 0.1F, 0.0F, 1.0F);
        }
        float t = (now - g.offSince) / 0.18F;
        return t >= 1.0F ? 0.0F : 1.0F - smooth(t);
    }

    /** Stance shown in first person: the current one, or the one being released. */
    static int shownStance(int entityId) {
        Guard g = GUARDS.get(entityId);
        if (g == null) {
            return GuardStatePayload.NONE;
        }
        return g.stance != GuardStatePayload.NONE ? g.stance : g.prevStance;
    }

    public static void forget(int entityId) {
        GUARDS.remove(entityId);
    }

    public static void clear() {
        GUARDS.clear();
    }

    /**
     * Poses the guard on top of base + stance + action. Called by
     * {@code PlayerAnimator.apply} before the left-hand mirror.
     */
    public static void apply(LivingEntity entity, AvatarRenderState state, float now, Pose pose) {
        Guard g = GUARDS.get(entity.getId());
        if (g == null) {
            return;
        }
        float weight;
        TMP.clear();
        if (g.stance != GuardStatePayload.NONE) {
            String key = prefix(g.stance);
            float t = now - g.since;
            AnimClip in = AnimLibrary.get(key + "_in").orElse(null);
            AnimClip hold = AnimLibrary.get(key + "_hold").orElse(null);
            if (in != null && t < in.length) {
                in.sample(Math.max(0.0F, t), TMP);
            } else if (hold != null) {
                hold.sample(t - (in == null ? 0.0F : in.length), TMP);
            } else {
                return;
            }
            weight = Mth.clamp(t / IN_FADE, 0.0F, 1.0F);
            hitReact(g, key, now);
        } else if (g.prevStance != GuardStatePayload.NONE) {
            AnimClip out = AnimLibrary.get(prefix(g.prevStance) + "_out").orElse(null);
            float t = now - g.offSince;
            if (out == null || t >= out.length || t < 0.0F) {
                g.prevStance = GuardStatePayload.NONE;
                return;
            }
            out.sample(t, TMP);
            weight = 1.0F - smooth(t / out.length);
        } else {
            return;
        }

        boolean ground = entity.onGround();
        float still = ground ? 1.0F - Mth.clamp(state.walkAnimationSpeed * 1.6F, 0.0F, 1.0F) : 0.0F;
        pose.blendBone(TMP, Rig.RIGHT_ARM, weight);
        pose.blendBone(TMP, Rig.LEFT_ARM, weight);
        pose.blendBone(TMP, Rig.RIGHT_WRIST, weight);
        pose.blendBone(TMP, Rig.LEFT_WRIST, weight);
        pose.blendBone(TMP, Rig.TORSO, weight);
        pose.blendBone(TMP, Rig.HEAD, weight * 0.8F);
        // Feet and hips only when standing: walking while guarding keeps the walk.
        pose.blendBone(TMP, Rig.RIGHT_LEG, weight * still);
        pose.blendBone(TMP, Rig.LEFT_LEG, weight * still);
        pose.blendBone(TMP, Rig.ROOT, weight * still);
    }

    /** Hit-react clips start and end on the hold pose, so they blend in at full weight. */
    private static void hitReact(Guard g, String key, float now) {
        if (g.hitKind < 0) {
            return;
        }
        boolean perfect = g.hitKind == GuardFxPayload.PERFECT;
        AnimClip clip = AnimLibrary.get(key + (perfect ? "_perfect" : "_hit")).orElse(null);
        float t = now - g.hitAt;
        if (clip == null || t < 0.0F || t >= clip.length) {
            return;
        }
        HIT.clear();
        clip.sample(t, HIT);
        float w = Mth.clamp(t / 0.03F, 0.0F, 1.0F);
        TMP.blendFrom(HIT, w);
    }

    private static String prefix(int stance) {
        return stance == GuardStatePayload.SWORD ? "guard.sword" : "guard.fist";
    }

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
