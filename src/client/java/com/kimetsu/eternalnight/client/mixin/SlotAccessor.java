package com.kimetsu.eternalnight.client.mixin;

import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the book screen move the player's inventory slots onto its pages. */
@Mixin(Slot.class)
public interface SlotAccessor {

    @Mutable
    @Accessor("x")
    void kimetsu$setX(int x);

    @Mutable
    @Accessor("y")
    void kimetsu$setY(int y);
}
