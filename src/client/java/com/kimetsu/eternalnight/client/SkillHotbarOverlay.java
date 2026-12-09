package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.client.ui.TaishoUi;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import net.minecraft.util.Mth;

import static com.kimetsu.eternalnight.client.ui.TaishoUi.*;

/**
 * Water Breathing skill bar, Taisho scroll style.
 *
 * <p>Sits at the bottom of the screen where the vanilla hotbar used to be (there
 * is no hotbar: see {@code client/inventory/InventoryHud}) while an art is
 * usable, whatever is in the hand slot. Each slot is
 * a form with its number key and kanji numeral: press the key and the form casts
 * at once. The last pressed form flashes in Water Breathing seigaiha waves, and
 * forms on cooldown fill with sumi ink that drains as they recover.</p>
 */
public final class SkillHotbarOverlay {

    private static final int FORM_COUNT = SkillBindings.KEY_COUNT;

    private static final int SLOT_W = 20;
    private static final int SLOT_H = 26;
    private static final int GAP = 2;
    private static final int PAD = 6;
    private static final int SEAL = 16;
    private static final int LEAD = PAD + SEAL + 6;

    private static final int PANEL_W = LEAD + FORM_COUNT * SLOT_W + (FORM_COUNT - 1) * GAP + PAD;
    private static final int PANEL_H = SLOT_H + 8;

    /** Gap under the bar at the bottom edge of the screen. */
    private static final int BOTTOM_GAP = 8;
    /** Room above the bar for the form name tag. */
    private static final int NAME_ROOM = 14;

    private static final long FLASH_MS = 450L;
    private static final long NAME_MS = 1600L;

    // Theme of the learned art (set each frame): Water = seigaiha blues, Thread = spider web silk on blood.
    private static boolean thread;
    private static String seal = "水";
    private static int cMid;
    private static int cMid2;
    private static int cDark;
    private static int cOutline;
    private static int cLight;
    private static int cCore;

    private SkillHotbarOverlay() {
    }

    /** Height from the screen bottom the bar and its name tag use; vitals sit above it. */
    public static int reservedHeight() {
        return BOTTOM_GAP + PANEL_H + NAME_ROOM;
    }

    private static void theme(boolean threadArt) {
        theme(threadArt, false);
    }

    private static void theme(boolean threadArt, boolean flameArt) {
        thread = threadArt;
        seal = threadArt ? "糸" : flameArt ? "炎" : "水";
        cMid = threadArt ? THREAD_RED : flameArt ? FLAME_MID : WATER_MID;
        cMid2 = threadArt ? THREAD_SILK_MID : flameArt ? FLAME_MID2 : WATER_MID2;
        cDark = threadArt ? THREAD_RED_DARK : flameArt ? FLAME_DARK : WATER_DARK;
        cOutline = threadArt ? THREAD_OUTLINE : flameArt ? FLAME_OUTLINE : WATER_OUTLINE;
        cLight = threadArt ? THREAD_SILK : flameArt ? FLAME_LIGHT : WATER_LIGHT;
        cCore = threadArt ? THREAD_CORE : flameArt ? FLAME_CORE : WATER_CORE;
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null || client.options.hideGui || client.font == null) {
            return;
        }

        String art = ClientSkillMode.art();
        if (SkillArts.NONE.equals(art)) {
            return; // no art learned: no skill bar
        }
        theme(SkillArts.THREAD.equals(art), SkillArts.FLAME.equals(art));
        com.kimetsu.eternalnight.ability.breath.BreathElement breath =
                com.kimetsu.eternalnight.ability.breath.BreathElement.ofArt(art);
        if (breath != null) {
            seal = breath.kanji;
            cMid = 0xFF000000 | breath.mid;
            cMid2 = 0xFF000000 | breath.cube;
            cDark = 0xFF000000 | breath.dark;
            cOutline = 0xFF000000 | breath.outline;
            cLight = 0xFF000000 | breath.light;
            cCore = 0xFF000000 | breath.core;
        }

        int guiW = graphics.guiWidth();
        int guiH = graphics.guiHeight();

        int x = (guiW - PANEL_W) / 2;
        int y = guiH - BOTTOM_GAP - PANEL_H;

