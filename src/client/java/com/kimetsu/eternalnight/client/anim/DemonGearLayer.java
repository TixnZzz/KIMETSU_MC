package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.mojang.blaze3d.vertex.PoseStack;

import com.kimetsu.eternalnight.ability.breath.BreathElement;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;

import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/**
 * The Blood Demon Art's own body weapon, grown while the demon fights (any
 * art cast or demon basic within {@link #STAY} ms), and moved by every strike
 * of that art ({@link #strike}, one call per step from BreathFx):
 * <ul>
 *   <li>sickle (Gyutaro): a blood sickle out of each fist; the striking hand's sickle spins,
 *       a thrown one vanishes and grows back, a wide slash spins both;</li>
 *   <li>obi (Daki): six sashes out of the back, waving; the striking side's sashes whip over the
 *       shoulder at the target, a wide move spreads them all around her, a shot thrusts them long;</li>
 *   <li>cryo (Doma): golden fans that fold and snap open on each strike;</li>
 *   <li>emotion (Hantengu clones): Sekido's shakujo jingles and tilts, Karaku's leaf fan swings;</li>
 *   <li>spatial (Nakime): the bachi strums the biwa across the chest;</li>
 *   <li>bloodfire (Nezuko): the demon-form horn and vine marks, flaring on each strike;</li>
 *   <li>compass (Akaza): a glowing cube aura orbits both fists, flaring on each blow.</li>
 *   <li>vector (Yahaba / Susamaru): the palm eye widens, a temari is thrown and grows back;</li>
 *   <li>dream (Enmu): the hand mouth opens, the palm eye blinks;</li>
 * </ul>
 * Built from cubes on one swatch texture ({@code tools/bda/make_gear_tex.py}).
 * Every per-player motion goes through the pose stack (one model is shared by
 * all players and drawn later), parts ride the animated limbs.
 */
