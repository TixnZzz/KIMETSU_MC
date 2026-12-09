package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.SkillBindings;
import com.kimetsu.eternalnight.client.charge.ChargeClient;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.input.KeyEvent;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skill keys cast the learned art's forms, whatever is held.
 *
 * <p>The 11 skill keys are {@code 1-9}, {@code 0} and {@code -}. Which form a
 * key casts comes from {@link SkillBindings} (set in the book's Skills tab).
 * A bound key is cancelled at the head of {@link KeyboardHandler#keyPress} so
 * the hotbar slot never changes. Unbound keys stay vanilla.</p>
 */
@Mixin(KeyboardHandler.class)
public abstract class HotbarKeyMixin {

    @Shadow
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void kimetsu$castFormKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        Minecraft client = this.minecraft;

        if (client == null || client.player == null || client.screen != null) {
            return;
        }

        int key = keyFor(client.options, event);
        // Slot -> skill id for this character's art: Water 1..11, or Thread 101..111.
        int formId = ClientSkillMode.wire(SkillBindings.formAt(key));
        if (formId < 1) {
            return;
        }

        // No hotbar any more (inventory rework): the number keys belong to the skills,
        // whatever is held. If the form is blocked (wrong faction, not learned, or a
        // breathing form without a Nichirin blade), say why instead of doing nothing.
        ci.cancel();
        String blocked = ClientSkillMode.blockReason(client.player, formId);
        if (blocked != null) {
            if (action == GLFW.GLFW_PRESS) {
                client.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(blocked), true);
            }
            return;
        }

        // Hold and release: key down = hold the form's pose, key up = cast
        // (client/charge/ChargeClient). Repeats are swallowed.
        if (action == GLFW.GLFW_PRESS) {
            ChargeClient.keyDown(client, window, event.key(), formId);
        } else if (action == GLFW.GLFW_RELEASE) {
            ChargeClient.keyUp(client, event.key(), formId);
        }
    }

    /** Skill key index 0-10 for this key event, or -1. */
    private static int keyFor(Options options, KeyEvent event) {
        for (int i = 0; i < options.keyHotbarSlots.length && i < 9; i++) {
            if (options.keyHotbarSlots[i].matches(event)) {
                return i;
            }
        }
        if (event.key() == GLFW.GLFW_KEY_0) {
            return 9;
        }
        if (event.key() == GLFW.GLFW_KEY_MINUS) {
            return 10;
        }
        return -1;
    }
}
