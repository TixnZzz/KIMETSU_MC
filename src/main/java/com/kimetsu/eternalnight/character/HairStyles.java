package com.kimetsu.eternalnight.character;

/**
 * Anime hairstyles: 20 for men and 8 for women (both from Tin's reference picks). The pixels live
 * in {@link SkinKit}'s data file (skin layers only, no 3D geometry); this class only gives
 * the counts and the names.
 */
public final class HairStyles {

    public static final int MALE_COUNT = 20;
    public static final int FEMALE_COUNT = 8;

    private HairStyles() {
    }

    public static int count(boolean female) {
        return female ? FEMALE_COUNT : MALE_COUNT;
    }

    public static String[] names(boolean female) {
        return SkinKit.hairNames(female).toArray(new String[0]);
    }
}
