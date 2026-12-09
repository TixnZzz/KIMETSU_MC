package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.anim.PlayAnimPayload;
import com.kimetsu.eternalnight.anim.PlayerAnimSync;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Poses every player (and mannequin) model from the Blockbench clips.
 *
 * <p>Layers, bottom to top:</p>
 * <ol>
 *   <li><b>Base</b>: locomotion picked from the entity state (idle, walk,
 *       run, sneak, jump, fall), cross-faded when it changes.</li>
 *   <li><b>Hold</b>: sword stance on the arms when a sword is in the main hand.</li>
 *   <li><b>Action</b>: one clip on top (sword combo, breathing form, book),
 *       driving only the bones it has keys for.</li>
 * </ol>
 * Then head look, then the virtual {@code torso} and {@code root} bones.
 * Clips are made right-handed and mirrored for left-handed players.
 *
 * <p>Vanilla keeps control when it has something better: swimming, elytra,
 * riding, sleeping, and the arms while using a bow, shield, spyglass and so on.</p>
 */
public final class PlayerAnimator {

    /** Cross-fade between base states, seconds. */
    private static final float BASE_FADE = 0.15F;
    private static final float ACTION_FADE_IN = 0.05F;
    private static final float ACTION_FADE_OUT = 0.15F;
    /** walkAnimationPos per full walk cycle in vanilla (2 pi / 0.6662). */
    private static final float WALK_CYCLE = 9.43F;
    /** Ticks after a swing in which the next swing continues the combo. */
    private static final int COMBO_WINDOW = 22;
    private static final int COMBO_LENGTH = 3;

    /** Per-entity animation state, keyed by entity id. */
    static final class Track {
        String base = "";
        String prevBase = "";
        float baseSince = -10.0F;
        AnimClip action;
        float actionStart;
        boolean reading;
        float readingSince;
        int combo;
        int lastSwingTick = -1000;
        long lastSeen;
        /** Dev only: force a base clip (tests on mannequins that cannot walk). */
        String forcedBase;
        /** Last wrist rotations (right xyz, left xyz; radians, arm space) for the item layer. */
        final float[] wrists = new float[6];
    }

    private static final float[] NO_WRIST = new float[6];

    /**
     * Wrist rotations of an entity's last pose: right x, y, z then left x, y, z
     * (radians, the arm's own space). All zero when the animator is not posing it.
     */
    public static float[] wrists(int entityId) {
        Track track = TRACKS.get(entityId);
        return track == null ? NO_WRIST : track.wrists;
    }

    private static final Map<Integer, Track> TRACKS = new HashMap<>();
    private static final Pose POSE = new Pose();
    private static final Pose TMP = new Pose();
    private static final Pose TMP2 = new Pose();
    private static final PartPose[] VANILLA = new PartPose[6];
    private static final Matrix3f MAT = new Matrix3f();
    private static final Vector3f VEC = new Vector3f();
    private static final Matrix3f PART = new Matrix3f();
    private static final Vector3f EULER = new Vector3f();

    private PlayerAnimator() {
    }

    static Track track(int entityId) {
        return TRACKS.computeIfAbsent(entityId, id -> new Track());
    }

    // ------------------------------------------------------------------ events

    /** A {@link PlayAnimPayload} arrived. */
    public static void onPayload(PlayAnimPayload payload) {
        Entity entity = level() == null ? null : level().getEntity(payload.entityId());
        if (entity == null) {
            return;
        }
        float now = entity.tickCount / 20.0F;
        Track track = track(payload.entityId());
        if (PlayerAnimSync.STATE_READING.equals(payload.anim())) {
            setReading(track, payload.mode() == PlayAnimPayload.STATE_ON, now);
            return;
        }
        play(entity, payload.anim());
    }

