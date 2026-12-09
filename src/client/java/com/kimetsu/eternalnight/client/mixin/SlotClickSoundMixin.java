package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inventory slots (the book bag and every container): soft pick-up / put-down sounds. */
@Mixin(AbstractContainerScreen.class)
public abstract class SlotClickSoundMixin {

    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Unique
    private ItemStack kimetsu$carriedBefore = ItemStack.EMPTY;

    @Inject(method = "slotClicked", at = @At("HEAD"))
    private void kimetsu$before(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        kimetsu$carriedBefore = menu.getCarried().copy();
    }

    @Inject(method = "slotClicked", at = @At("TAIL"))
    private void kimetsu$after(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        if (slot == null) {
            return;
        }
        ItemStack now = menu.getCarried();
        if (type == ClickType.QUICK_MOVE || type == ClickType.SWAP) {
            ClientSfx.ui(KimetsuSounds.UI_SLOT_PLACE);
        } else if (kimetsu$carriedBefore.isEmpty() && !now.isEmpty()) {
            ClientSfx.ui(KimetsuSounds.UI_SLOT_PICK);
        } else if (!kimetsu$carriedBefore.isEmpty() && !ItemStack.matches(kimetsu$carriedBefore, now)) {
            ClientSfx.ui(KimetsuSounds.UI_SLOT_PLACE);
        }
    }
}
