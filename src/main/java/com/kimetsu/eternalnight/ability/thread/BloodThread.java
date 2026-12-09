package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.WaterVfx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thread 8, Blood Thread (both hands: nails cut the palm): the demon pays
 * {@code cost.health_fraction} of max HP; for {@code buff.ticks} every thread
 * turns blood red and cuts {@code buff.damage_mult} harder (thread forms and
 * claws). Clients draw red threads when the fx power carries +10.
 * Numbers: {@code thread/blood_thread.json}.
 */
public final class BloodThread {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("blood_thread");

    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    private BloodThread() {
    }

    public static boolean active(ServerPlayer player) {
        Long until = UNTIL.get(player.getUUID());
        return until != null && until > player.level().getGameTime();
    }

    public static double multiplier(ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        return def != null && active(player) ? def.num("buff.damage_mult") : 1.0D;
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        float cost = (float) (player.getMaxHealth() * def.num("cost.health_fraction"));
        player.setHealth(Math.max(1.0F, player.getHealth() - cost));
        UNTIL.put(player.getUUID(), level.getGameTime() + def.ticks("buff.ticks"));
        Vec3 look = HitShape.horizontalLook(player);
        ThreadArts.sendFx(level, player, def.form(), player.position(), look);
        KimetsuSounds.play(level, player, KimetsuSounds.BLOOD_BURST, 1.0F, 0.7F);
        KimetsuSounds.play(level, player, KimetsuSounds.BLOOD_CAST, 0.7F, 0.5F);
    }
}
