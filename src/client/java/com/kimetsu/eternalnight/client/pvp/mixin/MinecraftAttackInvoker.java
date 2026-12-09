package com.kimetsu.eternalnight.client.pvp.mixin;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the melee buffer fire a held click through the normal vanilla path. */
@Mixin(Minecraft.class)
public interface MinecraftAttackInvoker {

    @Invoker("startAttack")
    boolean kimetsu$startAttack();

    /** A real right click (dev scripts: thread claw). */
    @Invoker("startUseItem")
    void kimetsu$startUseItem();
}