        TaishoUi.scroll(graphics, x, y, PANEL_W, PANEL_H, 11);
        hanko(graphics, client.font, x + PAD, y + (PANEL_H - SEAL) / 2, SEAL, seal, 3);
        drawSlots(graphics, client.font, x + LEAD, y + 4);
        if (!thread && !(breath != null && breath.demon())
                && !com.kimetsu.eternalnight.ability.AbilityHandler.holdsNichirin(client.player)) {
            // Breathing without a Nichirin blade in hand: bar greyed out, keys will not cast.
            graphics.fill(x + LEAD - 2, y + 2, x + PANEL_W - 2, y + PANEL_H - 2, 0x90202020);
            graphics.drawCenteredString(client.font, "Hold a Nichirin sword", guiW / 2, y - 13, 0xFFE0C090);
            return;
        }
        drawFormName(graphics, client.font, guiW / 2, y - 13);
    }

    // -------------------------------------------------------------------------
    // Slots
    // -------------------------------------------------------------------------

    private static void drawSlots(GuiGraphics g, Font font, int left, int slotY) {
        int last = ClientSkillMode.getSelectedFormId();
        long since = ClientSkillMode.sinceLastPress();
        long millis = Util.getMillis();

        for (int i = 0; i < FORM_COUNT; i++) {
            int formId = SkillBindings.formAt(i);
            int sx = left + i * (SLOT_W + GAP);

            if (formId < 1 || ClientSkillMode.wire(formId) == 0) {
                // Key with no form bound (or no Thread form on that slot yet): blank, faded paper.
                washi(g, sx, slotY, SLOT_W, SLOT_H, i * 31, PAPER_DARK, PAPER_FIBER, PAPER_DARK);
                inkFrame(g, sx, slotY, SLOT_W, SLOT_H, 1, INK_FADE, i * 13);
                g.drawString(font, SkillBindings.keyLabel(i), sx + 2, slotY + 2, INK_FADE, false);
                continue;
            }

            BreathForm form = ClientSkillMode.formAtSlot(formId);
            int cooldown = ClientFormState.remaining(ClientSkillMode.wire(formId));
            boolean ready = cooldown <= 0;
            boolean isLast = formId == last;
            boolean flash = isLast && since < FLASH_MS;

            if (flash && ready || flash && since < 120L) {
                float t = 1.0F - since / (float) FLASH_MS;
                g.fill(sx - 2, slotY - 2, sx + SLOT_W + 2, slotY + SLOT_H + 2, withAlpha(cMid, (int) (0xA0 * t)));
                g.fillGradient(sx, slotY, sx + SLOT_W, slotY + SLOT_H, cDark, cOutline);
                if (thread) {
                    spiderWeb(g, sx + 1, slotY + 1, SLOT_W - 2, SLOT_H - 2,
                            withAlpha(cMid2, 0xC0), (int) (millis / 120L));
                } else {
                    seigaiha(g, sx + 1, slotY + 1, SLOT_W - 2, SLOT_H - 2, 5,
                            withAlpha(cMid2, 0xC0), (int) (millis / 90L));
                }
                inkFrame(g, sx, slotY, SLOT_W, SLOT_H, 2, INK, formId * 13);
            } else {
                washi(g, sx, slotY, SLOT_W, SLOT_H, formId * 31, PAPER_SHADE, PAPER_FIBER, PAPER_DARK);
                int frame = isLast ? cDark : (ready ? INK_SOFT : INK_FADE);
                inkFrame(g, sx, slotY, SLOT_W, SLOT_H, 1, frame, formId * 13);
            }

            boolean lit = flash && (ready || since < 120L);

            // Number key: the way to cast.
            g.drawString(font, SkillBindings.keyLabel(i), sx + 2, slotY + 2, lit ? cLight : INK_SOFT, false);

            // Kanji numeral.
            String kanji = numeral(formId);
            float scale = kanji.length() > 1 ? 1.0F : 1.5F;
            int ky = slotY + (kanji.length() > 1 ? 15 : 12);
            int kanjiColor = lit ? cCore : (ready ? INK : INK_FADE);
            text(g, font, kanji, sx + SLOT_W / 2.0F + 1, ky, scale, kanjiColor, true);

            if (!ready) {
                float fraction = form == null
                        ? 1.0F
                        : cooldown / (float) Math.max(1, form.cooldownTicks());
                int drain = Math.max(1, Math.round((SLOT_H - 2) * Mth.clamp(fraction, 0.0F, 1.0F)));

                // Sumi ink wash that drains as the form recovers.
                g.fill(sx + 1, slotY + 1, sx + SLOT_W - 1, slotY + 1 + drain, withAlpha(INK, 0xB8));
                g.fill(sx + 1, slotY + drain, sx + SLOT_W - 1, slotY + 1 + drain, INK_SOFT);
                String secs = (int) Math.ceil(cooldown / 20.0F) + "";
                g.drawCenteredString(font, secs, sx + SLOT_W / 2, slotY + 10, HANKO_LIGHT);
            }

            if (isLast) {
                brushStroke(g, sx + 1, slotY + SLOT_H + 1, SLOT_W - 2, 2, HANKO, formId);
            }
        }
    }

    /** Name tag of the form just pressed, fading out above the bar. */
    private static void drawFormName(GuiGraphics g, Font font, int cx, int y) {
        long since = ClientSkillMode.sinceLastPress();
        if (since >= NAME_MS) {
            return;
        }
        int alpha = since < NAME_MS - 400L ? 0xFF : (int) (0xFF * (NAME_MS - since) / 400.0F);
        if (alpha < 0x10) {
            return;
        }

        int formId = ClientSkillMode.getSelectedFormId();
        String label = numeral(formId) + "ノ型  "
                + Component.translatable(SkillIds.nameKey(ClientSkillMode.wire(formId) > 0 ? ClientSkillMode.wire(formId) : formId) + ".short").getString();
        int w = font.width(label) + 16;
        g.fill(cx - w / 2, y - 2, cx + w / 2, y + 10, withAlpha(PAPER, alpha * 0xE0 / 0xFF));
        g.fill(cx - w / 2, y - 2, cx - w / 2 + 2, y + 10, withAlpha(HANKO, alpha));
        g.fill(cx + w / 2 - 2, y - 2, cx + w / 2, y + 10, withAlpha(HANKO, alpha));
        g.drawString(font, label, cx - font.width(label) / 2, y, withAlpha(INK, alpha), false);
    }
}