public class DemonGearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(KIMETSUETERNALNIGHT.MOD_ID, "textures/entity/demon_gear.png");
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    /** Additive glow (adds light, never darkens): Akaza's blue-coated fists. */
    private static final RenderType GLOW = RenderType.energySwirl(TEXTURE, 0.0F, 0.0F);

    /** Swatches, row * 5 + col (make_gear_tex.py). */
    private static final int BLOOD = 0, BLOOD_DK = 1, BLOOD_HI = 2, OBI = 3, OBI_DK = 4, OBI_GOLD = 5, GOLD = 6,
            GOLD_DK = 7, ICE = 8, WOOD = 9, WOOD_DK = 10, BAMBOO = 11, BAMBOO_DK = 12, AKAZA = 13, WHITE = 14,
            BLACK = 15, IRIS_PURPLE = 16, CORD = 17, LEAF = 18, LEAF_DK = 19, TEMARI = 20, TEMARI_YEL = 21, LIPS = 22,
            STEEL = 23, IRIS_RED = 24;

    private static final long STAY = 12000L;
    private static final int SASHES = 6;
    private static final int SEGMENTS = 10;
    private static final float SEG = 4.5F;
    /** Step kinds (BreathData). */
    private static final int K_SECTOR = 2, K_SPHERE = 3, K_PROJECTILE = 4, K_ZONE = 5, K_GUARD = 7, K_BUFF = 8;

    /** One fighting demon: gear grown since {@code since}, the last strike and which sashes it moved. */
    private static final class Fight {
        String art;
        long since;
        long last;
        long strikeAt;
        int side;
        boolean wide;
        boolean shot;
        int count;
        long puff = -1L;
        final long[] lash = new long[SASHES];
        final boolean[] thrust = new boolean[SASHES];
    }

    private static final Map<Integer, Fight> COMBAT = new HashMap<>();

    /** A demon art was used by entity {@code id}: grow (or keep) its gear. */
    public static void mark(int id, String art) {
        long now = Util.getMillis();
        Fight f = COMBAT.get(id);
        if (f == null || !f.art.equals(art) || now - f.last > STAY) {
            f = new Fight();
            f.art = art;
            f.since = now;
            COMBAT.put(id, f);
        }
        f.last = now;
    }

    /**
     * One step of an art lands now: {@code kind} is the step kind, {@code side}
     * +1 right hand / -1 left / 0 both, {@code wide} a full circle.
     */
    public static void strike(int id, String art, int kind, int side, boolean wide) {
        mark(id, art);
        Fight f = COMBAT.get(id);
        long now = Util.getMillis();
        f.strikeAt = now;
        f.side = side;
        f.shot = kind == K_PROJECTILE;
        f.wide = wide || kind == K_SPHERE || kind == K_ZONE || kind == K_GUARD || kind == K_BUFF;
        f.count++;
        if (f.wide) {
            for (int s = 0; s < SASHES; s++) {
                f.lash[s] = 0L;
            }
            return;
        }
        // Daki whips with the sashes on the striking side (sash 0 = her left, 5 = her right),
        // alternating the pair; a shot drives two centre sashes straight out.
        int[] pick = f.shot ? new int[] {2, 3}
                : side > 0 ? new int[] {f.count % 2 == 0 ? 4 : 5, 3}
                : side < 0 ? new int[] {f.count % 2 == 0 ? 0 : 1, 2}
                : new int[] {f.count % 2 == 0 ? 2 : 3, f.count % 2 == 0 ? 1 : 4};
        for (int s : pick) {
            f.lash[s] = now;
            f.thrust[s] = f.shot;
        }
    }

    public static void clear() {
        COMBAT.clear();
    }

    private final ModelPart sickle;
    private final ModelPart slatGold;
    private final ModelPart slatIce;
    private final ModelPart slatEdge;
    private final ModelPart fanRivet;
    private final ModelPart shaft;
    private final ModelPart staffTop;
    private final ModelPart leafFan;
    private final ModelPart biwa;
    private final ModelPart bachi;
    private final ModelPart horn;
    private final ModelPart armVines;
    private final ModelPart legVines;
    private final ModelPart eyeBase;
    private final ModelPart iris;
    private final ModelPart temari;
    private final ModelPart auraCube;
    private final ModelPart auraCore;
    private final ModelPart handGlow;
    private final ModelPart handGlowOuter;
    private final ModelPart tongue;
    private final ModelPart tongueCore;
    private final ModelPart lips;
    private final ModelPart mouth;
    private final ModelPart segRoot;
    private final ModelPart segPlain;
    private final ModelPart segGold;
    /** Susamaru's extra arms, skinned like the player's own (wide / slim, right / left UV). */
    private final ModelPart armWideR;
    private final ModelPart armWideL;
    private final ModelPart armSlimR;
    private final ModelPart armSlimL;

    public DemonGearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
        sickle = bake(DemonGearLayer::sickle);
        slatGold = bake(p -> slat(p, GOLD));
        slatIce = bake(p -> slat(p, ICE));
        slatEdge = bake(p -> slat(p, GOLD_DK));
        fanRivet = bake(DemonGearLayer::fanRivet);
        shaft = bake(DemonGearLayer::shaft);
        staffTop = bake(DemonGearLayer::staffTop);
        leafFan = bake(DemonGearLayer::leafFan);
        biwa = bake(DemonGearLayer::biwa);
        bachi = bake(DemonGearLayer::bachi);
        horn = bake(DemonGearLayer::horn);
        armVines = bake(p -> vines(p, -1.0F, 10.0F));
        legVines = bake(p -> vines(p, 0.5F, 11.0F));
        eyeBase = bake(DemonGearLayer::eyeBase);
        iris = bake(DemonGearLayer::iris);
        temari = bake(DemonGearLayer::temari);
        auraCube = bake(p -> p.addOrReplaceChild("c", c(AKAZA).addBox(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F), PartPose.ZERO));
        handGlow = bake(p -> p.addOrReplaceChild("c", c(ICE).addBox(-2.15F, -3.2F, -2.15F, 4.3F, 4.5F, 4.3F), PartPose.ZERO));
        handGlowOuter = bake(p -> p.addOrReplaceChild("c", c(AKAZA).addBox(-2.8F, -3.9F, -2.8F, 5.6F, 5.8F, 5.6F), PartPose.ZERO));
        tongue = bake(p -> p.addOrReplaceChild("c", c(AKAZA).addBox(-0.9F, -6.0F, -0.9F, 1.8F, 6.0F, 1.8F), PartPose.ZERO));
        tongueCore = bake(p -> p.addOrReplaceChild("c", c(ICE).addBox(-0.55F, -4.0F, -0.55F, 1.1F, 4.0F, 1.1F), PartPose.ZERO));
        auraCore = bake(p -> p.addOrReplaceChild("c", c(WHITE).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.ZERO));
        lips = bake(DemonGearLayer::lips);
        mouth = bake(DemonGearLayer::mouth);
        segRoot = bake(p -> segment(p, OBI_DK, false));
        segPlain = bake(p -> segment(p, OBI, false));
        segGold = bake(p -> segment(p, OBI, true));
        armWideR = skinArm(40, 16, -3.0F, 4.0F);
        armWideL = skinArm(32, 48, -1.0F, 4.0F);
        armSlimR = skinArm(40, 16, -2.0F, 3.0F);
        armSlimL = skinArm(32, 48, -1.0F, 3.0F);
    }

    // ------------------------------------------------------------------ models (pixels, y down, -z forward)

    private interface Builder {
        void build(PartDefinition root);
    }

    private static ModelPart bake(Builder builder) {
        MeshDefinition mesh = new MeshDefinition();
        builder.build(mesh.getRoot());
        return LayerDefinition.create(mesh, 160, 160).bakeRoot();
    }

    /** An arm cube on the 64x64 player skin (sleeve UV left out: the bare arm). */
    private static ModelPart skinArm(int u, int v, float x0, float w) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("arm", CubeListBuilder.create().texOffs(u, v)
                .addBox(x0, -2.0F, -2.0F, w, 12.0F, 4.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static CubeListBuilder c(int swatch) {
        return CubeListBuilder.create().texOffs((swatch % 5) * 32, (swatch / 5) * 32);
    }

    private static CubeListBuilder at(CubeListBuilder b, int swatch) {
        return b.texOffs((swatch % 5) * 32, (swatch / 5) * 32);
    }

    /** One slat of Doma's war fan, pointing +y out of the rivet, with a dark rib. */
    private static void slat(PartDefinition root, int swatch) {
        root.addOrReplaceChild("slat", at(c(swatch).addBox(-1.1F, 0.0F, -0.15F, 2.2F, 10.0F, 0.3F), GOLD_DK)
                .addBox(-0.25F, 0.0F, -0.3F, 0.5F, 10.4F, 0.6F), PartPose.ZERO);
    }

    private static void fanRivet(PartDefinition root) {
        root.addOrReplaceChild("rivet", c(GOLD_DK).addBox(-0.9F, -0.9F, -0.5F, 1.8F, 1.8F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("tassel", c(CORD).addBox(-0.3F, -3.2F, -0.3F, 0.6F, 2.4F, 0.6F), PartPose.ZERO);
    }

    /** Sekido's shakujo shaft, in front of the fist. */
    private static void shaft(PartDefinition root) {
        // Through the fist along -z (the grip), 20 px out the top, 8 px out the butt.
        root.addOrReplaceChild("shaft", c(WOOD_DK).addBox(-0.6F, -0.6F, -20.0F, 1.2F, 1.2F, 28.0F), PartPose.ZERO);
        root.addOrReplaceChild("cap", c(GOLD).addBox(-0.85F, -0.85F, -21.0F, 1.7F, 1.7F, 1.7F), PartPose.ZERO);
        root.addOrReplaceChild("grip", c(GOLD_DK).addBox(-0.75F, -0.75F, -2.0F, 1.5F, 1.5F, 4.0F), PartPose.ZERO);
    }

    /** The shakujo's steel loop and its jingling rings (origin = top of the shaft). */
    private static void staffTop(PartDefinition root) {
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI * 2.0D / 12.0D;
            float x = (float) (Math.cos(a) * 3.2D);
            float y = (float) (-3.0D + Math.sin(a) * 3.2D);
            root.addOrReplaceChild("loop" + k, c(STEEL).addBox(x - 0.5F, y - 0.5F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
        }
        for (int k = 0; k < 4; k++) {
            float x = k < 2 ? -3.4F : 3.4F;
            float y = -2.0F + (k % 2) * 2.4F;
            root.addOrReplaceChild("ring" + k, c(GOLD).addBox(x - 0.7F, y, -0.3F, 1.4F, 1.4F, 0.6F), PartPose.ZERO);
        }
    }

    /** An eye in the palm (arm tip, y 0) without its iris. */
    private static void eyeBase(PartDefinition root) {
        root.addOrReplaceChild("rim", c(BLACK).addBox(-2.1F, 0.0F, -1.6F, 4.2F, 0.35F, 3.2F), PartPose.ZERO);
        root.addOrReplaceChild("white", c(WHITE).addBox(-1.8F, 0.2F, -1.2F, 3.6F, 0.35F, 2.4F), PartPose.ZERO);
    }

    private static void iris(PartDefinition root) {
        root.addOrReplaceChild("iris", c(IRIS_RED).addBox(-0.9F, 0.0F, -0.9F, 1.8F, 0.35F, 1.8F), PartPose.ZERO);
        root.addOrReplaceChild("pupil", c(BLACK).addBox(-0.3F, 0.2F, -0.7F, 0.6F, 0.3F, 1.4F), PartPose.ZERO);
    }

    /** Enmu's hand mouth: the lips (outer face of the forearm, +x outwards). */
    private static void lips(PartDefinition root) {
        root.addOrReplaceChild("lipU", c(LIPS).addBox(0.0F, -1.6F, -1.5F, 0.45F, 1.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("lipD", c(LIPS).addBox(0.0F, 0.6F, -1.5F, 0.45F, 1.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("cornerA", c(LIPS).addBox(0.0F, -0.6F, -1.5F, 0.45F, 1.2F, 0.4F), PartPose.ZERO);
        root.addOrReplaceChild("cornerB", c(LIPS).addBox(0.0F, -0.6F, 1.1F, 0.45F, 1.2F, 0.4F), PartPose.ZERO);
    }

    /** The open mouth (scaled in y to open): dark gap, teeth, tongue. */
    private static void mouth(PartDefinition root) {
        root.addOrReplaceChild("gap", c(BLACK).addBox(0.05F, -0.6F, -1.1F, 0.4F, 1.2F, 2.2F), PartPose.ZERO);
        root.addOrReplaceChild("teethU", c(WHITE).addBox(0.15F, -0.6F, -1.0F, 0.45F, 0.4F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("teethD", c(WHITE).addBox(0.15F, 0.2F, -1.0F, 0.45F, 0.4F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("tongue", c(IRIS_RED).addBox(0.3F, -0.15F, -0.5F, 0.4F, 0.3F, 1.0F), PartPose.ZERO);
    }

    /** One flat segment of Daki's sash, +z out of the back, edged dark, gold diamond when patterned. */
    private static void segment(PartDefinition root, int swatch, boolean gold) {
        CubeListBuilder seg = at(c(swatch).addBox(-2.6F, -0.25F, 0.0F, 5.2F, 0.5F, 4.6F), OBI_DK)
                .addBox(-2.9F, -0.32F, 0.0F, 0.5F, 0.64F, 4.6F)
                .addBox(2.4F, -0.32F, 0.0F, 0.5F, 0.64F, 4.6F);
        if (gold) {
            at(seg, OBI_GOLD).addBox(-1.0F, -0.36F, 1.2F, 2.0F, 0.72F, 2.2F);
        }
        root.addOrReplaceChild("seg", seg, PartPose.ZERO);
    }

    /** Gyutaro's blood sickle: a short grip out of the fist, a hooked crescent blade with teeth. */
    private static void sickle(PartDefinition root) {
        root.addOrReplaceChild("grip", c(BLOOD_DK).addBox(-0.7F, -0.7F, -7.0F, 1.4F, 1.4F, 8.5F), PartPose.ZERO);
        // Blade path (z, y): from the grip's tip down and hooking back under the fist.
        float[][] pts = {{-7.5F, 0.0F}, {-8.6F, 1.8F}, {-9.0F, 3.9F}, {-8.6F, 6.0F}, {-7.4F, 7.8F},
                {-5.6F, 9.0F}, {-3.5F, 9.5F}, {-1.4F, 9.2F}, {0.5F, 8.2F}, {1.8F, 6.8F}};
        for (int i = 0; i < pts.length; i++) {
            float s = 2.6F - i * 0.18F;
            float z = pts[i][0];
            float y = pts[i][1];
            root.addOrReplaceChild("b" + i, c(BLOOD).addBox(-0.45F, y - s * 0.5F, z - s * 0.5F, 0.9F, s, s), PartPose.ZERO);
            // Bright cutting edge on the inside of the curve.
            root.addOrReplaceChild("e" + i, c(BLOOD_HI).addBox(-0.55F, y - s * 0.15F - 1.2F, z + s * 0.1F + 0.5F,
                    1.1F, 0.6F, 0.6F), PartPose.ZERO);
            if (i % 3 == 1) {
                // Teeth on the back of the blade.
                root.addOrReplaceChild("t" + i, c(BLOOD_DK).addBox(-0.35F, y + s * 0.5F - 0.2F, z - s * 0.5F - 0.8F,
                        0.7F, 1.2F, 1.2F), PartPose.ZERO);
            }
        }
    }

    /** Karaku's yatsude leaf fan: seven green lobes on a wooden grip. */
    private static void leafFan(PartDefinition root) {
        root.addOrReplaceChild("grip", c(WOOD).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
        for (int k = 0; k < 7; k++) {
            float a = (-63.0F + k * 21.0F) * Mth.DEG_TO_RAD;
            float len = 9.0F - Math.abs(k - 3) * 0.8F;
            root.addOrReplaceChild("lobe" + k, c(LEAF).addBox(-1.4F, 2.0F, -0.2F, 2.8F, len, 0.4F)
                    .texOffs((LEAF_DK % 5) * 32, (LEAF_DK / 5) * 32).addBox(-0.3F, 2.0F, -0.35F, 0.6F, len - 0.6F, 0.7F),
                    PartPose.rotation(0.0F, 0.0F, a));
        }
    }

    /** Nakime's biwa across the chest: pear body, sound holes, four strings, bent pegbox. */
    private static void biwa(PartDefinition root) {
        float[] widths = {4.0F, 6.0F, 7.5F, 8.0F, 8.0F, 7.0F, 5.0F};
        for (int i = 0; i < widths.length; i++) {
            float w = widths[i];
            root.addOrReplaceChild("body" + i, c(WOOD).addBox(-w * 0.5F, i * 1.6F, -0.8F, w, 1.6F, 1.6F), PartPose.ZERO);
        }
        root.addOrReplaceChild("hole0", c(BLACK).addBox(-2.6F, 3.0F, -0.95F, 1.2F, 0.6F, 0.2F), PartPose.ZERO);
        root.addOrReplaceChild("hole1", c(BLACK).addBox(1.4F, 3.0F, -0.95F, 1.2F, 0.6F, 0.2F), PartPose.ZERO);
        root.addOrReplaceChild("bridge", c(WOOD_DK).addBox(-2.5F, 8.0F, -1.2F, 5.0F, 0.8F, 0.5F), PartPose.ZERO);
        root.addOrReplaceChild("neck", c(WOOD_DK).addBox(-1.0F, -9.0F, -0.6F, 2.0F, 9.5F, 1.2F), PartPose.ZERO);
        root.addOrReplaceChild("peg", c(WOOD_DK).addBox(-1.2F, -12.0F, -0.2F, 2.4F, 3.2F, 1.8F),
                PartPose.rotation(-0.5F, 0.0F, 0.0F));
        for (int k = 0; k < 4; k++) {
            float x = -1.2F + k * 0.8F;
            root.addOrReplaceChild("str" + k, c(WHITE).addBox(x, -9.0F, -1.0F, 0.15F, 17.5F, 0.15F), PartPose.ZERO);
        }
    }

    /** Biwa plectrum (bachi): a wide ivory wedge out of the fist. */
    private static void bachi(PartDefinition root) {
        root.addOrReplaceChild("grip", c(WHITE).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.5F), PartPose.ZERO);
        root.addOrReplaceChild("blade", c(WHITE).addBox(-2.4F, -0.3F, -5.2F, 4.8F, 0.6F, 2.4F), PartPose.ZERO);
        root.addOrReplaceChild("edge", c(GOLD).addBox(-2.5F, -0.35F, -5.4F, 5.0F, 0.7F, 0.4F), PartPose.ZERO);
    }

    /**
     * Nezuko's demon form horn: one horn out of the right side of her forehead
     * (head space: forehead y -8..-5, face z -4, her right = -x), ivory to a pink tip,
     * leaning up and a little out.
     */
    private static void horn(PartDefinition root) {
        float[][] tiers = {{1.8F, 1.0F}, {1.5F, 1.0F}, {1.2F, 1.0F}, {0.9F, 0.9F}, {0.6F, 0.8F}};
        float y = -6.2F;
        float x = -2.2F;
        for (int i = 0; i < tiers.length; i++) {
            float w = tiers[i][0];
            float h = tiers[i][1];
            y -= h;
            x -= 0.18F;
            root.addOrReplaceChild("h" + i, c(i >= 3 ? LIPS : WHITE).addBox(x - w * 0.5F, y, -4.6F - w * 0.5F + i * 0.15F,
                    w, h, w), PartPose.ZERO);
        }
        root.addOrReplaceChild("root", c(BLOOD_DK).addBox(-3.3F, -6.4F, -4.15F, 2.2F, 0.5F, 0.3F), PartPose.ZERO);
    }

    /**
     * Nezuko's vine marks: a zigzag stem with leaves on the front face of a limb
     * (limb space: front face z -2, x centred on 0, from y {@code y0} for {@code len} px).
     */
    private static void vines(PartDefinition root, float y0, float len) {
        int n = (int) (len / 1.2F);
        for (int i = 0; i < n; i++) {
            float x = (i % 4 == 0 ? -0.6F : i % 4 == 2 ? 0.6F : 0.0F);
            float y = y0 + i * 1.2F;
            root.addOrReplaceChild("v" + i, c(CORD).addBox(x - 0.3F, y, -2.14F, 0.6F, 1.3F, 0.15F), PartPose.ZERO);
            if (i % 3 == 1) {
                float lx = i % 2 == 0 ? 0.6F : -1.6F;
                root.addOrReplaceChild("l" + i, c(BLOOD).addBox(x + lx, y + 0.3F, -2.15F, 1.0F, 0.6F, 0.15F), PartPose.ZERO);
            }
        }
    }

    /** Susamaru's temari: a red ball bound in yellow and white thread. */
    private static void temari(PartDefinition root) {
        root.addOrReplaceChild("ball", c(TEMARI).addBox(-2.2F, 0.4F, -2.6F, 4.4F, 4.4F, 4.4F), PartPose.ZERO);
        root.addOrReplaceChild("bandY", c(TEMARI_YEL).addBox(-2.35F, 2.25F, -2.75F, 4.7F, 0.7F, 4.7F), PartPose.ZERO);
        root.addOrReplaceChild("bandW", c(WHITE).addBox(-0.35F, 0.25F, -2.75F, 0.7F, 4.7F, 4.7F), PartPose.ZERO);
        root.addOrReplaceChild("bandG", c(LEAF).addBox(-2.35F, 0.25F, -0.75F, 4.7F, 4.7F, 0.7F), PartPose.ZERO);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Fight f = COMBAT.get(state.id);
        if (f == null || state.isInvisible) {
            return;
        }
        long now = Util.getMillis();
        if (now - f.last > STAY) {
            COMBAT.remove(state.id);
            return;
        }
        float grow = Mth.clamp((now - f.since) / 260.0F, 0.0F, 1.0F);
        grow = 1.0F - (1.0F - grow) * (1.0F - grow);
        float hit = (now - f.strikeAt) / 1000.0F;
        float t = state.ageInTicks / 20.0F;
        boolean slim = state.skin != null && state.skin.model() == PlayerModelType.SLIM;
        PlayerModel model = getParentModel();

        switch (f.art) {
            case "sickle" -> {
                for (int h = 0; h < 2; h++) {
                    boolean right = h == 0;
                    boolean mine = mine(f, right);
                    // The striking hand spins its sickle once (twice on a wide slash).
                    float spin = mine && hit < 0.32F ? -hit / 0.32F * Mth.TWO_PI * (f.wide ? 2.0F : 1.0F) : 0.0F;
                    float size = 1.35F * grow;
                    if (mine && f.shot && hit < 0.5F) {
                        // Thrown: the blade leaves the hand and grows back out of the fist.
                        size *= hit < 0.18F ? 0.0F : (hit - 0.18F) / 0.32F;
                    }
                    if (size <= 0.01F) {
                        continue;
                    }
                    poseStack.pushPose();
                    toFist(poseStack, right ? model.rightArm : model.leftArm, right, slim);
                    poseStack.mulPose(rot(0.0F, 0.0F, spin));
                    poseStack.scale(size, size, size);
                    draw(poseStack, collector, light, sickle);
                    poseStack.popPose();
                }
            }
            case "obi" -> drawObi(poseStack, collector, light, model, f, now, t, grow);
            case "cryo" -> {
                for (int h = 0; h < 2; h++) {
                    boolean right = h == 0;
                    float snap = mine(f, right) ? pulse(hit, 0.28F) : 0.0F;
                    // Doma flicks the fan: it folds, the wrist turns, it snaps open again.
                    float open = 1.0F - 0.72F * snap + 0.04F * Mth.sin(t * 3.0F);
                    poseStack.pushPose();
                    toFist(poseStack, right ? model.rightArm : model.leftArm, right, slim);
                    poseStack.mulPose(rot(snap * 0.8F, 0.0F, -snap * 0.5F));
                    poseStack.scale(1.1F * grow, 1.1F * grow, 1.1F * grow);
                    draw(poseStack, collector, light, fanRivet);
                    for (int k = 0; k < 9; k++) {
                        poseStack.pushPose();
                        poseStack.mulPose(rot((-72.0F + k * 18.0F) * open * Mth.DEG_TO_RAD, 0.0F, 0.0F));
                        draw(poseStack, collector, light, k == 0 || k == 8 ? slatEdge : k % 2 == 0 ? slatGold : slatIce);
                        poseStack.popPose();
                    }
                    poseStack.popPose();
                }
            }
            case "emotion" -> {
                // Right: Sekido's shakujo tilts at the enemy and its rings jingle.
                float tilt = mine(f, true) ? pulse(hit, 0.35F) : 0.0F;
                float jingle = mine(f, true) ? pulse(hit, 0.6F) : 0.0F;
                poseStack.pushPose();
                // Gripped in the fist: the shaft runs through the hand, top tipped up and forward
                // (like a held tool), and tips further at the enemy on a strike.
                toFist(poseStack, model.rightArm, true, slim);
                poseStack.mulPose(rot(0.0F, 0.0F, -0.95F + tilt * 0.7F));
                poseStack.scale(grow, grow, grow);
                draw(poseStack, collector, light, shaft);
                poseStack.translate(Mth.sin(t * 70.0F) * 0.45F * jingle / 16.0F,
                        Mth.cos(t * 55.0F) * 0.3F * jingle / 16.0F, -20.5F / 16.0F);
                poseStack.mulPose(rot(0.0F, 0.0F, Mth.HALF_PI));
                draw(poseStack, collector, light, staffTop);
                poseStack.popPose();
                // Left: Karaku's leaf fan swings a gust.
                float swing = mine(f, false) ? pulse(hit, 0.38F) : 0.0F;
                poseStack.pushPose();
                toFist(poseStack, model.leftArm, false, slim);
                poseStack.mulPose(rot(0.0F, swing * 1.3F, -swing * 0.5F));
                poseStack.scale(1.15F * grow, 1.15F * grow, 1.15F * grow);
                draw(poseStack, collector, light, leafFan);
                poseStack.popPose();
            }
            case "spatial" -> {
                float strum = pulse(hit, 0.3F);
                poseStack.pushPose();
                model.body.translateAndRotate(poseStack);
                poseStack.translate((0.5F + Mth.sin(t * 90.0F) * 0.25F * strum) / 16.0F, 4.5F / 16.0F, -3.0F / 16.0F);
                poseStack.mulPose(rot(-0.75F, 0.0F, 0.0F));
                poseStack.scale(grow, grow, grow);
                draw(poseStack, collector, light, biwa);
                poseStack.popPose();
                // The bachi strikes down across the strings.
                poseStack.pushPose();
                toFist(poseStack, model.rightArm, true, slim);
                poseStack.mulPose(rot(0.0F, 0.0F, strum * 1.2F));
                poseStack.scale(grow, grow, grow);
                draw(poseStack, collector, light, bachi);
                poseStack.popPose();
            }
            case "bloodfire" -> {
                // Nezuko's demon form: the horn grows, vine marks spread; both flare with Exploding Blood.
                int glow = pulse(hit, 0.45F) > 0.2F ? LightTexture.FULL_BRIGHT : light;
                poseStack.pushPose();
                model.head.translateAndRotate(poseStack);
                poseStack.translate(-2.4F / 16.0F, -6.2F / 16.0F, -4.0F / 16.0F);
                poseStack.scale(1.35F * grow, 1.35F * grow, 1.35F * grow);
                poseStack.translate(2.4F / 16.0F, 6.2F / 16.0F, 4.0F / 16.0F);
                draw(poseStack, collector, glow, horn);
                poseStack.popPose();
                float arm = slim ? 0.75F : 1.0F;
                limb(poseStack, collector, glow, model.rightArm, slim ? -0.5F : -1.0F, arm, armVines);
                limb(poseStack, collector, glow, model.leftArm, slim ? 0.5F : 1.0F, arm, armVines);
                limb(poseStack, collector, glow, model.rightLeg, 0.0F, 1.0F, legVines);
                limb(poseStack, collector, glow, model.leftLeg, 0.0F, 1.0F, legVines);
            }
            case "vector" -> {
                sixArms(poseStack, collector, light, state, model, f, now, t, grow, slim);
                // Yahaba: the palm eye widens as the arrow is set.
                palmEye(poseStack, collector, light, model, slim, grow, 1.0F + 0.7F * pulse(hit, 0.4F));
                // Susamaru: the temari is thrown and grows back, otherwise it spins in the hand.
                boolean thrown = f.shot && mine(f, false) && hit < 0.55F;
                float size = grow * (thrown ? (hit < 0.2F ? 0.0F : (hit - 0.2F) / 0.35F) : 1.0F);
                if (size > 0.01F) {
                    poseStack.pushPose();
                    toFist(poseStack, model.leftArm, false, slim);
                    poseStack.translate(0.0F, 2.6F / 16.0F, -0.4F / 16.0F);
                    poseStack.mulPose(rot(0.0F, t * 2.0F + pulse(hit, 0.4F) * 4.0F, 0.0F));
                    poseStack.translate(0.0F, -2.6F / 16.0F, 0.4F / 16.0F);
                    poseStack.scale(size, size, size);
                    draw(poseStack, collector, light, temari);
                    poseStack.popPose();
                }
            }
            case "dream" -> {
                palmEye(poseStack, collector, light, model, slim, grow, 1.0F + 0.5F * pulse(hit, 0.5F));
                // Enmu's hand mouth opens to whisper the sleep.
                float open = Math.max(pulse(hit, 0.45F), 0.15F + 0.15F * Mth.sin(t * 2.0F));
                poseStack.pushPose();
                model.leftArm.translateAndRotate(poseStack);
                poseStack.translate((slim ? 2.0F : 3.0F) / 16.0F, 7.0F / 16.0F, 0.0F);
                poseStack.scale(grow, grow, grow);
                poseStack.pushPose();
                poseStack.scale(1.0F, 1.0F + 0.5F * open, 1.0F);
                draw(poseStack, collector, light, lips);
                poseStack.popPose();
                poseStack.scale(1.0F, 0.2F + 1.4F * open, 1.0F);
                draw(poseStack, collector, light, mouth);
                poseStack.popPose();
            }
            case "compass" -> {
                // Akaza's fighting aura (anime ref): each fist burns in pale-cyan light, wrapped in
                // additive blue flame whose tongues lick back along the arm; a blow makes it roar.
                float flare = pulse(hit, 0.45F);
                for (int h = 0; h < 2; h++) {
                    boolean right = h == 0;
                    float burst = mine(f, right) ? flare : 0.0F;
                    ModelPart arm = right ? model.rightArm : model.leftArm;
                    poseStack.pushPose();
                    toFist(poseStack, arm, right, slim);
                    if (slim) {
                        poseStack.scale(0.8F, 1.0F, 1.0F);
                    }
                    float coat = grow * (1.0F + 0.05F * Mth.sin(t * 13.0F + h) + 0.15F * burst);
                    poseStack.scale(coat, coat, coat);
                    // The fist itself lit pale cyan, then a flickering blue flame shell round it.
                    collector.submitModelPart(handGlow, poseStack, TYPE, LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY, null);
                    float shell = 1.0F + 0.08F * Mth.sin(t * 17.0F + h * 2.0F) + 0.35F * burst;
                    poseStack.pushPose();
                    poseStack.scale(shell, shell, shell);
                    collector.submitModelPart(handGlowOuter, poseStack, GLOW, LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY, null);
                    poseStack.popPose();
                    // Flame tongues from round the knuckles, streaming back toward the elbow.
                    for (int j = 0; j < 6; j++) {
                        float around = j * Mth.TWO_PI / 6.0F + t * 1.5F;
                        float lick = Mth.sin(t * 11.0F + j * 1.7F + h);
                        float len = (0.75F + 0.3F * lick + 0.9F * burst) * (j % 2 == 0 ? 1.0F : 0.7F);
                        poseStack.pushPose();
                        poseStack.translate(Mth.cos(around) * 1.5F / 16.0F, -0.5F / 16.0F, Mth.sin(around) * 1.5F / 16.0F);
                        poseStack.mulPose(rot(Mth.cos(around) * (0.45F + 0.15F * lick), 0.0F,
                                -Mth.sin(around) * (0.45F + 0.15F * lick)));
                        poseStack.scale(1.0F, len, 1.0F);
                        collector.submitModelPart(j % 2 == 0 ? tongue : tongueCore, poseStack, GLOW,
                                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
                        poseStack.popPose();
                    }
                    poseStack.popPose();
                    // Embers: cubes peel off the flame and rise.
                    for (int k = 0; k < 5; k++) {
                        float a2 = t * (4.0F + 5.0F * burst) + k * Mth.TWO_PI / 5.0F + h * 0.9F;
                        float rad = (2.4F + 1.8F * burst) / 16.0F;
                        float rise = ((t * 1.8F + k / 5.0F) % 1.0F) * (0.3F + 0.15F * burst);
                        float sz = grow * (0.55F + 0.6F * burst) * (1.0F - rise * 1.8F);
                        if (sz <= 0.02F) {
                            continue;
                        }
                        poseStack.pushPose();
                        toFist(poseStack, arm, right, slim);
                        poseStack.translate(Mth.cos(a2) * rad, -1.5F / 16.0F - rise, Mth.sin(a2) * rad);
                        poseStack.mulPose(rot(a2, a2 * 0.7F, a2 * 0.5F));
                        poseStack.scale(sz, sz, sz);
                        draw(poseStack, collector, LightTexture.FULL_BRIGHT, k % 2 == 0 ? auraCore : auraCube);
                        poseStack.popPose();
                    }
                }
                auraPuff(state, f, flare);
            }
            default -> {
            }
        }
    }

    /**
     * Susamaru's six arms: four more grow out of the sides of the back (an upper
     * and a lower pair), each juggling a temari; on a strike they throw one after
     * another, swinging forward over the shoulder.
     */
    private void sixArms(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                         PlayerModel model, Fight f, long now, float t, float grow, boolean slim) {
        if (state.skin == null) {
            return;
        }
        RenderType skin = RenderType.entityCutoutNoCull(state.skin.body().texturePath());
        for (int k = 0; k < 4; k++) {
            boolean right = k % 2 == 0;
            boolean upper = k < 2;
            float sign = right ? 1.0F : -1.0F;
            // Thrown in turn, 70 ms apart (right upper, left upper, right lower, left lower).
            float throwing = pulse((now - f.strikeAt) / 1000.0F - k * 0.07F, 0.42F);
            float sway = Mth.sin(t * 3.0F + k * 1.6F);
            float out = (upper ? 0.55F : 0.95F) + 0.08F * sway - 0.35F * throwing;
            float pitch = (upper ? -0.35F : 0.25F) + 0.15F * sway - 2.0F * throwing;
            poseStack.pushPose();
            model.body.translateAndRotate(poseStack);
            poseStack.translate(-sign * (upper ? 4.3F : 3.9F) / 16.0F, (upper ? 3.2F : 6.8F) / 16.0F, 1.2F / 16.0F);
            poseStack.mulPose(rot(sign * out, 0.0F, pitch));
            poseStack.scale(1.0F, grow, 1.0F);
            ModelPart arm = slim ? (right ? armSlimR : armSlimL) : (right ? armWideR : armWideL);
            collector.submitModelPart(arm, poseStack, skin, light, OverlayTexture.NO_OVERLAY, null);
            // Each hand juggles a temari; a throwing hand lets it go and a new one grows.
            float ball = throwing > 0.05F && throwing < 0.95F && (now - f.strikeAt) / 1000.0F - k * 0.07F > 0.21F
                    ? 0.0F : grow * 0.8F;
            if (ball > 0.01F) {
                float cx = right ? (slim ? -0.5F : -1.0F) : (slim ? 0.5F : 1.0F);
                poseStack.translate(cx / 16.0F, 8.5F / 16.0F + Math.abs(Mth.sin(t * 5.0F + k)) * 0.06F, 0.0F);
                poseStack.scale(ball, ball / Math.max(0.05F, grow), ball);
                draw(poseStack, collector, light, temari);
            }
            poseStack.popPose();
        }
    }

    /** Akaza's aura sparks rising off both fists (once per game tick). */
    private static void auraPuff(AvatarRenderState state, Fight f, float flare) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        long tick = mc.level.getGameTime();
        if (f.puff == tick) {
            return;
        }
        f.puff = tick;
        double yaw = Math.toRadians(state.bodyRot);
        double rx = Math.cos(yaw);
        double rz = Math.sin(yaw);
        BreathElement el = BreathElement.COMPASS;
        var rand = mc.level.random;
        for (int h = -1; h <= 1; h += 2) {
            double x = state.x + rx * 0.37D * h + (rand.nextDouble() - 0.5D) * 0.2D;
            double y = state.y + 0.7D + rand.nextDouble() * 0.2D;
            double z = state.z + rz * 0.37D * h + (rand.nextDouble() - 0.5D) * 0.2D;
            mc.level.addParticle(el.sparkParticle(), x, y, z, 0.0D, 0.05D, 0.0D);
            if (flare > 0.3F || rand.nextInt(3) == 0) {
                mc.level.addParticle(el.bitParticle(), x, y, z, (rand.nextDouble() - 0.5D) * 0.08D, 0.06D,
                        (rand.nextDouble() - 0.5D) * 0.08D);
            }
        }
    }

    /** Does the last strike use this hand? (wide moves and two-handed steps use both.) */
    private static boolean mine(Fight f, boolean right) {
        return f.wide || f.side == 0 || (f.side > 0) == right;
    }

    /** 0 -> 1 -> 0 over {@code len} seconds after a strike. */
    private static float pulse(float since, float len) {
        return since >= 0.0F && since < len ? Mth.sin(since / len * Mth.PI) : 0.0F;
    }

    /** Same order as ModelPart: x, then y, then z rotation. */
    private static Quaternionf rot(float z, float y, float x) {
        return new Quaternionf().rotationZYX(z, y, x);
    }

    private static void draw(PoseStack poseStack, SubmitNodeCollector collector, int light, ModelPart part) {
        collector.submitModelPart(part, poseStack, TYPE, light, OverlayTexture.NO_OVERLAY, null);
    }

    /** To the fist (arm tip, 2 px up), like a held item; the left hand mirrors. */
    private static void toFist(PoseStack poseStack, ModelPart arm, boolean right, boolean slim) {
        arm.translateAndRotate(poseStack);
        float cx = right ? (slim ? -0.5F : -1.0F) : (slim ? 0.5F : 1.0F);
        poseStack.translate(cx / 16.0F, 8.5F / 16.0F, 0.0F);
        if (!right) {
            poseStack.scale(-1.0F, 1.0F, 1.0F);
        }
    }

    /** An eye on the right palm (arm tip face, y 10), iris scaled by {@code wide}. */
    private void palmEye(PoseStack poseStack, SubmitNodeCollector collector, int light, PlayerModel model, boolean slim,
                         float grow, float wide) {
        poseStack.pushPose();
        model.rightArm.translateAndRotate(poseStack);
        poseStack.translate((slim ? -0.5F : -1.0F) / 16.0F, 10.0F / 16.0F, 0.0F);
        poseStack.scale(grow, grow, grow);
        draw(poseStack, collector, light, eyeBase);
        poseStack.translate(0.0F, 0.4F / 16.0F, 0.0F);
        poseStack.scale(wide, 1.0F, wide);
        draw(poseStack, collector, light, iris);
        poseStack.popPose();
    }

    /** Bands around a limb box centred at {@code cx} px (a slim arm is 3 px wide: squeezed). */
    private void limb(PoseStack poseStack, SubmitNodeCollector collector, int light, ModelPart limb, float cx,
                      float squeeze, ModelPart part) {
        poseStack.pushPose();
        limb.translateAndRotate(poseStack);
        poseStack.translate(cx / 16.0F, 0.0F, 0.0F);
        poseStack.scale(squeeze, 1.0F, 1.0F);
        draw(poseStack, collector, light, part);
        poseStack.popPose();
    }

    /**
     * Daki's sashes. Idle: fanned out behind (sash 0 on her right, 5 on her left),
     * rising, rippling. A strike whips the chosen pair up over the shoulder and
     * down at the target (a shot drives them straight and long); a wide move
     * spreads all six flat around her.
     */
    private void drawObi(PoseStack poseStack, SubmitNodeCollector collector, int light, PlayerModel model, Fight f,
                         long now, float t, float grow) {
        float spread = f.wide ? pulse((now - f.strikeAt) / 1000.0F, 0.7F) : 0.0F;
        int shown = Math.max(1, Math.round(grow * SEGMENTS));
        for (int s = 0; s < SASHES; s++) {
            float l = f.lash[s] == 0L ? 0.0F : pulse((now - f.lash[s]) / 1000.0F, 0.52F);
            boolean thrust = f.thrust[s];
            float yaw = (-1.35F + s * 0.54F) * (1.0F - 0.75F * l) * (1.0F + 0.6F * spread);
            float pitch = (s % 2 == 0 ? 0.3F : 0.75F) + l * (thrust ? 1.95F : 2.35F) - spread * 0.55F;
            float stretch = 1.0F + l * (thrust ? 1.1F : 0.7F) + 0.5F * spread;
            poseStack.pushPose();
            model.body.translateAndRotate(poseStack);
            poseStack.translate((s - 2.5F) * 0.9F / 16.0F, (3.0F + (s % 3) * 2.0F) / 16.0F, 2.1F / 16.0F);
            poseStack.mulPose(rot(0.0F, yaw, pitch));
            for (int k = 0; k < shown; k++) {
                if (k > 0) {
                    poseStack.translate(0.0F, 0.0F, SEG * stretch / 16.0F);
                }
                float wave = Mth.sin(t * (4.0F + 4.0F * l) - k * 0.7F + s * 1.3F);
                float bend = (0.16F + 0.06F * k / SEGMENTS) * wave * (1.0F - 0.8F * l)
                        + (k == 0 ? 0.0F : (thrust ? 0.0F : 0.12F * l) + 0.04F * (1.0F - l));
                float sway = 0.12F * Mth.sin(t * 2.6F - k * 0.5F + s * 1.9F) * (1.0F - l);
                poseStack.mulPose(rot(0.0F, sway, bend));
                poseStack.pushPose();
                poseStack.scale(1.0F, 1.0F, stretch);
                draw(poseStack, collector, light, k == 0 ? segRoot : k % 2 == 1 ? segGold : segPlain);
                poseStack.popPose();
            }
            poseStack.popPose();
        }
    }
}
