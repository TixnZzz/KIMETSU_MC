package com.kimetsu.eternalnight.inventory.mixin;

import com.kimetsu.eternalnight.inventory.WeaponSlot;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Number-key / F swaps in any container: a swap into the hand slot follows
 * {@link WeaponSlot#mayHold}, and swaps with the off hand are gone (no off-hand weapon).
 */
@Mixin(AbstractContainerMenu.class)
public abstract class ContainerSwapMixin {

    /** Vanilla's button index for the off-hand swap (F). */
    private static final int OFFHAND_BUTTON = 40;

    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void kimetsu$guardSwap(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        if (type != ClickType.SWAP) {
            return;
        }
        if (button == OFFHAND_BUTTON) {
            ci.cancel();
            return;
        }
        if (button == WeaponSlot.INDEX && slotId >= 0 && slotId < slots.size()) {
            Slot slot = slots.get(slotId);
            if (slot.hasItem() && !WeaponSlot.mayHold(slot.getItem())) {
                ci.cancel();
            }
        }
    }
}
