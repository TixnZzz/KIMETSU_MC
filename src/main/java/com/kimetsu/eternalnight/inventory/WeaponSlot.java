package com.kimetsu.eternalnight.inventory;

import com.kimetsu.eternalnight.ability.AbilityHandler;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The hand slot: KIMETSU has no hotbar.
 *
 * <p>Inventory slot {@link #INDEX} is the only "held" slot. The selected slot
 * is locked to it ({@code InventoryWeaponSlotMixin}), so whatever sits in the
 * hand slot is the main-hand item on both sides, renders in the hand, deals
 * melee damage and syncs to other players like any held item. Players equip a
 * weapon by dragging it onto the hand slot in the character book (I); only
 * {@link #isWeapon weapons} may be placed there, and picked-up loot never lands
 * in it.</p>
 *
 * <p>Read-only API for other systems (scabbard, combat): use
 * {@link #get(Player)} / {@link #hasSword(Player)} instead of reading hotbar
 * slots.</p>
 */
public final class WeaponSlot {

    /** Inventory index of the hand slot (also the locked selected slot). */
    public static final int INDEX = 0;

    private WeaponSlot() {
    }

    /** Items allowed in the hand slot: Nichirin swords and any sword. */
    public static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(AbilityHandler.SWORDS) || stack.is(ItemTags.SWORDS));
    }

    /**
     * Items the hand slot accepts: anything. Weapons, scrolls, blocks, food; skills
     * cast whatever is held. Loot still never lands here by itself
     * ({@code InventoryWeaponSlotMixin}), so the hand only changes when the player
     * puts something in it.
     */
    public static boolean mayHold(ItemStack stack) {
        return !stack.isEmpty();
    }

    /** The equipped weapon, or {@link ItemStack#EMPTY}. */
    public static ItemStack get(Player player) {
        return player.getInventory().getItem(INDEX);
    }

    /** True when a Nichirin (kimetsu:swords) blade is in the hand slot. */
    public static boolean hasSword(Player player) {
        ItemStack stack = get(player);
        return !stack.isEmpty() && stack.is(AbilityHandler.SWORDS);
    }

    /** True for the hand slot of a player inventory. */
    public static boolean isHandSlot(Object container, int containerSlot) {
        return container instanceof Inventory && containerSlot == INDEX;
    }
}
