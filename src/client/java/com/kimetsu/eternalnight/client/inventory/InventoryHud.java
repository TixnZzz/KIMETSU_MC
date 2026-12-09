package com.kimetsu.eternalnight.client.inventory;

import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.SkillHotbarOverlay;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * HUD without a hotbar.
 *
 * <p>The vanilla hotbar is gone (the hand slot lives in the character book).
 * The skill bar takes its place at the bottom of the screen, and the vanilla
 * vitals (hearts, armour, food, air, mount, XP and the action bar) slide to
 * sit right above it: up while the skill bar shows, down into the old hotbar
 * room while it does not. The held-item name never shows (the hand slot only
 * changes in the book). The swap-hands key (F) does nothing: there is no
 * off-hand weapon.</p>
 */
public final class InventoryHud {

    /** Vanilla hotbar height the vitals were laid out above. */
    private static final int VANILLA_HOTBAR = 22;

    private static final ResourceLocation[] VITALS = {
            // Hearts, armour and the XP level live in the top-left plate (client/hud/VitalsHud).
            VanillaHudElements.FOOD_BAR,
            VanillaHudElements.AIR_BAR,
            VanillaHudElements.MOUNT_HEALTH,
            VanillaHudElements.INFO_BAR,
            VanillaHudElements.OVERLAY_MESSAGE,
    };

    private InventoryHud() {
    }

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> (graphics, deltaTracker) -> {
            if (skillBarShown()) {
                SkillHotbarOverlay.render(graphics, deltaTracker);
            }
        });
        HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP,
                original -> (graphics, deltaTracker) -> { });

        for (ResourceLocation id : VITALS) {
            HudElementRegistry.replaceElement(id, original -> (graphics, deltaTracker) -> {
                int shift = vitalsShift();
                graphics.pose().pushMatrix();
                graphics.pose().translate(0.0F, shift);
                original.render(graphics, deltaTracker);
                graphics.pose().popMatrix();
            });
        }

        // After the vitals loop: its replacements of the info bar must wrap this shift.
        com.kimetsu.eternalnight.client.hud.VitalsHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(InventoryAutoShot::tick);

        // No off hand: eat the swap key before vanilla reads it this tick.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            while (client.options.keySwapOffhand.consumeClick()) {
                // swallowed
            }
        });
    }

    /** True while the skill bar is drawn (a learned art and a usable hand). */
    public static boolean skillBarShown() {
        return ClientSkillMode.isActive() && !SkillArts.NONE.equals(ClientSkillMode.art());
    }

    /** Vertical offset for the vanilla vitals (negative = up). */
    private static int vitalsShift() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !skillBarShown()) {
            return VANILLA_HOTBAR;
        }
        return -(SkillHotbarOverlay.reservedHeight() - VANILLA_HOTBAR);
    }
}