    /** Plays a clip once on an entity, from now. */
    public static boolean play(Entity entity, String clipName) {
        AnimClip clip = AnimLibrary.get(clipName).orElse(null);
        if (clip == null) {
            return false;
        }
        Track track = track(entity.getId());
        track.action = clip;
        // A held form's release picks up from its hold pose (client/anim/ChargeAnimLayer).
        track.actionStart = entity.tickCount / 20.0F - ChargeAnimLayer.releaseOffset(entity, clipName);
        return true;
    }

    static void setReading(Track track, boolean reading, float now) {
        if (track.reading == reading) {
            return;
        }
        track.reading = reading;
        if (reading) {
            track.readingSince = now;
            track.action = null;
        } else {
            track.action = AnimLibrary.get("misc.book_close").orElse(null);
            track.actionStart = now;
        }
    }

    public static boolean isReading(int entityId) {
        Track track = TRACKS.get(entityId);
        return track != null && track.reading;
    }

    /** How open the book is, 0..1, for {@link BookLayer}; -1 when no book. */
    public static float bookOpen(int entityId, float ageSeconds) {
        Track track = TRACKS.get(entityId);
        if (track == null) {
            return -1.0F;
        }
        if (track.reading) {
            return Mth.clamp((ageSeconds - track.readingSince - 0.15F) / 0.3F, 0.0F, 1.0F);
        }
        if (track.action != null && "misc.book_close".equals(track.action.name)) {
            float t = ageSeconds - track.actionStart;
            return t < 0.25F ? 1.0F - t / 0.25F : -1.0F;
        }
        return -1.0F;
    }

    /** Reading start time, seconds of entity age, for page flips. */
    public static float readingSince(int entityId) {
        Track track = TRACKS.get(entityId);
        return track == null ? 0.0F : track.readingSince;
    }

    /** Client tick: sword combo from swings, and forget entities that left. */
    public static void tick(Minecraft client) {
        if (client.level == null) {
            TRACKS.clear();
            return;
        }
        for (Player player : client.level.players()) {
            if (player.swinging && player.swingTime == 0) {
                onSwing(player);
            }
        }
        SlashVfx.tick(client);
        if (client.level.getGameTime() % 100 == 0) {
            TRACKS.keySet().removeIf(id -> client.level.getEntity(id) == null);
        }
    }

