package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.ability.ArtScrollPayload;
import com.kimetsu.eternalnight.item.ArtScrollItem;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Inventory side of the art scroll: a plain right click (empty cursor) on a scroll
 * in one of the player's own slots asks the server to read it, instead of picking
 * half the stack up. Works in survival, creative and the KIMETSU book screen.
 */
public final class ArtScrollClient {

    private ArtScrollClient() {
    }

    public static boolean tryRead(Slot slot, int button, ClickType type) {
        Minecraft mc = Minecraft.getInstance();
        if (slot == null || button != 1 || type != ClickType.PICKUP || mc.player == null) {
            return false;
        }
        if (!(slot.container instanceof Inventory) || !mc.player.containerMenu.getCarried().isEmpty()) {
            return false;
        }
        ItemStack stack = slot.getItem();
        if (!(stack.getItem() instanceof ArtScrollItem)) {
            return false;
        }
        ClientPlayNetworking.send(new ArtScrollPayload(slot.getContainerSlot()));
        return true;
    }
}
