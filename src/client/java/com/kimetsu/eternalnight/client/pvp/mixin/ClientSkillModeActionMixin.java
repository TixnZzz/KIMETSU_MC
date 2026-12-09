package com.kimetsu.eternalnight.client.pvp.mixin;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.pvp.ActionClient;
import com.kimetsu.eternalnight.pvp.ActionConfig;
import com.llamalad7.mixinextras.injector.WrapWithCondition;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skill keys and the action lock, without editing ClientSkillMode:
 * a press long before the lock ends is not sent (soft click, like a form on
 * cooldown); a press inside the buffer window is sent (the server queues it)
 * but does not swing the sword over the running move.
 */
@Mixin(ClientSkillMode.class)
public abstract class ClientSkillModeActionMixin {

    @Inject(method = "tryCastById", at = @At("HEAD"), cancellable = true)
    private static void kimetsu$skillLock(Minecraft client, int formId, CallbackInfoReturnable<Boolean> cir) {
        if (client.player != null && ActionClient.skillWait() > ActionConfig.get().skillBufferTicks()) {
            ClientSfx.ui(KimetsuSounds.UI_DENY, 0.8F, 0.9F);
            cir.setReturnValue(false);
        }
    }

    @WrapWithCondition(method = "tryCastById", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V"))
    private static boolean kimetsu$noSwingWhenQueued(LocalPlayer player, InteractionHand hand) {
        return ActionClient.skillWait() <= 0;
    }
}