    private static void onSwing(Player player) {
        // A bare-hand swing (left click) is a plain punch; thread claws are right click (see claw()).
        if (!holdsSword(player) || player.swingingArm != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        Track track = track(player.getId());
        if (track.action != null && track.action.name.startsWith("skill.")
                && player.tickCount / 20.0F - track.actionStart < track.action.length) {
            return; // a breathing form owns the body
        }
        boolean chain = player.tickCount - track.lastSwingTick <= COMBO_WINDOW && track.combo < COMBO_LENGTH;
        track.combo = chain ? track.combo + 1 : 1;
        track.lastSwingTick = player.tickCount;
        play(player, "combat.slash_" + track.combo);
        SlashVfx.queue(player, track.combo);
        ClientSfx.swing(player, track.combo);
    }

    /**
     * Right-click thread claw of a Thread demon: claw combo {@code combat.claw_1..4}
     * (left, right, left, both) with thread claw marks. Local player: predicted
     * on the click ({@code ThreadClawClient}); others: from the server's claw event.
     */
    public static void claw(Player player) {
        Track track = track(player.getId());
        if (track.action != null && track.action.name.startsWith("skill.")
                && player.tickCount / 20.0F - track.actionStart < track.action.length) {
            return; // a skill owns the body
        }
        boolean chain = player.tickCount - track.lastSwingTick <= COMBO_WINDOW && track.combo < CLAW_LENGTH;
        track.combo = chain ? track.combo + 1 : 1;
        track.lastSwingTick = player.tickCount;
        play(player, "combat.claw_" + track.combo);
        com.kimetsu.eternalnight.client.vfx.ThreadFx.clawSwing(player, track.combo);
    }

    private static final int CLAW_LENGTH = 4;

    // ------------------------------------------------------------------ posing

    /**
     * Called at the end of {@code HumanoidModel.setupAnim} for players and
     * mannequins (also for their armour models, which must match).
     */
    public static void apply(HumanoidModel<?> model, AvatarRenderState state) {
        if (level() == null || !(level().getEntity(state.id) instanceof LivingEntity entity)) {
            return;
        }
        if (state.isFallFlying || state.swimAmount > 0.0F || state.isPassenger || entity.isSleeping()
                || entity.isAutoSpinAttack()) {
            java.util.Arrays.fill(track(state.id).wrists, 0.0F);
            return; // vanilla poses these better
        }
        Minecraft mc = Minecraft.getInstance();
        Track track = track(state.id);
        float now = state.ageInTicks / 20.0F;
        // The character preview inside an open screen shows the plain stance only.
        boolean preview = entity == mc.player && mc.screen != null;
        // A sheathed blade (saya at the hip, client/sheath) gives no sword stance.
        boolean sword = holdsSword(entity)
                && com.kimetsu.eternalnight.client.sheath.SheathClient.bladeInHand(entity);

        ModelPart[] parts = parts(model);
        for (int i = 0; i < 6; i++) {
            VANILLA[i] = parts[i].storePose();
        }

        // 1. base
        POSE.clear();
        String base = baseState(entity, state, track);
        if (!base.equals(track.base)) {
            track.prevBase = track.base;
            track.base = base;
            track.baseSince = now;
        }
        sampleBase(base, now, state, POSE);
        float fade = (now - track.baseSince) / BASE_FADE;
        if (fade < 1.0F && !track.prevBase.isEmpty()) {
            TMP.clear();
            sampleBase(track.prevBase, now, state, TMP);
            TMP2.clear();
            TMP2.blendFrom(TMP, 1.0F);
            TMP2.blendFrom(POSE, Mth.clamp(fade, 0.0F, 1.0F));
            POSE.clear();
            POSE.blendFrom(TMP2, 1.0F);
        }

        // 2. sword stance
        if (sword) {
            boolean run = base.equals("loco.run");
            boolean air = base.equals("loco.jump") || base.equals("loco.fall");
            String hold = run ? "hold.sword_run" : air ? "hold.sword_air" : "hold.sword";
            AnimClip clip = AnimLibrary.get(hold).or(() -> AnimLibrary.get("hold.sword")).orElse(null);
            if (clip != null) {
                TMP.clear();
                clip.sample(now, TMP);
                boolean ground = base.equals("ground");
                float walk = ground ? walkBlend(state) : 0.0F;
                // Hands stay on the tsuka while walking; only a little sway comes through.
                float weight = run ? 1.0F : 1.0F - 0.15F * walk;
                POSE.blendBone(TMP, Rig.RIGHT_ARM, weight);
                POSE.blendBone(TMP, Rig.LEFT_ARM, weight);
                POSE.blendBone(TMP, Rig.RIGHT_WRIST, weight);
                POSE.blendBone(TMP, Rig.LEFT_WRIST, weight);
                // The stance twist rides on top of the base lean (sneak, run, fall) instead of replacing it.
                POSE.addBone(TMP, Rig.TORSO, weight);
                if (ground) {
                    // Standing still: feet go into the kamae (right foot leads, knees soft).
                    float still = 1.0F - walk;
                    POSE.blendBone(TMP, Rig.RIGHT_LEG, still);
                    POSE.blendBone(TMP, Rig.LEFT_LEG, still);
                    POSE.blendBone(TMP, Rig.ROOT, still);
                    POSE.blendBone(TMP, Rig.HEAD, still);
                }
            }
        }

        // 3. action
        if (!preview) {
            applyAction(track, now, POSE);
            // 3b. guard (block / perfect block), owned by client/guard
            com.kimetsu.eternalnight.client.guard.GuardAnimLayer.apply(entity, state, now, POSE);
            // 3c. hold pose of a held breathing form (hold-and-release)
            ChargeAnimLayer.apply(entity, state, now, POSE);
        } else if (track.action != null && now - track.actionStart > track.action.length + ACTION_FADE_OUT) {
            track.action = null;
        }

        if (entity.getMainArm() == HumanoidArm.LEFT) {
            POSE.mirror();
        }

        // Vanilla arms win while using an item with its own pose (bow, shield ...),
        // and for plain tool swings without a sword.
        boolean vanillaArms = state.isUsingItem
                || !isFreeArmPose(state.rightArmPose) || !isFreeArmPose(state.leftArmPose)
                || (!sword && state.attackTime > 0.0F);

        for (int i = 0; i < 6; i++) {
            ModelPart part = parts[i];
            boolean arm = i == Rig.RIGHT_ARM || i == Rig.LEFT_ARM;
            if (vanillaArms && (arm || i == Rig.HEAD)) {
                part.loadPose(VANILLA[i]);
                continue;
            }
            part.resetPose();
            float[] v = POSE.values[i];
            part.xRot += v[0];
            part.yRot += v[1];
            part.zRot += v[2];
            part.x += v[3];
            part.y += v[4];
            part.z += v[5];
        }
        if (!vanillaArms) {
            model.head.yRot += state.yRot * Mth.DEG_TO_RAD;
            model.head.xRot += state.xRot * Mth.DEG_TO_RAD;
        }
        float[] wrists = track.wrists;
        float[] rw = POSE.values[Rig.RIGHT_WRIST];
        float[] lw = POSE.values[Rig.LEFT_WRIST];
        for (int i = 0; i < 3; i++) {
            wrists[i] = vanillaArms ? 0.0F : rw[i];
            wrists[3 + i] = vanillaArms ? 0.0F : lw[i];
        }

        float[] torso = POSE.values[Rig.TORSO];
        rotateAbout(torso, new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm}, false);
        float[] root = POSE.values[Rig.ROOT];
        rotateAbout(root, parts, true);
    }

