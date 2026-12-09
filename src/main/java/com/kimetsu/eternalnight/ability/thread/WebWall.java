package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Thread 6, Web Wall (two hands spread): a flat net of threads stands
 * {@code wall.distance} in front. It catches projectiles from others, and
 * anyone pushing through is slowed and cut once. Defence skill.
 * Numbers: {@code thread/web_wall.json}.
 */
public final class WebWall {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("web_wall");

    private WebWall() {
    }

    /** Bottom centre of the wall (client and server). */
    public static Vec3 center(AbilityDefinition def, Vec3 feet, Vec3 look) {
        return feet.add(look.scale(def.num("wall.distance")));
    }

    public static void cast(ServerLevel level, ServerPlayer player) {
        AbilityDefinition def = DATA.get();
        if (def == null) {
            return;
        }
        Vec3 look = HitShape.horizontalLook(player);
        Vec3 right = ThreadArts.right(look);
        Vec3 center = center(def, player.position(), look);
        ThreadArts.sendFx(level, player, def.form(), center, look);
        ThreadVfx.cageRise(level, center);

        double halfW = def.num("wall.width") * 0.5D;
        double height = def.num("wall.height");
        double halfD = def.num("wall.depth") * 0.5D;
        AABB area = new AABB(center, center).inflate(halfW + 1.0D, 0.0D, halfW + 1.0D).expandTowards(0.0D, height + 0.5D, 0.0D);
        Set<UUID> cut = new HashSet<>();
        int life = def.ticks("wall.life_ticks");
        int every = Math.max(1, def.ticks("wall.tick_interval"));
        for (int t = 0; t <= life; t += every) {
            ThreadArts.zone(level, player, t, () -> {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (!HitShape.isValidTarget(player, target) || !inside(target.position(), center, look, right,
                            halfW, height, halfD + target.getBbWidth() * 0.5D)) {
                        continue;
                    }
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, def.ticks("slow.ticks"),
                            def.ticks("slow.amplifier"), false, true, true));
                    if (cut.add(target.getUUID())) {
                        ThreadArts.hit(level, player, target, def.num("coefficient"), null);
                    }
                }
                for (Projectile shot : level.getEntitiesOfClass(Projectile.class, area)) {
                    if (shot.getOwner() == player || !inside(shot.position(), center, look, right, halfW, height, halfD + 0.4D)) {
                        continue;
                    }
                    level.sendParticles(ParticleTypes.CRIT, shot.getX(), shot.getY(), shot.getZ(), 6, 0.1D, 0.1D, 0.1D, 0.2D);
                    shot.discard();
                }
            });
        }
    }

    private static boolean inside(Vec3 p, Vec3 center, Vec3 look, Vec3 right, double halfW, double height, double halfD) {
        Vec3 off = p.subtract(center);
        return Math.abs(off.dot(look)) <= halfD && Math.abs(off.dot(right)) <= halfW && off.y > -0.5D && off.y < height;
    }
}
