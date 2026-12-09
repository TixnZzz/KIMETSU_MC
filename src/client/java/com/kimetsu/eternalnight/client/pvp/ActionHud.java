package com.kimetsu.eternalnight.client.pvp;

import com.kimetsu.eternalnight.pvp.ActionState;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small action bar under the crosshair (below the vanilla attack indicator):
 * how long the current move holds you, and what is queued.
 *
 * <ul>
 *   <li>Blue = locked in a skill. Red = staggered. Grey = global cooldown /
 *       melee recovery (melee free, next skill not yet).</li>
 *   <li>Number on the right = buffered form that fires when the bar ends.</li>
 *   <li>Dot on the left = a buffered sword click.</li>
 * </ul>
 * Per-form cooldowns stay on the skill bar (SkillHotbarOverlay).
 */
public final class ActionHud {

    private static final int WIDTH = 24;
    private static final int OFFSET_Y = 15;

    private static final int BACK = 0x90101418;
    private static final int SKILL = 0xFF5CC4F0;
    private static final int STAGGER = 0xFFE0483C;
    private static final int RECOVER = 0xFFA8A8A8;
    private static final int TEXT = 0xFFE8F6FF;

    private ActionHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        int lock = ActionClient.lockRemaining();
        int wait = ActionClient.skillWait();
        boolean melee = ActionClient.meleeBuffered();
        int pending = ActionClient.pendingForm();
        if (lock <= 0 && wait <= 0 && !melee) {
            return;
        }
        if (ActionClient.kind() == ActionState.Kind.CHARGE.ordinal()) {
            return; // holding a form: the charge bar (client/charge/ChargeHud) shows it
        }

        float partial = delta.getGameTimeDeltaPartialTick(false);
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() / 2 + OFFSET_Y;
        int left = cx - WIDTH / 2;

        if (lock > 0 || wait > 0) {
            g.fill(left - 1, y - 1, left + WIDTH + 1, y + 2, BACK);
            int total = Math.max(1, Math.max(ActionClient.lockTotal(), wait));
            float shown = Math.max(0.0F, Math.max(lock, wait) - partial);
            int filled = Math.round(WIDTH * Math.min(1.0F, shown / total));
            int color = lock <= 0 ? RECOVER
                    : ActionClient.kind() == ActionState.Kind.STAGGER.ordinal() ? STAGGER : SKILL;
            g.fill(left, y, left + filled, y + 1, color);
        }
        if (pending > 0) {
            g.drawString(mc.font, Integer.toString(pending), left + WIDTH + 4, y - 3, TEXT, true);
        }
        if (melee) {
            g.fill(left - 5, y - 1, left - 3, y + 1, TEXT);
        }
    }
}
