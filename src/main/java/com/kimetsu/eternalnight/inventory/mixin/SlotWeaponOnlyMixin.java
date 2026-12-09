package com.kimetsu.eternalnight.inventory.mixin;

import com.kimetsu.eternalnight.inventory.WeaponSlot;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hand slot's place rule ({@link WeaponSlot#mayHold}: any item), in every menu that shows the player inventory. */
@Mixin(Slot.class)
public abstract class SlotWeaponOnlyMixin {

    @Shadow
    @Final
    public Container container;

    @Shadow
    public abstract int getContainerSlot();

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void kimetsu$weaponOnly(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (WeaponSlot.isHandSlot(this.container, getContainerSlot()) && !WeaponSlot.mayHold(stack)) {
            cir.setReturnValue(false);
        }
    }
}
