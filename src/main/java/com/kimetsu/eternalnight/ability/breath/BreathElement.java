package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;

/**
 * The twelve data-driven breathings: colours, particles, sounds and names.
 *
 * <p>Palettes are the five-colour sets of {@code design/vfx-concepts/manifest.json}
 * (outline, dark, mid, light, core; cube sits between dark and mid). The ribbon
 * renderer reads {@link #ribbonElement} from the high bits of a stroke style.
 * Order = {@link SkillIds#BREATHS}.</p>
 */
public enum BreathElement {

    THUNDER("thunder", "Thunder", "雷", "bolt", 0x18203A, 0x6EC8FF, 0xFFD91A, 0xFFF59A, 0xFFFFF4, 0.15F, "thunder_flare"),
    WIND("wind", "Wind", "風", "blade", 0x06140E, 0x2FB884, 0x8CF0C4, 0xE2FFF2, 0xFFFFFF, 0.12F, null),
    STONE("stone", "Stone", "岩", "rock", 0x241A12, 0x6E5A44, 0xA89478, 0xD6CBB8, 0xF4EFE6, 1.2F, "stone_crack"),
    MIST("mist", "Mist", "霞", "cloud", 0x0C2E36, 0x3CB8C8, 0x9CEAF0, 0xE0FBFF, 0xFFFFFF, -0.05F, null),
    SERPENT("serpent", "Serpent", "蛇", "coil", 0x1A142E, 0x6A5A9A, 0xA898D0, 0xE6E0F4, 0xFFFFFF, 0.6F, null),
    SOUND("sound", "Sound", "音", "blast", 0x2A1A08, 0x2EC8C0, 0xFFB43C, 0xFFE6A0, 0xFFFFFF, 0.5F, null),
    INSECT("insect", "Insect", "蟲", "butterfly", 0x140E3C, 0x6858E0, 0xA8B8FF, 0xE8F0FF, 0xFFFFFF, -0.1F, null),
    FLOWER("flower", "Flower", "花", "blossom", 0x33102A, 0xC8608E, 0xF7A8C8, 0xFFE6F0, 0xFFFFFF, 0.25F, null),
    LOVE("love", "Love", "恋", "heart", 0x3A0A2A, 0xD02E9A, 0xFF7AD0, 0xFFD6F0, 0xFFFFFF, 0.2F, null),
    BEAST("beast", "Beast", "獣", "claw", 0x0A0E14, 0x5A8AB8, 0x9CCFF0, 0xDDF2FF, 0xFFFFFF, 0.8F, "beast_swirl"),
    SUN("sun", "Sun", "日", "disc", 0x3A0800, 0xE0300E, 0xFFB43C, 0xFFF0A0, 0xFFFFFF, -0.2F, null),
    MOON("moon", "Moon", "月", "crescent", 0x1E0A36, 0x7A3ACC, 0xC08CFF, 0xF0D9FF, 0xFFFFFF, 0.3F, null),

    // Blood Demon Arts (demons only, bare hands; SkillIds.DEMON_FIRST..). Palettes: design/vfx-concepts/manifest.json.
    COMPASS("compass", "Destructive Death", "羅", "needle", 0x0A1430, 0xE0304A, 0x4FA8FF, 0xCFE8FF, 0xFFFFFF, 0.1F, null),
    CRYO("cryo", "Cryokinesis", "氷", "lotus", 0x102838, 0x5AA0D0, 0xA8DCF4, 0xEAF8FF, 0xFFFFFF, 0.3F, null),
    SICKLE("sickle", "Blood Sickles", "鎌", "sickle", 0x1A0202, 0x6E0606, 0xC81414, 0xF07A6A, 0xFFEEEE, 0.9F, null),
    OBI("obi", "Obi Manipulation", "帯", "sash", 0x1E0A1E, 0x6A2A5A, 0xB8689A, 0xE6A6C6, 0xFFF4F8, 0.2F, null),
    EMOTION("emotion", "Emotion Manifestation", "情", "mask", 0x1E1208, 0x6E4A1E, 0xC08A3A, 0xF4D27A, 0xFFF6E0, 0.5F, null),
    SPATIAL("spatial", "Spatial Manipulation", "間", "door", 0x1C0E06, 0x7A4A22, 0xC89A5A, 0xF2E6C8, 0xFFFDF4, 0.0F, null),
    BLOODFIRE("bloodfire", "Exploding Blood", "爆", "burst", 0x2E0410, 0xC8102E, 0xFF4FA0, 0xFFB4D8, 0xFFF0F6, -0.15F, null),
    VECTOR("vector", "Vector Arrows", "矢", "arrow", 0x24020E, 0xA8123A, 0xFF3C64, 0xFFD0DA, 0xFFFFFF, 0.4F, null),
    DREAM("dream", "Dream Manipulation", "夢", "eye", 0x2A0A2E, 0xA040A8, 0xF09CE0, 0xFFE0F8, 0xFFFFFF, -0.1F, null);

