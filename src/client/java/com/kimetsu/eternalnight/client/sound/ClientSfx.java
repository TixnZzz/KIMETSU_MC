package com.kimetsu.eternalnight.client.sound;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.sound.SfxConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/**
 * Client-only plays: UI (not positional) and sounds every client makes for
 * itself (the combo whoosh runs per client from {@code swinging}). Same mix
 * numbers as the server ({@link SfxConfig}).
 */
public final class ClientSfx {

    private static final RandomSource RANDOM = RandomSource.create();
    private static int chargeStep = -1;

    private ClientSfx() {
    }

    /** UI sound: plain, not in the world. */
    public static void ui(SoundEvent event) {
        ui(event, 1.0F, 1.0F);
    }

    public static void ui(SoundEvent event, float volume, float pitch) {
        float v = KimetsuSounds.volume(event, volume);
        if (v <= 0.0F) {
            return;
        }
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(event, KimetsuSounds.pitch(event, pitch, RANDOM), Math.min(1.0F, v)));
    }

    /** In the world at an entity, heard only by this client. */
    public static void at(Entity entity, SoundEvent event, float volume, float pitch) {
        float v = KimetsuSounds.volume(event, volume);
        if (v <= 0.0F || entity.level() == null) {
            return;
        }
        entity.level().playLocalSound(entity.getX(), entity.getY() + 1.0D, entity.getZ(), event, SoundSource.PLAYERS,
                v, KimetsuSounds.pitch(event, pitch, RANDOM), false);
    }

    /** Sword combo cut {@code step} (1..3) starts on {@code player}: the whoosh. A miss is just this. */
    public static void swing(Entity player, int step) {
        boolean heavy = step >= 3;
        at(player, heavy ? KimetsuSounds.SWORD_SWING_HEAVY : KimetsuSounds.SWORD_SWING, 1.0F,
                heavy ? 1.0F : 1.0F + 0.06F * (step - 1));
    }

    /**
     * Charge bar UI: a soft tick at each of N even steps while it fills, then the
     * "full" cue. {@code fraction} = held / full; negative = no charge running.
     */
    public static void chargeBar(double fraction) {
        if (fraction < 0.0D) {
            chargeStep = -1;
            return;
        }
        int ticks = SfxConfig.get().chargeTicks();
        int step = fraction >= 1.0D ? ticks + 1 : (int) Math.floor(fraction * (ticks + 1));
        if (chargeStep < 0) {
            chargeStep = Math.min(step, 0);
        }
        while (chargeStep < step) {
            chargeStep++;
            if (chargeStep > ticks) {
                ui(KimetsuSounds.UI_CHARGE_FULL);
            } else {
                ui(KimetsuSounds.UI_CHARGE_TICK, 1.0F, 0.85F + 0.15F * chargeStep);
            }
        }
    }
}