    private static void applyAction(Track track, float now, Pose pose) {
        if (track.reading) {
            float t = now - track.readingSince;
            AnimClip open = AnimLibrary.get("misc.book_open").orElse(null);
            AnimClip read = AnimLibrary.get("misc.book_read").orElse(null);
            TMP.clear();
            if (open != null && t < open.length) {
                open.sample(t, TMP);
            } else if (read != null) {
                read.sample(t - (open == null ? 0.0F : open.length), TMP);
            }
            float weight = Mth.clamp(t / 0.12F, 0.0F, 1.0F);
            overlay(pose, TMP, weight);
            return;
        }
        AnimClip clip = track.action;
        if (clip == null) {
            return;
        }
        float t = now - track.actionStart;
        if (t > clip.length + ACTION_FADE_OUT || t < -0.5F) {
            track.action = null;
            return;
        }
        float weight = Math.min(Mth.clamp(t / ACTION_FADE_IN + 0.5F, 0.0F, 1.0F),
                Mth.clamp((clip.length + ACTION_FADE_OUT - t) / ACTION_FADE_OUT, 0.0F, 1.0F));
        TMP.clear();
        clip.sample(Math.max(t, 0.0F), TMP);
        overlay(pose, TMP, weight);
    }

    /** Action bones replace base bones (with weight); unkeyed bones keep the base. */
    private static void overlay(Pose base, Pose top, float weight) {
        for (int bone = 0; bone < Rig.COUNT; bone++) {
            base.blendBone(top, bone, weight);
        }
    }

    private static String baseState(LivingEntity entity, AvatarRenderState state, Track track) {
        if (track.forcedBase != null) {
            return track.forcedBase;
        }
        boolean flying = entity instanceof Player player && player.getAbilities().flying;
        if (!entity.onGround() && !flying && !entity.isInWater() && !entity.onClimbable()) {
            return entity.getY() - entity.yo > 0.01 ? "loco.jump" : "loco.fall";
        }
        if (state.isCrouching) {
            return state.walkAnimationSpeed > 0.1F ? "loco.sneak_walk" : "loco.sneak";
        }
        if (entity.isSprinting() && state.walkAnimationSpeed > 0.3F) {
            return "loco.run";
        }
        return "ground";
    }

