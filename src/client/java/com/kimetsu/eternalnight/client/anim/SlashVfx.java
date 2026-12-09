package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.item.KIMETSUItems;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.WaterRibbonRenderer;
import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Small breathing trail on the normal sword combo ({@code combat.slash_1..3}).
 *
 * <p>Client only and purely visual: every client sees every player's swing
 * (the combo runs from {@code swinging}), so each draws the trail itself.
 * The trail follows the real blade: while the cut's strike runs, the held
 * item layer reports where a point near the tip is each frame
 * ({@link #sample}), and when the strike ends those points become one thin
 * Water Breathing stroke. When the body is not drawn a body-frame arc of
 * the same cut stands in. The local player in first person gets a stroke in
 * the view frame instead, started with the strike, that sweeps the way
 * {@link FirstPersonSlash} moves the hand.</p>
 *
 * <p>Breath check: anyone with a sword gets a trail. Its element comes from
 * {@link #styleOf}: Flame Breathing draws the flame ribbon, Water Breathing the
 * water one, no breath a plain white cut. A future breath adds its element there.</p>
 */
public final class SlashVfx {

    /** Stroke width in blocks: thin, a fraction of a form's 1.2 to 2.5. */
    private static final float WIDTH = 0.34F;
    /** Life in ticks: short, the stroke is drawn after the blade already passed. */
    private static final int LIFETIME = 6;
    private static final int ARC_POINTS = 9;
    /** Recorded points closer than this are skipped. */
    private static final double MIN_STEP = 0.06D;

    /**
     * First person: the stroke runs on {@link FirstPersonSlash#arc}, on the
     * blade about 1.7 blocks from the eye (drawn as a close stroke so the
     * renderer's camera fade lets it show); the blade is aimed along the same path.
     */
    private static final float FP_WIDTH = 0.24F;
    private static final int FP_LIFETIME = 6;
    private static final int FP_POINTS = 12;

    /** Strike window of each cut in ms from the clip start: from the wind-up's end to the follow-through. */
    private static final int[][] WINDOW = {{100, 220}, {90, 210}, {170, 290}};

    private static final Map<Integer, Rec> RECORDING = new HashMap<>();

    private static final class Rec {
        final Player player;
        final int step;
        final long start = Util.getMillis();
        final List<Vec3> points = new ArrayList<>();
        /** Local player in first person: the stroke is drawn in the view at the strike's start. */
        boolean firstPerson;
        /** Ribbon style: Water or Flame Breathing body (element in the high bits). */
        int style = WaterRibbonRenderer.STYLE_BODY;

        Rec(Player player, int step) {
            this.player = player;
            this.step = step;
        }
    }

    private SlashVfx() {
    }

    /** Called when the combo plays {@code combat.slash_<step>} on a player. */
    static void queue(Player player, int step) {
        if (step < 1 || step > WINDOW.length) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean self = player == mc.player;
        if (self) {
            FirstPersonSlash.start(step);
        }
        if (!hasWaterBreath(player)) {
            return;
        }
        Rec rec = new Rec(player, step);
        rec.style = styleOf(player);
        rec.firstPerson = self && mc.options.getCameraType().isFirstPerson();
        Rec old = RECORDING.put(player.getId(), rec);
        if (old != null && !old.firstPerson) {
            emit(old);
        }
    }

    /**
     * The held sword of entity {@code id} was drawn with a point near its tip
     * at this world position. Only kept while that entity's cut is in its strike.
     */
    public static void sample(int id, double x, double y, double z) {
        Rec rec = RECORDING.get(id);
        if (rec == null) {
            return;
        }
        long t = Util.getMillis() - rec.start;
        int[] w = WINDOW[rec.step - 1];
        if (t < w[0] || t > w[1]) {
            return;
        }
        Vec3 p = new Vec3(x, y, z);
        if (rec.points.isEmpty() || rec.points.get(rec.points.size() - 1).distanceToSqr(p) > MIN_STEP * MIN_STEP) {
            rec.points.add(p);
        }
    }

    public static boolean recording(int id) {
        return RECORDING.containsKey(id);
    }

    static void tick(Minecraft client) {
        if (client.level == null) {
            RECORDING.clear();
            return;
        }
        long now = Util.getMillis();
        for (Iterator<Rec> it = RECORDING.values().iterator(); it.hasNext(); ) {
            Rec rec = it.next();
            if (rec.player.isRemoved() || rec.player.level() != client.level) {
                it.remove();
            } else if (rec.firstPerson) {
                // Start with the strike (ticks are 50 ms, so up to one tick early) so the
                // stroke's head races out while the hand cuts.
                if (now - rec.start >= WINDOW[rec.step - 1][0] - 25) {
                    it.remove();
                    WaterRibbonRenderer.addClose(new WaterRibbonPayload(viewArc(rec.player, rec.step), FP_WIDTH, FP_LIFETIME,
                            rec.style));
                }
            } else if (now - rec.start > WINDOW[rec.step - 1][1] + 20) {
                it.remove();
                emit(rec);
            }
        }
    }

    private static void emit(Rec rec) {
        float[] points = rec.points.size() >= 3 ? fromSamples(rec.points) : arc(rec.player, rec.step);
        WaterRibbonRenderer.add(new WaterRibbonPayload(points, WIDTH, LIFETIME, rec.style));
    }

    /**
     * Which breath draws the trail. Local player: the learned art (no art = plain
     * white cut). Other players (their art is not synced to us): guessed from the
     * blade, Flame or Water Nichirin; any other blade gets the plain white cut.
     */
    static int styleOf(Player player) {
        String art;
        if (player == Minecraft.getInstance().player) {
            art = ClientSkillMode.art();
        } else if (player.getMainHandItem().is(KIMETSUItems.NICHIRIN_SWORD_FLAME)) {
            art = SkillArts.FLAME;
        } else if (player.getMainHandItem().is(KIMETSUItems.NICHIRIN_SWORD_WATER)) {
            art = SkillArts.WATER;
        } else {
            art = SkillArts.NONE;
        }
        return styleForArt(art);
    }

    /** Ribbon style of the sword trail for a breath art; anything but Water or Flame is the plain white cut. */
    static int styleForArt(String art) {
        if (SkillArts.FLAME.equals(art)) {
            return FlameVfx.STYLE_BODY;
        }
        if (SkillArts.WATER.equals(art)) {
            return WaterRibbonRenderer.STYLE_BODY;
        }
        com.kimetsu.eternalnight.ability.breath.BreathElement el =
                com.kimetsu.eternalnight.ability.breath.BreathElement.ofArt(art);
        if (el != null) {
            return com.kimetsu.eternalnight.combat.ElementVfx.style(el, WaterRibbonRenderer.STYLE_BODY);
        }
        return WaterRibbonRenderer.STYLE_PLAIN_BODY;
    }

    private static boolean hasWaterBreath(Player player) {
        if (player == Minecraft.getInstance().player) {
            return ClientSkillMode.isHoldingSword(player);
        }
        return !player.getMainHandItem().isEmpty() && player.getMainHandItem().is(AbilityHandler.SWORDS);
    }

    /** Recorded blade path, evenly thinned to the payload's point limit. */
    private static float[] fromSamples(List<Vec3> samples) {
        int n = Math.min(samples.size(), WaterRibbonPayload.MAX_POINTS);
        float[] out = new float[n * 3];
        for (int i = 0; i < n; i++) {
            Vec3 p = samples.get(Math.round(i * (samples.size() - 1) / (float) (n - 1)));
            out[i * 3] = (float) p.x;
            out[i * 3 + 1] = (float) p.y;
            out[i * 3 + 2] = (float) p.z;
        }
        return out;
    }

    /** Stand-in when the body was not drawn: the cut's tip path in the body frame. */
    private static float[] arc(Player player, int step) {
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
        float side = player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;
        Vec3 base = player.position();

        float[] points = new float[ARC_POINTS * 3];
        for (int i = 0; i < ARC_POINTS; i++) {
            float t = i / (float) (ARC_POINTS - 1);
            float[] l = arcLocal(step, t);
            Vec3 p = base.add(right.scale(l[0] * side)).add(0.0D, l[1], 0.0D).add(forward.scale(l[2]));
            points[i * 3] = (float) p.x;
            points[i * 3 + 1] = (float) p.y;
            points[i * 3 + 2] = (float) p.z;
        }
        return points;
    }

    /** First person: the cut's path in the view frame (eye, look, pitch included), tail first. */
    private static float[] viewArc(Player player, int step) {
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getViewVector(1.0F);
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-4D) { // looking straight up or down
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
        }
        right = right.normalize();
        Vec3 up = right.cross(forward);
        float side = player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;

        float[] points = new float[FP_POINTS * 3];
        org.joml.Vector3f l = new org.joml.Vector3f();
        for (int i = 0; i < FP_POINTS; i++) {
            // Same path the first-person blade tip is aimed along.
            FirstPersonSlash.arc(step, i / (float) (FP_POINTS - 1), l);
            Vec3 p = eye.add(right.scale(l.x * side)).add(up.scale(l.y)).add(forward.scale(l.z));
            points[i * 3] = (float) p.x;
            points[i * 3 + 1] = (float) p.y;
            points[i * 3 + 2] = (float) p.z;
        }
        return points;
    }

    /** x right, y up from the feet, z forward, in blocks; tail first. */
    private static float[] arcLocal(int step, float t) {
        float bulge = Mth.sin(t * Mth.PI);
        return switch (step) {
            case 1 -> new float[] {0.75F - 1.45F * t, 2.05F - 1.5F * t, 0.55F + 0.3F * t + 0.85F * bulge};
            case 2 -> new float[] {0.95F - 1.9F * t, 1.25F - 0.1F * t, 0.45F + 1.0F * bulge};
            default -> {
                float a = (80.0F - 135.0F * t) * Mth.DEG_TO_RAD;
                yield new float[] {0.15F - 0.1F * t, 1.45F + 1.15F * Mth.sin(a), 0.2F + 1.15F * Mth.cos(a)};
            }
        };
    }
}
