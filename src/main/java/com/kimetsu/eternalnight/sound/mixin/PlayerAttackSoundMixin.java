package com.kimetsu.eternalnight.sound.mixin;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.sound.SfxConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * With a Nichirin blade in hand, the vanilla attack sounds in {@code Player.attack}
 * become KIMETSU cuts: sweep/strong = hit, crit = crit, weak = light hit, the
 * sprint knockback "thwack" is dropped (the cut already carries it). The swing
 * whoosh itself is played per client when the combo cut starts
 * ({@code client/sound/ClientSfx.swing}), so a miss is just the whoosh.
 */
@Mixin(Player.class)
public abstract class PlayerAttackSoundMixin {

    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void kimetsu$swordHitSound(Level level, Entity except, double x, double y, double z, SoundEvent event,
                                       SoundSource source, float volume, float pitch, Operation<Void> original) {
        Player self = (Player) (Object) this;
        if (!SfxConfig.get().replaceVanillaSwordSounds() || !AbilityHandler.holdsNichirin(self)) {
            original.call(level, except, x, y, z, event, source, volume, pitch);
            return;
        }
        SoundEvent mine;
        if (event == SoundEvents.PLAYER_ATTACK_SWEEP || event == SoundEvents.PLAYER_ATTACK_STRONG) {
            mine = KimetsuSounds.SWORD_HIT;
        } else if (event == SoundEvents.PLAYER_ATTACK_CRIT) {
            mine = KimetsuSounds.SWORD_HIT_CRIT;
        } else if (event == SoundEvents.PLAYER_ATTACK_WEAK || event == SoundEvents.PLAYER_ATTACK_NODAMAGE) {
            mine = KimetsuSounds.SWORD_HIT_LIGHT;
        } else if (event == SoundEvents.PLAYER_ATTACK_KNOCKBACK) {
            return;
        } else {
            original.call(level, except, x, y, z, event, source, volume, pitch);
            return;
        }
        float v = KimetsuSounds.volume(mine, 1.0F);
        if (v > 0.0F) {
            original.call(level, except, x, y, z, mine, source, v, KimetsuSounds.pitch(mine, 1.0F, level.random));
        }
    }
}
