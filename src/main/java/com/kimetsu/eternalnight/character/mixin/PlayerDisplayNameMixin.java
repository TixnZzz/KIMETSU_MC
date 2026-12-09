package com.kimetsu.eternalnight.character.mixin;

import com.kimetsu.eternalnight.character.AppearanceSync;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Everyone sees the character name, never the account name: chat, death
 * messages and the name tag all read {@code getDisplayName()}. The style
 * (team colour, hover, click) of the original name is kept.
 */
@Mixin(Player.class)
public abstract class PlayerDisplayNameMixin {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void kimetsu$characterName(CallbackInfoReturnable<Component> cir) {
        String name = AppearanceSync.nameOf((Player) (Object) this);
        if (name != null && !name.isEmpty()) {
            Component original = cir.getReturnValue();
            cir.setReturnValue(Component.literal(name).withStyle(original.getStyle()));
        }
    }
}
