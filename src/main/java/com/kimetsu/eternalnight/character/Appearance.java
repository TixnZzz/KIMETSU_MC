package com.kimetsu.eternalnight.character;

import java.util.Arrays;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Look of a character, picked once on the character creation screen.
 *
 * <p>Plain indexes into the option tables below (no Minecraft types, Gson
 * friendly, unit tested). The client paints a 64x64 skin from these, the
 * server only checks and stores them. Old saves have no appearance (null):
 * those players keep their own Minecraft skin.</p>
 */
public final class Appearance {

    // ----- Option tables (labels shown on the screen; order = saved index, append only) -----

    public static final String[] BODIES = {"Male", "Female"};

    /** Skin tones, light to dark. */
    public static final int[] SKIN_TONES = {
            0xFFF6E2D3, 0xFFF0D2BC, 0xFFE8C2A4, 0xFFDDAE8C, 0xFFCF9A74,
            0xFFBC845E, 0xFFA56E4A, 0xFF8A5A3C, 0xFF6C4530, 0xFF4E3224
    };

    /** Anime hairstyles ({@link HairStyles}): 20 for men, 25 for women, picked by index. */
    public static String[] hairNames(int body) {
        return HairStyles.names(body == 1);
    }

    /** Hair colours: natural first, then anime colours. */
    public static final int[] HAIR_COLOURS = {
            0xFF1A1716, 0xFF3A2620, 0xFF6B4228, 0xFF8E3A22, 0xFFE0602A, 0xFFE8C25C,
            0xFFF2EEE6, 0xFFA8B0BC, 0xFFE58DB0, 0xFF3E7BD8, 0xFF7A4CC8, 0xFF2E9C8E
    };

    /** Eye shapes. The last one ({@link #DEMON_EYES}) is for demons only. */
    public static final String[] EYES = {"Round", "Sharp", "Gentle", "Wide", "Demon Slit"};
    public static final int DEMON_EYES = 4;

    public static final int[] EYE_COLOURS = {
            0xFF5A3420, 0xFF8A6A2E, 0xFFC8962E, 0xFF2F8A4A, 0xFF2E6AD0,
            0xFF7A8894, 0xFF22222A, 0xFFC0262E, 0xFF8A4CC8, 0xFF2AA8A0
    };

    /** Everyday Taisho-era clothes. */
    public static final String[] OUTFITS = {
            "Kimono & Hakama", "Haori", "Yukata", "Shosei", "Haikara", "Western Suit"
    };

    /** Main cloth colour of the outfit. */
    public static final int[] OUTFIT_COLOURS = {
            0xFF2B3A67, 0xFF7A2530, 0xFF2F5A3C, 0xFF3A3A40,
            0xFFB8862E, 0xFF8E78C0, 0xFFA8502E, 0xFFE6DCC4
    };

    public static final int MIN_HEIGHT = -8;
    public static final int MAX_HEIGHT = 8;

    // ----- Name rule (same check on client and server) -----

    public static final int NAME_MIN = 3;
    public static final int NAME_MAX = 16;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{" + NAME_MIN + "," + NAME_MAX + "}");

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    // ----- Fields (saved in characters.json) -----

    public int body;
    public int skin;
    public int hair;
    public int hairColour;
    /** Old second hair colour, kept so saves load; skins ignore it (one hair colour only). */
    public int hairColour2;
    public int eyes;
    public int eyeColour;
    public int outfit;
    public int outfitColour;
    /** Height change in percent, {@link #MIN_HEIGHT}..{@link #MAX_HEIGHT}. */
    public int height;

    public Appearance() {
    }

    public boolean female() {
        return body == 1;
    }

    /** Field order used on the wire. */
    public int[] toArray() {
        return new int[]{body, skin, hair, hairColour, eyes, eyeColour, outfit, outfitColour, height, hairColour2};
    }

    public static Appearance fromArray(int[] values) {
        Appearance a = new Appearance();
        if (values == null) {
            return a;
        }
        int[] v = Arrays.copyOf(values, 10);
        a.body = v[0];
        a.skin = v[1];
        a.hair = v[2];
        a.hairColour = v[3];
        a.eyes = v[4];
        a.eyeColour = v[5];
        a.outfit = v[6];
        a.outfitColour = v[7];
        a.height = v[8];
        a.hairColour2 = v[9];
        return a;
    }

    public Appearance copy() {
        return fromArray(toArray());
    }

    /** Forces every index into range. Demon eyes fall back to Round for humans. */
    public Appearance clamp(boolean demon) {
        body = clamp(body, BODIES.length);
        skin = clamp(skin, SKIN_TONES.length);
        hair = clamp(hair, HairStyles.count(body == 1));
        hairColour = clamp(hairColour, HAIR_COLOURS.length);
        hairColour2 = clamp(hairColour2, HAIR_COLOURS.length + 1);
        eyes = clamp(eyes, EYES.length);
        if (eyes == DEMON_EYES && !demon) {
            eyes = 0;
        }
        eyeColour = clamp(eyeColour, EYE_COLOURS.length);
        outfit = clamp(outfit, OUTFITS.length);
        outfitColour = clamp(outfitColour, OUTFIT_COLOURS.length);
        height = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, height));
        return this;
    }

    private static int clamp(int value, int count) {
        return value < 0 || value >= count ? 0 : value;
    }

    /** Shuffle button: random look, body is kept. */
    public static Appearance random(Random random, int body, boolean demon) {
        Appearance a = new Appearance();
        a.body = body;
        a.skin = random.nextInt(SKIN_TONES.length);
        a.hair = random.nextInt(HairStyles.count(body == 1));
        a.hairColour = random.nextInt(HAIR_COLOURS.length);
        a.hairColour2 = 0; // one hair colour, shaded light to dark
        a.eyes = random.nextInt(demon ? EYES.length : EYES.length - 1);
        a.eyeColour = random.nextInt(EYE_COLOURS.length);
        a.outfit = random.nextInt(OUTFITS.length);
        a.outfitColour = random.nextInt(OUTFIT_COLOURS.length);
        a.height = MIN_HEIGHT + random.nextInt(MAX_HEIGHT - MIN_HEIGHT + 1);
        return a;
    }

    /** Stable key for texture caching. */
    public String key() {
        StringBuilder out = new StringBuilder();
        for (int value : toArray()) {
            out.append(Integer.toString(value + 16, 36));
        }
        return out.toString();
    }
}
