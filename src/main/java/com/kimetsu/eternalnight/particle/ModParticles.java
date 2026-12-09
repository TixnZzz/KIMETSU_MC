package com.kimetsu.eternalnight.particle;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Custom particles for Kimetsu breathing styles.
 */
public final class ModParticles {

    /** Soft crescent ribbon used for slash trails. */
    public static final SimpleParticleType WATER_ARC = FabricParticleTypes.simple(true);

    /** Bright blade streak layered inside an arc. */
    public static final SimpleParticleType WATER_SLASH = FabricParticleTypes.simple(true);

    /** Expanding ring that lies flat on the ground. */
    public static final SimpleParticleType WATER_RIPPLE = FabricParticleTypes.simple(true);

    /** Fading water vapour. */
    public static final SimpleParticleType WATER_MIST = FabricParticleTypes.simple(true);

    /** Droplet with gravity that splashes on landing. */
    public static final SimpleParticleType WATER_DROPLET = FabricParticleTypes.simple(true);

    /** Soft glowing highlight. */
    public static final SimpleParticleType WATER_GLOW = FabricParticleTypes.simple(true);

    /** Tiny four point star sparkle. */
    public static final SimpleParticleType WATER_SPARK = FabricParticleTypes.simple(true);

    /** Thick body of water: large caustic quad that forms the flowing mass. */
    public static final SimpleParticleType WATER_BODY = FabricParticleTypes.simple(true);

    /** White foam crest that clings to the outer edge of the water body. */
    public static final SimpleParticleType WATER_FOAM = FabricParticleTypes.simple(true);

    /** Hook shaped water curl that wraps around a spiral. */
    public static final SimpleParticleType WATER_CURL = FabricParticleTypes.simple(true);

    /** Round soap bubble with a bright rim. */
    public static final SimpleParticleType WATER_BUBBLE = FabricParticleTypes.simple(true);

    /** Sharp bright sash used as anime speed-line highlights. */
    public static final SimpleParticleType WATER_STREAK = FabricParticleTypes.simple(true);

    private ModParticles() {
    }

    private static final String[] BREATH_ARTS = com.kimetsu.eternalnight.ability.SkillIds.BREATHS;

    /** Thread (Rui) set: snapped thread end, silk fleck, blood bead. */
    public static final SimpleParticleType THREAD_SNIP = FabricParticleTypes.simple(true);
    public static final SimpleParticleType SILK_FLECK = FabricParticleTypes.simple(true);
    public static final SimpleParticleType BLOOD_BEAD = FabricParticleTypes.simple(true);

    /** Flame Breathing set (same shapes as water, flame palette): burst puff, curl, shard, spark, rising ember. */
    public static final SimpleParticleType FLAME_FOAM = FabricParticleTypes.simple(true);
    public static final SimpleParticleType FLAME_CURL = FabricParticleTypes.simple(true);
    public static final SimpleParticleType FLAME_SHARD = FabricParticleTypes.simple(true);
    public static final SimpleParticleType FLAME_SPARK = FabricParticleTypes.simple(true);
    public static final SimpleParticleType FLAME_EMBER = FabricParticleTypes.simple(true);

    /**
     * The twelve data-driven breathings (index = SkillIds.BREATHS): motif (4 frames),
     * shard (4 frames), spark, bit, and an accent for thunder / stone / beast (else null).
     * Names {@code kimetsu:<art>_motif|shard|spark|bit|extra}.
     */
    public static final SimpleParticleType[] BREATH_MOTIF = breathSet();
    public static final SimpleParticleType[] BREATH_SHARD = breathSet();
    public static final SimpleParticleType[] BREATH_SPARK = breathSet();
    public static final SimpleParticleType[] BREATH_BIT = breathSet();
    public static final SimpleParticleType[] BREATH_EXTRA = new SimpleParticleType[BREATH_ARTS.length];

    static {
        for (int i = 0; i < BREATH_ARTS.length; i++) {
            String art = BREATH_ARTS[i];
            if (art.equals("thunder") || art.equals("stone") || art.equals("beast")) {
                BREATH_EXTRA[i] = FabricParticleTypes.simple(true);
            }
        }
    }

    private static SimpleParticleType[] breathSet() {
        SimpleParticleType[] out = new SimpleParticleType[BREATH_ARTS.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = FabricParticleTypes.simple(true);
        }
        return out;
    }

    public static void register() {
        for (int i = 0; i < BREATH_ARTS.length; i++) {
            String art = BREATH_ARTS[i];
            registerParticle(art + "_motif", BREATH_MOTIF[i]);
            registerParticle(art + "_shard", BREATH_SHARD[i]);
            registerParticle(art + "_spark", BREATH_SPARK[i]);
            registerParticle(art + "_bit", BREATH_BIT[i]);
            if (BREATH_EXTRA[i] != null) {
                registerParticle(art + "_extra", BREATH_EXTRA[i]);
            }
        }
        registerParticle("water_arc", WATER_ARC);
        registerParticle("water_slash", WATER_SLASH);
        registerParticle("water_ripple", WATER_RIPPLE);
        registerParticle("water_mist", WATER_MIST);
        registerParticle("water_droplet", WATER_DROPLET);
        registerParticle("water_glow", WATER_GLOW);
        registerParticle("water_spark", WATER_SPARK);
        registerParticle("water_body", WATER_BODY);
        registerParticle("water_foam", WATER_FOAM);
        registerParticle("water_curl", WATER_CURL);
        registerParticle("water_bubble", WATER_BUBBLE);
        registerParticle("water_streak", WATER_STREAK);
        registerParticle("thread_snip", THREAD_SNIP);
        registerParticle("silk_fleck", SILK_FLECK);
        registerParticle("blood_bead", BLOOD_BEAD);
        registerParticle("flame_foam", FLAME_FOAM);
        registerParticle("flame_curl", FLAME_CURL);
        registerParticle("flame_shard", FLAME_SHARD);
        registerParticle("flame_spark", FLAME_SPARK);
        registerParticle("flame_ember", FLAME_EMBER);
    }

    private static void registerParticle(String name, SimpleParticleType type) {
        Registry.register(
                BuiltInRegistries.PARTICLE_TYPE,
                ResourceLocation.fromNamespaceAndPath("kimetsu", name),
                type
        );
    }
}
