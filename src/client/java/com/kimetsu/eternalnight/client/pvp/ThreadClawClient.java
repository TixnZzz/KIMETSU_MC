package com.kimetsu.eternalnight.client.pvp;

import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.thread.ThreadArts;
import com.kimetsu.eternalnight.ability.thread.ThreadClawPayload;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.client.dash.DashClient;
import com.kimetsu.eternalnight.client.guard.GuardClient;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;

/**
 * Right click of a Thread demon with bare hands = one thread claw (the art's
 * basic attack). Left click stays a vanilla punch. Right click on a block is
 * left alone (doors, chests, buttons still work).
 *
 * <p>The client only asks; the server picks the target and decides the hit.
 * Clicks the server would drop (too soon, locked, not charged, guard up) are
 * not sent, so holding right click claws on rhythm.</p>
 */
public final class ThreadClawClient {

    private static final ThreadArts.Data DATA = new ThreadArts.Data("thread_claw");
    private static long lastClaw = Long.MIN_VALUE / 4;

    private ThreadClawClient() {
    }

    /** Claws are out: Thread art learned, demon, empty main hand. */
    public static boolean clawing(LocalPlayer player) {
        return player.getMainHandItem().isEmpty() && SkillArts.THREAD.equals(ClientSkillMode.art())
                && ClientSkillMode.isDemon();
    }

    /** {@code Minecraft.startUseItem} HEAD. True = this right click was the claw (skip vanilla use). */
    public static boolean onUse(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isSpectator() || !clawing(player)
                || (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK)) {
            return false;
        }
        if (GuardClient.localGuarding() || DashClient.localDashing()) {
            return true;
        }
        AbilityDefinition def = DATA.get();
        int interval = def == null ? 9 : def.ticks("combo.min_interval_ticks");
        long now = mc.level.getGameTime();
        if (now - lastClaw < interval || !ActionClient.meleeReady(player)) {
            return true;
        }
        lastClaw = now;
        ActionClient.noteMelee();
        player.resetAttackStrengthTicker();
        ClientPlayNetworking.send(ThreadClawPayload.INSTANCE);
        player.swing(InteractionHand.MAIN_HAND);
        PlayerAnimator.claw(player);
        return true;
    }

    public static void clear() {
        lastClaw = Long.MIN_VALUE / 4;
    }
}