    /** Samples a base state. "ground" mixes idle and walk by speed. */
    private static void sampleBase(String base, float now, AvatarRenderState state, Pose out) {
        float cycle = state.walkAnimationPos / WALK_CYCLE;
        switch (base) {
            case "ground" -> {
                sample("loco.idle", now, out);
                float walk = walkBlend(state);
                if (walk > 0.0F) {
                    TMP2.clear();
                    sampleCycle("loco.walk", cycle, TMP2);
                    out.blendFrom(TMP2, walk);
                }
            }
            case "loco.run", "loco.sneak_walk" -> sampleCycle(base, cycle, out);
            case "loco.walk" -> sampleCycle(base, now, out); // forced on a mannequin
            default -> sample(base, now, out);
        }
    }

    private static void sample(String name, float seconds, Pose out) {
        AnimLibrary.get(name).ifPresent(clip -> clip.sample(seconds, out));
    }

    /** Cyclic clip driven by distance walked (one clip length = one stride cycle). */
    private static void sampleCycle(String name, float cycles, Pose out) {
        AnimLibrary.get(name).ifPresent(clip -> clip.sample(cycles * clip.length, out));
    }

    private static float walkBlend(AvatarRenderState state) {
        return Mth.clamp(state.walkAnimationSpeed * 1.6F, 0.0F, 1.0F);
    }

    private static boolean isFreeArmPose(HumanoidModel.ArmPose pose) {
        return pose == null || pose == HumanoidModel.ArmPose.EMPTY || pose == HumanoidModel.ArmPose.ITEM;
    }

    public static boolean holdsSword(LivingEntity entity) {
        ItemStack stack = entity.getMainHandItem();
        return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(AbilityHandler.SWORDS));
    }

    /**
     * Turns parts around the waist by a virtual bone's rotation, then moves
     * them by its position. Part rotations get the bone's angles added, which
     * is exact for single-axis turns and close enough for the rest.
     */
    private static void rotateAbout(float[] bone, ModelPart[] parts, boolean move) {
        float rx = bone[0];
        float ry = bone[1];
        float rz = bone[2];
        boolean rotates = rx != 0.0F || ry != 0.0F || rz != 0.0F;
        if (!rotates && !move) {
            return;
        }
        MAT.identity().rotateZYX(rz, ry, rx);
        for (ModelPart part : parts) {
            if (rotates) {
                VEC.set(part.x, part.y - Rig.WAIST_Y, part.z);
                MAT.transform(VEC);
                part.x = VEC.x;
                part.y = VEC.y + Rig.WAIST_Y;
                part.z = VEC.z;
                // Compose (parent turn * part turn) so arms posed in torso space keep their
                // aim when the hips twist; plain adding of Euler angles skews the blade.
                PART.set(MAT).rotateZYX(part.zRot, part.yRot, part.xRot);
                PART.getEulerAnglesZYX(EULER);
                part.xRot = EULER.x;
                part.yRot = EULER.y;
                part.zRot = EULER.z;
            }
            if (move) {
                part.x += bone[3];
                part.y += bone[4];
                part.z += bone[5];
            }
        }
    }

    private static ModelPart[] parts(HumanoidModel<?> model) {
        return new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
    }

    private static net.minecraft.client.multiplayer.ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    // ------------------------------------------------------------------ dev

    /** Dev: forces (or with null, releases) a base clip on an entity. */
    public static void forceBase(Entity entity, String clip) {
        track(entity.getId()).forcedBase = clip;
    }

    /** Dev: switches the reading state locally. */
    public static void devReading(Entity entity, boolean reading) {
        setReading(track(entity.getId()), reading, entity.tickCount / 20.0F);
    }
}
