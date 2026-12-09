package com.kimetsu.eternalnight.client.appearance;

import com.kimetsu.eternalnight.character.Appearance;
import com.kimetsu.eternalnight.character.SkinKit;
import com.mojang.blaze3d.platform.NativeImage;

/** Copies the skin built by {@link SkinKit} (pure pixels, base + hat/jacket layers) into an image. */
public final class SkinPainter {

    private SkinPainter() {
    }

    /** Clears the image and paints the whole skin. */
    public static void paint(NativeImage img, Appearance appearance) {
        int[] px = SkinKit.render(appearance);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                img.setPixel(x, y, px[y * 64 + x]);
            }
        }
    }
}
