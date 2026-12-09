package com.kimetsu.eternalnight.client.pvp;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.camera.CameraProfile;
import com.kimetsu.eternalnight.client.camera.SkillCamera;
import com.kimetsu.eternalnight.client.guard.GuardClient;
import com.kimetsu.eternalnight.client.pvp.mixin.MinecraftAttackInvoker;
import com.kimetsu.eternalnight.guard.GuardInputPayload;
import com.kimetsu.eternalnight.pvp.ActionConfig;
import com.kimetsu.eternalnight.pvp.ActionState;
import com.kimetsu.eternalnight.pvp.ActionStatePayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;

/**
 * Client side of the PvP action rules: a copy of the server lock (from
 * {@link ActionStatePayload}) for the HUD bar and the input gate, and the
 * melee input buffer.
 *
 * <p>The client never decides a hit. It only holds back clicks the server
 * would drop anyway and fires a held click on the first tick it would count,
 * so fast clicking turns into clean, on-rhythm swings instead of wasted ones.</p>
 */
public final class ActionClient implements ClientModInitializer {

    private static int kind;
    private static long lockEnd;
    private static int lockTotal;
    private static long skillEnd;
    private static int pendingForm;

    private static long meleeBufferedUntil = -1;
    private static long lastMelee = Long.MIN_VALUE / 4;
    private static boolean replaying;
    private static boolean wasLocked;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ActionStatePayload.TYPE, (payload, context) -> onState(context.client(), payload));
        ClientTickEvents.END_CLIENT_TICK.register(ActionClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                KIMETSUETERNALNIGHT.id("action_lock"), ActionHud::render);
    }

    // ------------------------------------------------------------------ state

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }

    private static void onState(Minecraft client, ActionStatePayload payload) {
        int previous = kind(now());
        long now = now();
        kind = payload.kind();
        lockEnd = now + payload.lockRemaining();
        lockTotal = payload.lockTotal();
        skillEnd = now + payload.skillWait();
        pendingForm = payload.pendingForm();

        // Skill camera: a stagger cut ends the cinematic move with a soft return, not a snap.
        if (previous == ActionState.Kind.SKILL.ordinal() && kind == ActionState.Kind.STAGGER.ordinal()
                && SkillCamera.isActive()) {
            SkillCamera.play(CameraProfile.builder().restBy(6));
        }
    }

    private static void clear() {
        kind = 0;
        lockEnd = 0;
        lockTotal = 0;
        skillEnd = 0;
        pendingForm = 0;
        meleeBufferedUntil = -1;
        wasLocked = false;
        lastMelee = Long.MIN_VALUE / 4; // next world's clock starts lower
        ThreadClawClient.clear();
        DemonBasicClient.clear();
    }

    public static int kind(long now) {
        return now < lockEnd ? kind : 0;
    }

    public static int kind() {
        return kind(now());
    }

    public static int lockRemaining() {
        return (int) Math.max(0L, lockEnd - now());
    }

    public static int lockTotal() {
        return lockTotal;
    }

    /** Ticks until a skill may start (lock + global cooldown / melee recovery). */
    public static int skillWait() {
        return (int) Math.max(0L, skillEnd - now());
    }

    public static int pendingForm() {
        return skillWait() > 0 ? pendingForm : 0;
    }

    public static boolean meleeBuffered() {
        return meleeBufferedUntil >= now();
    }

    // ------------------------------------------------------------------ melee gate + buffer

    /**
     * {@code Minecraft.startAttack} HEAD. True = hold this click back (it is
     * buffered if it would count within {@code melee.buffer_ticks}).
     * Mining (looking at a block) is never touched.
     */
    public static boolean holdAttack(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (replaying || player == null || player.isSpectator()
                || mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.BLOCK) {
            return false;
        }
        ActionConfig cfg = ActionConfig.get();
        int wait = ticksUntilMelee(player, cfg);
        if (wait <= 0) {
            if (mc.hitResult.getType() == HitResult.Type.ENTITY) {
                lastMelee = now();
            }
            meleeBufferedUntil = -1;
            return false;
        }
        if (wait <= cfg.meleeBufferTicks()) {
            meleeBufferedUntil = now() + cfg.meleeBufferTicks();
        }
        return true;
    }

    /** True when a melee hit (punch or thread claw) would count now. */
    public static boolean meleeReady(LocalPlayer player) {
        return ticksUntilMelee(player, ActionConfig.get()) <= 0;
    }

    /** A melee hit went out outside {@code startAttack} (thread claw on right click). */
    public static void noteMelee() {
        lastMelee = now();
        meleeBufferedUntil = -1;
    }

    /** Ticks until a melee click would count (0 = now). */
    private static int ticksUntilMelee(LocalPlayer player, ActionConfig cfg) {
        long now = now();
        int wait = lockRemaining();
        wait = (int) Math.max(wait, lastMelee + cfg.meleeMinIntervalTicks() - now);
        int charge = 0;
        while (charge <= 40 && player.getAttackStrengthScale(charge) + 1.0E-6 < cfg.meleeMinCharge()) {
            charge++;
        }
        return Math.max(wait, charge);
    }

    private static void tick(Minecraft mc) {
        ActionSelfTest.tick(mc);
        if (mc.player == null || mc.level == null) {
            return;
        }
        long now = now();

        if (meleeBufferedUntil >= 0) {
            if (now > meleeBufferedUntil || mc.screen != null || !mc.player.isAlive()) {
                meleeBufferedUntil = -1;
            } else if (ticksUntilMelee(mc.player, ActionConfig.get()) <= 0) {
                meleeBufferedUntil = -1;
                replaying = true;
                try {
                    ((MinecraftAttackInvoker) mc).kimetsu$startAttack();
                } finally {
                    replaying = false;
                }
                if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
                    lastMelee = now;
                }
            }
        }

        // Guard held through a lock: raise it the moment the lock ends
        // (the guard key only sends on change, and the server said no while locked).
        boolean locked = lockRemaining() > 0;
        if (wasLocked && !locked && mc.screen == null && mc.player.isAlive()
                && GuardClient.GUARD.isDown() && !GuardClient.localGuarding()) {
            ClientPlayNetworking.send(new GuardInputPayload(true));
        }
        wasLocked = locked;
    }
}
