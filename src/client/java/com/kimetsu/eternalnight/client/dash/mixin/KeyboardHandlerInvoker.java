package com.kimetsu.eternalnight.client.dash.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Dev only (/kdash keyq): feed a key through the real keyboard path. */
@Mixin(KeyboardHandler.class)
public interface KeyboardHandlerInvoker {

    @Invoker("keyPress")
    void kimetsu$keyPress(long window, int action, KeyEvent event);
}
