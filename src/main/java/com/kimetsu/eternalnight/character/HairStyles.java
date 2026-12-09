package com.kimetsu.eternalnight.character;

/**
 * Anime hairstyles: 25 for each body. The pixels live in {@link SkinKit}'s data file
 * (skin layers only, no 3D geometry); this class only gives the count and the names.
 */
public final class HairStyles {

    public static final int COUNT = 25;

    private HairStyles() {
    }

    public static String[] names(boolean female) {
        return SkinKit.hairNames(female).toArray(new String[0]);
    }
}
