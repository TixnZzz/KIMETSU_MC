package com.kimetsu.eternalnight.client.pvp;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.breath.DemonBasicPayload;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.dash.DashClient;
import com.kimetsu.eternalnight.client.guard.GuardClient;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;

/**
 * Right click of a bare-handed demon with a Blood Demon Art = the art's basic
 * combo (server: {@code DemonBasic}). Right click on a block is left alone.
 * The server decides the step, hit and animation; the client only paces the
 * requests so holding right click attacks on rhythm.
 */
public final class DemonBasicClient {

    private static final int INTERVAL = 8;
    private static long last = Long.MIN_VALUE / 4;

    private DemonBasicClient() {
    }

    public static boolean active(LocalPlayer player) {
        return player.getMainHandItem().isEmpty() && ClientSkillMode.isDemon()
                && SkillIds.isDemonArtName(ClientSkillMode.art());
    }

    /** {@code Minecraft.startUseItem} HEAD. True = this right click was the basic attack (skip vanilla use). */
    public static boolean onUse(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isSpectator() || !active(player)
                || (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK)) {
            return false;
        }
        if (GuardClient.localGuarding() || DashClient.localDashing()) {
            return true;
        }
        long now = mc.level.getGameTime();
        if (now - last < INTERVAL || !ActionClient.meleeReady(player)) {
            return true;
        }
        last = now;
        ActionClient.noteMelee();
        player.resetAttackStrengthTicker();
        ClientPlayNetworking.send(DemonBasicPayload.INSTANCE);
        return true;
    }

    public static void clear() {
        last = Long.MIN_VALUE / 4;
    }
}
