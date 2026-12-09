package com.kimetsu.eternalnight.inventory.mixin;

import com.kimetsu.eternalnight.inventory.WeaponSlot;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No hotbar: the selected slot is always the hand slot, and loot never drops
 * into the hand (it goes to the bag instead).
 */
@Mixin(Inventory.class)
public abstract class InventoryWeaponSlotMixin {

    @ModifyVariable(method = "setSelectedSlot", at = @At("HEAD"), argsOnly = true)
    private int kimetsu$lockToHand(int slot) {
        return WeaponSlot.INDEX;
    }

    @Inject(method = "getFreeSlot", at = @At("RETURN"), cancellable = true)
    private void kimetsu$skipHand(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() != WeaponSlot.INDEX) {
            return;
        }
        Inventory self = (Inventory) (Object) this;
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (i != WeaponSlot.INDEX && self.getItem(i).isEmpty()) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }
}
