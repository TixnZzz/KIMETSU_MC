package com.kimetsu.eternalnight.character;

/**
 * Anime hairstyles from Tin's reference picks: 10 from the men's skins and 8 from the women's.
 * The list is shared, so either body can wear any style. The pixels live in {@link SkinKit}'s
 * data file (skin layers only, no 3D geometry); this class only gives the count and the names.
 */
public final class HairStyles {

    public static final int COUNT = 18;

    private HairStyles() {
    }

    /** Same for both bodies; the argument stays so callers need not care. */
    public static int count(boolean female) {
        return COUNT;
    }

    public static String[] names(boolean female) {
        return SkinKit.hairNames(female).toArray(new String[0]);
    }
}
