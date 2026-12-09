package com.kimetsu.eternalnight.character;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkinKitTest {

    @Test
    void twentyFiveUniqueStylesPerBody() {
        for (boolean female : new boolean[]{false, true}) {
            var names = SkinKit.hairNames(female);
            assertEquals(HairStyles.count(female), names.size());
            assertEquals(HairStyles.count(female), new HashSet<>(names).size(), "duplicate style name");
        }
        assertEquals(HairStyles.COUNT, Appearance.hairNames(0).length);
        assertArrayEquals(Appearance.hairNames(0), Appearance.hairNames(1), "both bodies share one hair list");
    }

    @Test
    void everyLookIsALegalSkin() {
        for (int body = 0; body < 2; body++) {
            for (int hair = 0; hair < HairStyles.count(body == 1); hair++) {
                for (int eyes = 0; eyes < Appearance.EYES.length; eyes++) {
                    Appearance a = new Appearance();
                    a.body = body;
                    a.hair = hair;
                    a.eyes = eyes;
                    a.outfit = (hair + eyes) % Appearance.OUTFITS.length;
                    assertLegal(SkinKit.render(a), a);
                }
            }
            for (int outfit = 0; outfit < Appearance.OUTFITS.length; outfit++) {
                Appearance a = new Appearance();
                a.body = body;
                a.outfit = outfit;
                assertLegal(SkinKit.render(a), a);
            }
        }
    }

    private static void assertLegal(int[] px, Appearance a) {
        String who = a.key();
        assertEquals(4096, px.length);
        for (int c : px) {
            int alpha = c >>> 24;
            assertTrue(alpha == 0 || alpha == 255, who + " partial alpha");
        }
        assertEquals(0, px[0], who + " unused corner must be transparent");
        for (int y = 8; y < 16; y++) {
            for (int x = 8; x < 16; x++) {
                assertEquals(255, px[y * 64 + x] >>> 24, who + " head front must be opaque");
            }
        }
        assertEquals(255, px[20 * 64 + 20] >>> 24, who + " body front must be opaque");
    }

    @Test
    void differentStylesLookDifferent() {
        Set<Integer> hashes = new HashSet<>();
        for (int body = 0; body < 2; body++) {
            hashes.clear();
            for (int hair = 0; hair < HairStyles.count(body == 1); hair++) {
                Appearance a = new Appearance();
                a.body = body;
                a.hair = hair;
                hashes.add(java.util.Arrays.hashCode(SkinKit.render(a)));
            }
            assertEquals(HairStyles.count(body == 1), hashes.size(), "two styles paint the same skin");
        }
    }

    @Test
    void matchesThePythonKit() throws IOException {
        // male.png / female.png come from tools/appearance/golden.py with the same picks.
        compare("male.png", new int[]{0, 2, 3, 1, 0, 4, 1, 1, 0, 0}, 1);
        compare("female.png", new int[]{1, 1, 7, 9, 2, 1, 2, 7, 0, 5}, 2);
    }

    private static void compare(String file, int[] v, int tolerance) throws IOException {
        // Appearance order: body, skin, hair, hairColour, eyes, eyeColour, outfit, outfitColour, height, hairColour2.
        Appearance a = Appearance.fromArray(new int[]{v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], 0, v[9]});
        int[] got = SkinKit.render(a);
        BufferedImage want;
        try (InputStream in = SkinKitTest.class.getResourceAsStream("/appearance/" + file)) {
            want = ImageIO.read(in);
        }
        int bad = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int w = want.getRGB(x, y);
                int g = got[y * 64 + x];
                if (w >>> 24 != g >>> 24) {
                    bad++;
                } else if (w >>> 24 != 0) {
                    for (int s = 0; s <= 16; s += 8) {
                        if (Math.abs((w >> s & 0xFF) - (g >> s & 0xFF)) > tolerance) {
                            bad++;
                            break;
                        }
                    }
                }
            }
        }
        assertEquals(0, bad, file + ": pixels differ from the Python kit");
    }
}
