package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.progression.Progression;
import com.kimetsu.eternalnight.progression.StatBalance;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Server side of the damage pipeline: reads stats from the profiles and hands
 * the numbers to {@link DamageMath}. No character = starting stats.
 */
public final class DamagePipeline {

    private DamagePipeline() {
    }

    public static float breathing(ServerPlayer attacker, LivingEntity target, double coefficient) {
        return breathing(attacker, target, coefficient, false);
    }

    /** {@code ultimate} = ultimate damage cap (Flame 9 Rengoku). */
    public static float breathing(ServerPlayer attacker, LivingEntity target, double coefficient, boolean ultimate) {
        return breathing(attacker, target, coefficient, ultimate, true);
    }

    /**
     * {@code pveCap} false: the per-hit % of max HP cap only applies against players
     * (Flame Breathing: heavy hits on mobs, PvP stays capped).
     */
    public static float breathing(ServerPlayer attacker, LivingEntity target, double coefficient, boolean ultimate,
                                  boolean pveCap) {
        Optional<CharacterProfile> own = Progression.find(attacker);
        int str = own.map(p -> p.strength).orElse(StatBalance.START_STAT);
        int tec = own.map(p -> p.technique).orElse(StatBalance.START_STAT);
        int level = own.map(p -> p.level).orElse(StatBalance.START_LEVEL);

        boolean pvp = target instanceof ServerPlayer;
        int targetLevel = level;
        if (target instanceof ServerPlayer victim) {
            targetLevel = Progression.find(victim).map(p -> p.level).orElse(StatBalance.START_LEVEL);
        }

        double capHp = pvp || pveCap ? target.getMaxHealth() : Double.MAX_VALUE;
        return (float) DamageMath.breathing(str, tec, coefficient, pvp, level, targetLevel, capHp, ultimate);
    }

    /** Demon Blood Demon Art hit (Thread forms). */
    public static float bloodArt(ServerPlayer attacker, LivingEntity target, double coefficient) {
        return bloodArt(attacker, target, coefficient, false);
    }

    public static float bloodArt(ServerPlayer attacker, LivingEntity target, double coefficient, boolean ultimate) {
        Optional<CharacterProfile> own = Progression.find(attacker);
        int str = own.map(p -> p.strength).orElse(StatBalance.START_STAT);
        int tec = own.map(p -> p.technique).orElse(StatBalance.START_STAT);
        int level = own.map(p -> p.level).orElse(StatBalance.START_LEVEL);
        boolean pvp = target instanceof ServerPlayer;
        int targetLevel = level;
        if (target instanceof ServerPlayer victim) {
            targetLevel = Progression.find(victim).map(p -> p.level).orElse(StatBalance.START_LEVEL);
        }
        return (float) DamageMath.bloodArt(str, tec, coefficient, pvp, level, targetLevel, target.getMaxHealth(), ultimate);
    }
}
