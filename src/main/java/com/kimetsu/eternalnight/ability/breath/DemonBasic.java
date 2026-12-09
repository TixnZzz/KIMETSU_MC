package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.anim.PlayerAnimSync;
import com.kimetsu.eternalnight.guard.GuardServer;
import com.kimetsu.eternalnight.pvp.ActionServer;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Basic attack of every Blood Demon Art, on <b>right click</b> with bare hands
 * (like Thread's claws): a 4-step combo in the art's own way of fighting,
 * Akaza's straight shockwave punches, Daki's obi lashes, Gyutaro's thrown
 * sickles, Doma's fan cuts ... Each step is a small data form
 * ({@code ability/<art>/basic_<n>.json}, id base + 95 + n, written by
 * {@code tools/bda/gen_bda_data.py}) run on the breath step engine, so hitbox,
 * damage (DamagePipeline.bloodArt) and VFX (BdaFx) are the same as the skills.
 * One melee gate per step, shared with the punch.
 */
public final class DemonBasic {

    private static final int STEPS = 4;
    private static final int WINDOW = 26;
    private static final Map<UUID, long[]> COMBO = new HashMap<>(); // {last tick, step}

    private DemonBasic() {
    }

    /** Art id when this player's right click is a demon basic attack, else null. */
    public static String art(ServerPlayer player) {
        String art = SkillArts.artOf(player);
        return art != null && SkillIds.isDemonArtName(art) && player.getMainHandItem().isEmpty()
                && AbilityHandler.isDemon(player) ? art : null;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(DemonBasicPayload.TYPE, DemonBasicPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DemonBasicPayload.TYPE, (payload, context) ->
                context.server().execute(() -> attack(context.player())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> COMBO.remove(handler.player.getUUID()));
    }

    static void attack(ServerPlayer sp) {
        String art = art(sp);
        if (art == null || !sp.isAlive() || sp.isSpectator() || GuardServer.isGuarding(sp)) {
            return;
        }
        ServerLevel level = (ServerLevel) sp.level();
        long now = level.getGameTime();
        long[] combo = COMBO.computeIfAbsent(sp.getUUID(), k -> new long[]{-1000L, 0L});
        int step = now - combo[0] <= WINDOW && combo[1] < STEPS ? (int) combo[1] + 1 : 1;
        BreathData.Spec spec = BreathData.get(SkillIds.demonBasic(art, step));
        if (spec == null) {
            return;
        }
        int interval = (int) Math.round(spec.num("interval", 9.0D));
        if (now - combo[0] < interval || !ActionServer.gateMelee(sp)) {
            return;
        }
        combo[0] = now;
        combo[1] = step;
        sp.resetAttackStrengthTicker();
        PlayerAnimSync.playOnce(sp, "skill." + art + "_b" + step);
        BreathEngine.cast(level, sp, spec, 0.0F);
    }
}
