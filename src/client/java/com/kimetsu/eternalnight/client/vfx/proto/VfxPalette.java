package com.kimetsu.eternalnight.client.vfx.proto;

import net.minecraft.resources.ResourceLocation;

/**
 * PROTOTYPE (VP-1, VP-3). Five-colour palette from docs/art/VFX_STYLE_GUIDE.md section 2
 * plus the band textures made from it (water band layout, colours swapped).
 */
public record VfxPalette(String name, int core, int light, int mid, int dark, int outline,
                         ResourceLocation band, ResourceLocation glow, ResourceLocation spikes) {

    /** VP-1 Standard Katana normal-attack trail. Cool steel, kept quieter than any Breathing style. */
    public static final VfxPalette STEEL = of("katana", 0xFFFFFF, 0xE6EEF6, 0xAEBBCB, 0x5E6B7C, 0x1A2029);

    /** VP-3 Demon Blood Art. Also the proposed blood palette for D-016a/b severing VFX. */
    public static final VfxPalette BLOOD = of("blood", 0xFFF0F2, 0xFF9AAE, 0xE8213F, 0x8C0A22, 0x24040A);

    private static VfxPalette of(String name, int core, int light, int mid, int dark, int outline) {
        return new VfxPalette(name, core, light, mid, dark, outline,
                texture(name + "_band"), texture(name + "_band_glow"), texture(name + "_band_spikes"));
    }

    static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath("kimetsu-eternal-night", "textures/vfx/" + path + ".png");
    }
}
