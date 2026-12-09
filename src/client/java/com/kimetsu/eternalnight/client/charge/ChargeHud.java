package com.kimetsu.eternalnight.client.charge;

import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;

import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Hold bar under the crosshair while a form key is held (pixel style, water
 * palette, same spot as the action bar it replaces while holding).
 *
 * <ul>
 *   <li>Top bar: Dead Calm fills with the charge (ice → cyan), turns white and
 *       flickers at full power. Other forms: full and gently pulsing = ready,
 *       release to fire.</li>
 *   <li>Thin line under it: time left before the form fires by itself.</li>
 * </ul>
 */
public final class ChargeHud {

    private static final int WIDTH = 42;
    private static final int OFFSET_Y = 14;

    private static final int WHITE = 0xFFFFFFFF;
    // Palette per element: {outline, dark, mid, light, pale, back}.
    private static final int[] WATER = {0xFF0C1640, 0xFF1E64DC, 0xFF2896EB, 0xFF5AC8FA, 0xFFCDF2FF, 0xA00C1640};
    private static final int[] FLAME = {0xFF3A0A05, 0xFFD8380E, 0xFFEC6414, 0xFFFF9A1F, 0xFFFFE27A, 0xA03A0A05};
    private static final int[] THREAD = {0xFF2A0A10, 0xFF8E1B2B, 0xFFB3243A, 0xFFE05A6A, 0xFFF4EEF2, 0xA02A0A10};

    private static int NAVY;
    private static int ROYAL;
    private static int MID;
    private static int CYAN;
    private static int ICE;
    private static int BACK;

    private ChargeHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        int form = ChargeClient.localForm();
        boolean waiting = form == 0 && ChargeClient.pendingForm() != 0;
        if (form == 0 && !waiting) {
            return;
        }
        if (waiting) {
            form = ChargeClient.pendingForm();
        }
        ChargeSpec spec = ChargeRules.spec(form);
        if (spec == null) {
            return;
        }
        // Bar follows the form's art: water blue, flame orange, thread crimson.
        int[] pal = com.kimetsu.eternalnight.ability.SkillIds.isFlame(form) ? FLAME
                : com.kimetsu.eternalnight.ability.SkillIds.isThread(form) ? THREAD
                : com.kimetsu.eternalnight.ability.SkillIds.isBreath(form) ? breathPalette(form) : WATER;
        NAVY = pal[0];
        ROYAL = pal[1];
        MID = pal[2];
        CYAN = pal[3];
        ICE = pal[4];
        BACK = pal[5];
        double held = waiting ? 0.0D : ChargeClient.localHeld();
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() / 2 + OFFSET_Y;
        int left = cx - WIDTH / 2;
        long ms = Util.getMillis();

        // Frame: navy outline, dark inside.
        g.fill(left - 2, y - 2, left + WIDTH + 2, y + 6, NAVY);
        g.fill(left - 1, y - 1, left + WIDTH + 1, y + 5, BACK);

        if (!waiting) {
            if (spec.charges()) {
                double power = spec.power(held);
                int filled = (int) Math.round(WIDTH * power);
                boolean full = power >= 1.0D;
                boolean flash = full && (ms / 90L) % 2L == 0L;
                g.fill(left, y, left + filled, y + 3, full ? (flash ? WHITE : ICE) : CYAN);
                g.fill(left, y, left + filled, y + 1, full ? WHITE : ICE);
                // Notches every quarter so the growth reads in steps.
                for (int i = 1; i < 4; i++) {
                    int x = left + WIDTH * i / 4;
                    g.fill(x, y, x + 1, y + 3, NAVY);
                }
            } else {
                float pulse = 0.5F + 0.5F * (float) Math.sin(ms / 160.0D);
                g.fill(left, y, left + WIDTH, y + 3, pulse > 0.5F ? MID : ROYAL);
                g.fill(left, y, left + WIDTH, y + 1, CYAN);
            }
            // Time left before it fires by itself.
            double left01 = 1.0D - Math.min(1.0D, held / spec.holdLimitTicks());
            int line = (int) Math.round(WIDTH * left01);
            g.fill(left, y + 4, left + line, y + 5, left01 < 0.25D && (ms / 120L) % 2L == 0L ? WHITE : ROYAL);
        }
        // No form name above the bar (Tin: text in the middle of the screen is noise).
    }

    /** Bar colours of a data-driven breath: outline, dark, cube, mid, light, translucent back. */
    private static int[] breathPalette(int form) {
        com.kimetsu.eternalnight.ability.breath.BreathElement el =
                com.kimetsu.eternalnight.ability.breath.BreathElement.ofSkill(form);
        if (el == null) {
            return WATER;
        }
        return new int[]{0xFF000000 | el.outline, 0xFF000000 | el.dark, 0xFF000000 | el.cube, 0xFF000000 | el.mid,
                0xFF000000 | el.light, 0xA0000000 | el.outline};
    }
}