    /** First ribbon element index used by the breathings (0 water, 1 flame, 2 plain). */
    public static final int RIBBON_FIRST = 3;

    public final String art;
    public final String title;
    public final String kanji;
    public final String motif;
    public final int outline;
    public final int dark;
    public final int mid;
    public final int light;
    public final int core;
    public final int cube;
    /** Broken cube fall speed in the ribbon renderer (negative rises). */
    public final float gravity;
    /** The art's own sounds ({@code sfx/<art>/<event>}). */
    public final SoundEvent cast;
    public final SoundEvent slash;
    public final SoundEvent move;
    public final SoundEvent impact;
    public final SoundEvent finisher;
    /** Texture of the extra accent particle (thunder flare, stone crack, beast swirl), or null. */
    public final String extraTexture;

    BreathElement(String art, String title, String kanji, String motif, int outline, int dark, int mid, int light,
                  int core, float gravity, String extraTexture) {
        this.art = art;
        this.title = title;
        this.kanji = kanji;
        this.motif = motif;
        this.outline = outline;
        this.dark = dark;
        this.mid = mid;
        this.light = light;
        this.core = core;
        this.cube = blend(dark, mid);
        this.gravity = gravity;
        KimetsuSounds.ArtSounds sounds = KimetsuSounds.art(ordinal());
        this.cast = sounds.cast();
        this.slash = sounds.slash();
        this.move = sounds.move();
        this.impact = sounds.impact();
        this.finisher = sounds.finisher();
        this.extraTexture = extraTexture;
    }

    public int index() {
        return ordinal();
    }

    /** A Blood Demon Art (demons only, bare hands, {@code DamagePipeline.bloodArt}). */
    public boolean demon() {
        return ordinal() >= SkillIds.DEMON_FIRST;
    }

    /** Book / bar title: "Thunder Breathing", "Blood Demon Art: Cryokinesis". */
    public String fullTitle() {
        return demon() ? "Blood Demon Art: " + title : title + " Breathing";
    }

    /** Skill id of slot 1..11. */
    public int skillId(int slot) {
        return SkillIds.breathBase(ordinal()) + slot;
    }

    /** Extra fx event of this element (counter flash, not a skill). */
    public int fxCounter() {
        return SkillIds.breathBase(ordinal()) + 90;
    }

    public int ribbonElement() {
        return RIBBON_FIRST + ordinal();
    }

    public SimpleParticleType motifParticle() {
        return ModParticles.BREATH_MOTIF[ordinal()];
    }

    public SimpleParticleType shardParticle() {
        return ModParticles.BREATH_SHARD[ordinal()];
    }

    public SimpleParticleType sparkParticle() {
        return ModParticles.BREATH_SPARK[ordinal()];
    }

    public SimpleParticleType bitParticle() {
        return ModParticles.BREATH_BIT[ordinal()];
    }

    /** Accent particle, or the spark when the element has none. */
    public SimpleParticleType extraParticle() {
        SimpleParticleType extra = ModParticles.BREATH_EXTRA[ordinal()];
        return extra != null ? extra : sparkParticle();
    }

    public static BreathElement ofSkill(int skillId) {
        int index = SkillIds.breathIndex(skillId);
        if (index < 0 && skillId > SkillIds.BREATH_BASE && skillId < SkillIds.MAX_ID) {
            index = (skillId - SkillIds.BREATH_BASE) / 100; // fx events (base + 90)
        }
        return index >= 0 && index < values().length ? values()[index] : null;
    }

    public static BreathElement ofArt(String art) {
        int index = SkillIds.breathIndex(art);
        return index >= 0 ? values()[index] : null;
    }

    private static int blend(int a, int b) {
        int r = (((a >> 16) & 0xFF) + ((b >> 16) & 0xFF)) / 2;
        int g = (((a >> 8) & 0xFF) + ((b >> 8) & 0xFF)) / 2;
        int bl = ((a & 0xFF) + (b & 0xFF)) / 2;
        return (r << 16) | (g << 8) | bl;
    }
}
