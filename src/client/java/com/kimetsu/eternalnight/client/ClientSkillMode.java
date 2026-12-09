package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.thread.ThreadArts;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.network.UseFormPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Client controller for breathing forms.
 *
 * <p>No mode toggle: with a learned art (breathing: a Nichirin blade in hand;
 * Thread: demon rules), number keys
 * {@code 1-9} cast form 1-9 right away ({@code 0} = form 10, {@code -} = form
 * 11). The key press is eaten by {@code HotbarKeyMixin} so the held item stays
 * put. Mouse buttons and the scroll wheel stay fully vanilla, so normal hits
 * always work.</p>
 *
 * <p>The client only sends a form id. Sword, cooldown and damage validation all
 * happen on the server.</p>
 */
public final class ClientSkillMode {

    public static final int FORM_COUNT = 11;

    private static final long CAST_GUARD_MS = 90L;

    private static int lastFormId = 1;
    private static long lastCastAt;
    private static long lastPressAt;

    private ClientSkillMode() {
    }

    // -------------------------------------------------------------------------
    // State
    // -------------------------------------------------------------------------

    /** True while the skill bar is live: art usable (any held item), no GUI open. */
    public static boolean isActive() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && client.screen == null && canUseSkills(client.player);
    }

    /** Last form the player pressed; highlighted on the skill bar. */
    public static int getSelectedFormId() {
        return lastFormId;
    }

    /** Milliseconds since the last number-key press, for the HUD flash. */
    public static long sinceLastPress() {
        return Util.getMillis() - lastPressAt;
    }

    // -------------------------------------------------------------------------
    // Casting
    // -------------------------------------------------------------------------

    /** A skill key went down (hold-and-release): highlight it on the skill bar. */
    public static void notePress(int formId) {
        if (SkillIds.isValid(formId)) {
            lastFormId = SkillIds.slot(formId);
            lastPressAt = Util.getMillis();
        }
    }

    /** Number key pressed: cast that form now. */
    public static boolean pressForm(Minecraft client, int formId) {
        if (!SkillIds.isValid(formId)) {
            return false;
        }
        lastFormId = SkillIds.slot(formId);
        lastPressAt = Util.getMillis();
        return tryCastById(client, formId);
    }

    public static boolean tryCastById(Minecraft client, int formId) {
        if (client.player == null || !SkillIds.isValid(formId)) {
            return false;
        }

        if (!canUseForm(client.player, formId)) {
            return false;
        }

        long now = Util.getMillis();
        if (now - lastCastAt < CAST_GUARD_MS) {
            return false;
        }

        if (ClientFormState.remaining(formId) > 0) {
            // The skill bar already shows the timer; just a soft dull click.
            ClientSfx.ui(KimetsuSounds.UI_DENY);
            return false;
        }

        lastCastAt = now;
        lastFormId = SkillIds.slot(formId);

        ClientPlayNetworking.send(new UseFormPayload(formId));
        if (!SkillIds.isThread(formId) && !SkillIds.isDemonArt(formId)) {
            client.player.swing(InteractionHand.MAIN_HAND);
        }

        // Immediate camera feedback; the server sends its own shake for the
        // actual impact.
        if (formId == 8) {
            CameraShake.shake(1.8F, 8);
        } else if (formId == 10) {
            CameraShake.shake(2.0F, 10);
        } else if (formId == 11) {
            CameraShake.shake(2.5F, 12);
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * A Nichirin sword in hand and not a demon. Only the sword-swing slash trail
     * (SlashVfx) uses it now: skill keys work with any item.
     */
    public static boolean isHoldingSword(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        return !mainHand.isEmpty() && mainHand.is(AbilityHandler.SWORDS) && !isDemon();
    }

    /**
     * The character's learned art ({@code water}, {@code thread}, {@code none}).
     * No character yet = none (nobody starts with an art). Empty from an old server = faction default.
     */
    public static String art() {
        var p = ClientProfile.get();
        if (!p.hasCharacter()) {
            return SkillArts.NONE;
        }
        if (p.art() == null || p.art().isEmpty()) {
            return isDemon() ? SkillArts.THREAD : SkillArts.WATER;
        }
        return p.art();
    }

    /**
     * True while the skill bar is shown: a learned art for the right faction
     * (breathing for slayers, Thread for demons). No art = no skills. Whether a
     * key actually casts is {@link #canUseForm} (breathing also needs a Nichirin blade).
     */
    public static boolean canUseSkills(Player player) {
        return switch (art()) {
            case SkillArts.THREAD -> isDemon();
            case SkillArts.WATER, SkillArts.FLAME -> !isDemon();
            default -> SkillIds.isBreathArt(art()) && SkillIds.isDemonArtName(art()) == isDemon();
        };
    }

    /** {@link #canUseSkills} for one skill id (the id must belong to the learned art). */
    public static boolean canUseForm(Player player, int formId) {
        if (SkillIds.isThread(formId)) {
            return SkillArts.THREAD.equals(art()) && isDemon() && ThreadArts.get(formId) != null;
        }
        return blockReason(player, formId) == null;
    }

    /**
     * Why this skill cannot cast now (a lang key for the action bar), or null when
     * it can. Same rules as the server's {@code AbilityHandler.canUseForm}:
     * breathing needs the art learned and a Nichirin blade (any color) in hand;
     * Thread is a demon art and keeps its own bare-hand rules.
     */
    public static String blockReason(Player player, int formId) {
        if (SkillIds.isThread(formId)) {
            if (!isDemon()) {
                return "kimetsu.form.thread.demon_only";
            }
            return SkillArts.THREAD.equals(art()) && ThreadArts.get(formId) != null ? null : "kimetsu.art.not_learned";
        }
        if (SkillIds.isDemonArt(formId)) {
            // Data-driven Blood Demon Art: demons only, bare hands (no blade needed).
            if (!isDemon()) {
                return "kimetsu.form.thread.demon_only";
            }
            return SkillIds.style(formId).equals(art())
                    && com.kimetsu.eternalnight.ability.breath.BreathData.get(formId) != null ? null : "kimetsu.art.not_learned";
        }
        if (isDemon()) {
            return "kimetsu.form.demon_cannot_breathe";
        }
        boolean known = SkillIds.isFlame(formId)
                ? SkillArts.FLAME.equals(art()) && com.kimetsu.eternalnight.ability.flame.FlameForms.get(formId) != null
                : SkillIds.isBreath(formId)
                ? SkillIds.style(formId).equals(art()) && com.kimetsu.eternalnight.ability.breath.BreathData.get(formId) != null
                : SkillArts.WATER.equals(art());
        if (!known) {
            return "kimetsu.art.not_learned";
        }
        return AbilityHandler.holdsNichirin(player) ? null : "kimetsu.form.requires_sword";
    }

    /** Skill id a key slot casts for this character's art, or 0 when the slot has no form. */
    public static int wire(int slot) {
        if (slot < 1) {
            return 0;
        }
        String art = art();
        if (SkillArts.THREAD.equals(art)) {
            int id = SkillIds.forSlot(slot, true);
            return ThreadArts.get(id) == null ? 0 : id;
        }
        if (SkillArts.FLAME.equals(art)) {
            int id = SkillIds.forArt(slot, art);
            return com.kimetsu.eternalnight.ability.flame.FlameForms.get(id) == null ? 0 : id;
        }
        if (SkillIds.isBreathArt(art)) {
            int id = SkillIds.forArt(slot, art);
            return slot <= 11 && com.kimetsu.eternalnight.ability.breath.BreathData.get(id) != null ? id : 0;
        }
        return SkillArts.WATER.equals(art) ? slot : 0;
    }

    /** The form behind a key slot (Water or Thread), or null. */
    public static BreathForm formAtSlot(int slot) {
        int id = wire(slot);
        if (id == 0) {
            return null;
        }
        return AbilityHandler.formOf(id);
    }

    public static boolean isDemon() {
        return Faction.DEMON.name().equals(ClientProfile.get().faction());
    }
}
