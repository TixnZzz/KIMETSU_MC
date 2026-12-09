package com.kimetsu.eternalnight.item;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Water Breathing talisman.
 *
 * <p>Right click to enter the Water Breathing state: balanced, water-oriented
 * utility with no direct damage. The effect window is short and the cooldown is
 * longer than the window, so the talisman cannot be kept active permanently.</p>
 */
public class WaterBreathingTalismanItem extends Item {

    private static final int BREATH_DURATION_TICKS = 20 * 30;
    private static final int COOLDOWN_TICKS = 20 * 60;

    public WaterBreathingTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(
            Level level,
            Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        applyBreath(level, player);
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        player.swing(hand, true);

        return InteractionResult.SUCCESS;
    }

    private void applyBreath(Level level, Player player) {
        player.addEffect(new MobEffectInstance(
                MobEffects.WATER_BREATHING,
                BREATH_DURATION_TICKS,
                0,
                false,
                true,
                true
        ));

        player.addEffect(new MobEffectInstance(
                MobEffects.DOLPHINS_GRACE,
                BREATH_DURATION_TICKS,
                0,
                false,
                true,
                true
        ));

        player.addEffect(new MobEffectInstance(
                MobEffects.SPEED,
                BREATH_DURATION_TICKS,
                0,
                false,
                true,
                true
        ));

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.SPLASH,
                    player.getX(),
                    player.getY() + 0.9D,
                    player.getZ(),
                    40,
                    0.6D,
                    0.9D,
                    0.6D,
                    0.2D
            );

            serverLevel.sendParticles(
                    ParticleTypes.BUBBLE,
                    player.getX(),
                    player.getY() + 0.4D,
                    player.getZ(),
                    24,
                    0.5D,
                    1.0D,
                    0.5D,
                    0.05D
            );
        }

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                KimetsuSounds.WATER_SPLASH,
                SoundSource.PLAYERS,
                1.0F,
                1.2F
        );

        player.displayClientMessage(
                Component.translatable(
                        "item.kimetsu-eternal-night.water_breathing_talisman.activated"
                ),
                true
        );
    }
}
