package com.kimetsu.eternalnight.ability.thread;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ThreadVfx;
import com.kimetsu.eternalnight.guard.GuardServer;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Basic attack of Thread Manipulation, on <b>right click</b> (left click stays
 * a plain vanilla punch). Part of the art: no art = no claws. Bare-handed
 * thread claws, a 4-step combo like the anime: left, right, left, both hands
 * crossing (finisher). The threads reach {@code reach.bonus} blocks further
 * than a fist.
 *
 * <p>The client sends {@link ThreadClawPayload}; the server picks the target
 * with its own ray (blocks stop it). One melee gate per claw, shared with the
 * punch, so claws and punches can not be stacked for faster damage. Numbers:
 * {@code thread/thread_claw.json}.</p>
 *
 * <p>Before: claws hooked the left-click attack ({@code AttackEntityCallback}),
 * which runs at {@code ServerPlayer.attack} HEAD next to the melee gate mixin.
 * When the gate ran first it used up the hit, the claw's own gate call then
 * saw "too soon", and the claw never landed.</p>
 */
public final class ThreadClaw {

    public static final ThreadArts.Data DATA = new ThreadArts.Data("thread_claw");

    private static final Map<UUID, long[]> COMBO = new HashMap<>(); // {last claw tick, step}

    private ThreadClaw() {
    }

    /** Thread art + demon + empty hand: the claws are out. */
    public static boolean clawing(ServerPlayer player) {
        return player.getMainHandItem().isEmpty() && SkillArts.knows(player, SkillArts.THREAD) && AbilityHandler.isDemon(player);
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ThreadClawPayload.TYPE, ThreadClawPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ThreadClawPayload.TYPE, (payload, context) ->
                context.server().execute(() -> claw(context.player())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> COMBO.remove(handler.player.getUUID()));
    }

    /** One right-click claw: swing (hit or miss), damage the first living thing on the ray. */
    public static void claw(ServerPlayer sp) {
        AbilityDefinition def = DATA.get();
        if (def == null || !sp.isAlive() || sp.isSpectator() || !clawing(sp) || GuardServer.isGuarding(sp)) {
            return;
        }
        ServerLevel level = (ServerLevel) sp.level();
        long now = level.getGameTime();
        long[] combo = COMBO.computeIfAbsent(sp.getUUID(), k -> new long[]{-1000L, 0L});
        if (now - combo[0] < def.ticks("combo.min_interval_ticks") || !ActionServer.gateMelee(sp)) {
            return;
        }
        int length = def.ticks("combo.length");
        int step = now - combo[0] <= def.ticks("combo.window_ticks") && combo[1] < length ? (int) combo[1] + 1 : 1;
        combo[0] = now;
        combo[1] = step;
        sp.resetAttackStrengthTicker();

        // Everyone near sees the claw swing (the caster already predicted it).
        ThreadArts.sendEvent(level, ThreadArts.FX_CLAW_SWING, sp.getId(), sp.position(), HitShape.horizontalLook(sp), step);

        boolean finisher = step == length;
        LivingEntity target = target(sp, def.num("reach.bonus"));
        if (target == null) {
            ThreadVfx.castSound(level, sp);
            return;
        }
        double kb = def.num(finisher ? "knockback.finisher" : "knockback");
        Vec3 push = ThreadArts.away(sp, target).scale(kb).add(0.0D, finisher ? 0.2D : 0.04D, 0.0D);
        ThreadArts.hit(level, sp, target, def.num("coefficient." + step), push);
        ThreadArts.sendEvent(level, ThreadArts.FX_CLAW, sp.getId(), ThreadArts.middle(target),
                HitShape.horizontalLook(sp), step);
        if (finisher) {
            ThreadVfx.cutSound(level, sp);
        } else {
            ThreadVfx.castSound(level, sp);
        }
    }

    /** First valid living target on the look ray, fist reach + {@code bonus}; blocks stop the threads. */
    private static LivingEntity target(ServerPlayer sp, double bonus) {
        double range = sp.entityInteractionRange() + bonus;
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0F);
        HitResult block = sp.level().clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(eye);
        Vec3 end = eye.add(look.scale(reach));
        AABB box = sp.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(sp, eye, end, box,
                e -> e instanceof LivingEntity living && e.isPickable() && HitShape.isValidTarget(sp, living),
                reach * reach);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }
}
