package com.kimetsu.eternalnight.progression;

/**
 * KIMETSU Combat and Skill Balance v0.1 (from Stat.txt).
 *
 * <p>Every number for levels, stats and damage lives here, so balance passes
 * only touch this file. Shared by server (rules) and client (book display).</p>
 */
public final class StatBalance {

    // ---------------------------------------------------------------------
    // 1. Levels and stat points
    // ---------------------------------------------------------------------

    public static final int START_LEVEL = 1;
    public static final int MAX_LEVEL = 99;
    public static final int START_STAT = 10;
    public static final int POINTS_PER_LEVEL = 3;
    /** Above this, each point only counts {@link #OVER_SOFT_CAP_RATE}. */
    public static final int SOFT_CAP = 100;
    public static final int HARD_CAP = 150;
    public static final double OVER_SOFT_CAP_RATE = 0.35;
    public static final boolean STAT_RESET_ALLOWED = false;

    // ---------------------------------------------------------------------
    // XP (not in Stat.txt v0.1, placeholder curve)
    // ---------------------------------------------------------------------

    /** XP needed to go from {@code level} to {@code level + 1}. */
    public static int xpToNext(int level) {
        if (level >= MAX_LEVEL) {
            return 0;
        }
        return (int) Math.round(40 + 12.0 * level + 0.6 * level * level);
    }

    /** XP for killing a mob: half its max HP, at least 1. */
    public static int xpForMobKill(float maxHealth) {
        return Math.max(1, Math.round(maxHealth * 0.5F));
    }

    /** XP for defeating a player of the given level. */
    public static int xpForPlayerKill(int victimLevel) {
        return 50 + 10 * Math.max(1, victimLevel);
    }

    // ---------------------------------------------------------------------
    // 2. Power formulas (sheet scale)
    // ---------------------------------------------------------------------

    /** Applies the soft cap: points above 100 count 35%. */
    public static double effective(int raw) {
        if (raw <= SOFT_CAP) {
            return raw;
        }
        return SOFT_CAP + (Math.min(raw, HARD_CAP) - SOFT_CAP) * OVER_SOFT_CAP_RATE;
    }

    /** 2.1 Physical Power = Weapon Base + STR x 0.35 + TEC x 0.10. */
    public static double physicalPower(double weaponBase, int str, int tec) {
        return weaponBase + effective(str) * 0.35 + effective(tec) * 0.10;
    }

    /** 2.2 Breathing Power = 10 + STR x 0.20 + TEC x 0.45. */
    public static double breathingPower(int str, int tec) {
        return 10 + effective(str) * 0.20 + effective(tec) * 0.45;
    }

    /** 2.3 Blood Demon Art Power = 10 + STR x 0.10 + TEC x 0.55. */
    public static double bloodArtPower(int str, int tec) {
        return 10 + effective(str) * 0.10 + effective(tec) * 0.55;
    }

    // 2.4 Damage pipeline.
    public static final double PVP_MULTIPLIER = 0.85;
    public static final double PVE_MULTIPLIER = 1.00;
    public static final double MAX_ARMOR_REDUCTION = 0.30;
    public static final double LEVEL_ADJUST_MIN = 0.85;
    public static final double LEVEL_ADJUST_MAX = 1.15;
    public static final double ACTIVE_SKILL_CAP = 0.30;
    public static final double ULTIMATE_SKILL_CAP = 0.38;

    /** Raw Damage = Skill Power x Skill Multiplier. */
    public static double rawDamage(double skillPower, double skillMultiplier) {
        return skillPower * skillMultiplier;
    }

    /**
     * Final Damage = Raw x (1 - Armor Reduction) x PvP/PvE x Level Adjustment,
     * then clamped to the per-hit cap of the target's max HP.
     */
    public static double finalDamage(double raw, double armorReduction, boolean pvp,
                                     int attackerLevel, int targetLevel,
                                     double targetMaxHp, boolean ultimate) {
        double armor = Math.max(0, Math.min(MAX_ARMOR_REDUCTION, armorReduction));
        double damage = raw * (1 - armor) * (pvp ? PVP_MULTIPLIER : PVE_MULTIPLIER)
                * levelAdjustment(attackerLevel, targetLevel);
        double cap = targetMaxHp * (ultimate ? ULTIMATE_SKILL_CAP : ACTIVE_SKILL_CAP);
        return Math.min(damage, cap);
    }

    /** 1.00 at equal level, +-1% per level gap, clamped to 0.85-1.15. */
    public static double levelAdjustment(int attackerLevel, int targetLevel) {
        double value = 1.0 + (attackerLevel - targetLevel) * 0.01;
        return Math.max(LEVEL_ADJUST_MIN, Math.min(LEVEL_ADJUST_MAX, value));
    }

    // ---------------------------------------------------------------------
    // Minecraft mapping (how sheet stats touch vanilla attributes)
    // ---------------------------------------------------------------------
    // Damage: swords are weak and equal on purpose (RPG style), stats carry
    // the hit. Melee bonus = Physical Power (without weapon) x MC_DAMAGE_SCALE.
    // Fresh character: 2 (sword) + 1.1 = about 3. STR 100: about 11.
    // HP and speed bonuses count only points above START_STAT.

    /** Attack damage of every standard Nichirin sword (special swords: later). */
    public static final float SWORD_BASE_DAMAGE = 2.0F;
    /** Sheet damage to Minecraft damage. */
    public static final double MC_DAMAGE_SCALE = 0.25;
    /** HP per VIT point. VIT 100 = +18 HP (9 hearts). */
    public static final double HP_PER_VIT = 0.20;
    /** Movement speed per AGI point (multiplier of base). AGI 100 = +13.5%. */
    public static final double MOVE_PER_AGI = 0.0015;
    /** Attack speed per AGI point. AGI 100 = +0.36 (vanilla base 4.0). */
    public static final double ATTACK_SPEED_PER_AGI = 0.004;
    /** Max stamina per STA point (stamina system not live yet). */
    public static final double STAMINA_BASE = 100;
    public static final double STAMINA_PER_STA = 2.0;

    public static double bonusAttackDamage(int str, int tec) {
        return physicalPower(0, str, tec) * MC_DAMAGE_SCALE;
    }

    public static double bonusMaxHealth(int vit) {
        return (effective(vit) - START_STAT) * HP_PER_VIT;
    }

    public static double bonusMoveSpeed(int agi) {
        return (effective(agi) - START_STAT) * MOVE_PER_AGI;
    }

    public static double bonusAttackSpeed(int agi) {
        return (effective(agi) - START_STAT) * ATTACK_SPEED_PER_AGI;
    }

    public static double maxStamina(int sta) {
        return STAMINA_BASE + (effective(sta) - START_STAT) * STAMINA_PER_STA;
    }

    private StatBalance() {
    }
}
