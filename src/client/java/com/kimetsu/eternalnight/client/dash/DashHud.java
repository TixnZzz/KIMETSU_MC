package com.kimetsu.eternalnight.client.dash;

import com.kimetsu.eternalnight.dash.DashConfig;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Dash charges as small pixel pips under the crosshair, below the action bar.
 * Shown only while a charge is refilling (full = nothing on screen).
 * The refilling pip fills from the bottom.
 */
public final class DashHud {

    private static final int PIP = 4;
    private static final int GAP = 3;
    private static final int OFFSET_Y = 21;

    private static final int OUTLINE = 0xC01C2430;
    private static final int FULL = 0xFFE8EEF4;
    private static final int FILL = 0xFF8FA2B6;
    private static final int EMPTY = 0x80101418;

    private DashHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        DashConfig cfg = DashConfig.get();
        int max = cfg.maxCharges();
        int charges = DashClient.charges();
        if (charges >= max) {
            return;
        }
        float progress = DashClient.rechargeProgress(delta.getGameTimeDeltaPartialTick(false));
        int width = max * PIP + (max - 1) * GAP;
        int x = g.guiWidth() / 2 - width / 2;
        int y = g.guiHeight() / 2 + OFFSET_Y;
        for (int i = 0; i < max; i++) {
            int left = x + i * (PIP + GAP);
            g.fill(left - 1, y - 1, left + PIP + 1, y + PIP + 1, OUTLINE);
            if (i < charges) {
                g.fill(left, y, left + PIP, y + PIP, FULL);
            } else {
                g.fill(left, y, left + PIP, y + PIP, EMPTY);
                if (i == charges) {
                    int h = Math.round(PIP * progress);
                    g.fill(left, y + PIP - h, left + PIP, y + PIP, FILL);
                }
            }
        }
    }
}
