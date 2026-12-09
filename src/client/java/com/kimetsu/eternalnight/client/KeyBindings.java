package com.kimetsu.eternalnight.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;

import org.lwjgl.glfw.GLFW;

public final class KeyBindings {

    public static final KeyMapping.Category KIMETSU_CATEGORY =
            KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("kimetsu", "category"));

    /** Opens the character book (replaces the survival E inventory). */
    public static final KeyMapping CHARACTER_BOOK = new KeyMapping(
            "key.kimetsu.character_book",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            KIMETSU_CATEGORY
    );

    private KeyBindings() {
    }

    public static void register() {
        KeyBindingHelper.registerKeyBinding(CHARACTER_BOOK);
    }
}
