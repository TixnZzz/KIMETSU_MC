package com.kimetsu.eternalnight.client.dash;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.KeyBindings;
import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.client.charge.ChargeClient;
import com.kimetsu.eternalnight.client.guard.GuardClient;
import com.kimetsu.eternalnight.client.pvp.ActionClient;
import com.kimetsu.eternalnight.client.sheath.SheathClient;
import com.kimetsu.eternalnight.dash.DashConfig;
import com.kimetsu.eternalnight.dash.DashFxPayload;
import com.kimetsu.eternalnight.dash.DashInputPayload;
import com.kimetsu.eternalnight.dash.DashState;
import com.kimetsu.eternalnight.dash.DashStatePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

import org.lwjgl.glfw.GLFW;

/**
 * Client side of the dash (Q, replaces "drop item" outside screens).
 *
 * <p>On the key press the client checks the same rules the server will
 * (mirror of the charges, guard, skill lock, held form), then moves the
 * player at once (prediction), plays the pose, sound, VFX and camera, and
 * sends the intent. The server answers with accepted / refused; a refused
 * dash stops the move. Other players see it from {@link DashFxPayload}.</p>
 *
 * <p>Dropping items still works inside the inventory screen (hover + Q, or
 * drag the item out of the window).</p>
 */
public final class DashClient implements ClientModInitializer {

    public static final KeyMapping DASH = new KeyMapping(
            "key.kimetsu.dash",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Q,
            KeyBindings.KIMETSU_CATEGORY);

    private static final DashState LOCAL = new DashState();
    private static int seq;

    // Local predicted move.
    private static int moveTick = -1;
    private static double dirX;
    private static double dirZ;
    private static double scale;
    private static boolean air;
    private static int pendingSeq = -1;
    private static int lastDir;

    /** Game time (ticks) of the local dash start, for camera and hand curves. */
    private static long startTick = Long.MIN_VALUE / 2;

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(DASH);
        ClientPlayNetworking.registerGlobalReceiver(DashStatePayload.TYPE, (payload, context) -> onState(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(DashFxPayload.TYPE, (payload, context) -> onFx(context.client(), payload));
        ClientTickEvents.START_CLIENT_TICK.register(DashClient::drive);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            LOCAL.reset();
            moveTick = -1;
            pendingSeq = -1;
            DashVfx.clear();
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                KIMETSUETERNALNIGHT.id("dash_charges"), DashHud::render);
        DashVfx.register();
        DashConfig.get();

        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            // Dev: dash from a script (tools/anim/make_dash_shot.py): /kdash <forward> <strafe>
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                    ClientCommandManager.literal("kdash")
                            // Real key path: a Q press through KeyboardHandler (dash, and no drop).
                            .then(ClientCommandManager.literal("keyq").executes(ctx -> {
                                devKeyQ = true;
                                return 1;
                            }))
                            // Cheat check: 5 raw dash packets at once, no client-side rules.
                            .then(ClientCommandManager.literal("raw").executes(ctx -> {
                                for (int i = 0; i < 5; i++) {
                                    seq = (seq + 1) & 0xFF;
                                    ClientPlayNetworking.send(new DashInputPayload(seq, 1, 0));
                                }
                                return 1;
                            }))
                            // Server counters + the main hand, to the log.
                            .then(ClientCommandManager.literal("stats").executes(ctx -> {
                                Minecraft mc = Minecraft.getInstance();
                                KIMETSUETERNALNIGHT.LOGGER.info("[dash] stats accepted={} refused={} dodged={} hand={} charges={} pos={}",
                                        com.kimetsu.eternalnight.dash.DashServer.accepted,
                                        com.kimetsu.eternalnight.dash.DashServer.refused,
                                        com.kimetsu.eternalnight.dash.DashServer.dodged,
                                        mc.player == null ? "-" : mc.player.getMainHandItem(),
                                        charges(), mc.player == null ? "-" : mc.player.position());
                                return 1;
                            }))
                            .then(ClientCommandManager.argument("forward", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-1, 1))
                                    .then(ClientCommandManager.argument("strafe", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-1, 1))
                                            .executes(ctx -> {
                                                devQueued = new int[]{
                                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "forward"),
                                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "strafe")};
                                                return 1;
                                            })))));
        }
    }

    private static int[] devQueued;
    private static boolean devKeyQ;

    // ------------------------------------------------------------------ input

    /** The dash key went down (from {@code KeyboardDashMixin}, no screen open). */
    public static void press(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        Input keys = player.input.keyPresses;
        int forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
        int strafe = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
        start(mc, player, forward, strafe);
    }

    private static void start(Minecraft mc, LocalPlayer player, int forward, int strafe) {
        DashConfig cfg = DashConfig.get();
        if (!canDash(player)) {
            return;
        }
        if (forward == 0 && strafe == 0) {
            forward = cfg.noInputBack() ? -1 : 1;
        }
        long now = player.level().getGameTime();
        boolean ground = player.onGround();
        if (LOCAL.request(now, ground, cfg) != DashState.Result.OK) {
            return;
        }
        seq = (seq + 1) & 0xFF;
        pendingSeq = seq;
        ClientPlayNetworking.send(new DashInputPayload(seq, forward, strafe));

        double[] dir = DashFxPayload.worldDir(forward, strafe, player.getYRot());
        dirX = dir[0];
        dirZ = dir[1];
        air = !ground;
        scale = cfg.scaleFor(forward, strafe, air);
        moveTick = 0;
        startTick = now;
        lastDir = DashFxPayload.dirOf(forward, strafe);
        boolean sword = PlayerAnimator.holdsSword(player) && SheathClient.bladeInHand(player);

        PlayerAnimator.play(player, DashFxPayload.clip(lastDir, sword));
        ClientSfx.at(player, KimetsuSounds.DASH, 1.0F, 1.0F);
        DashVfx.dash(player, player.position(), dirX, dirZ, ground, true);
    }

    /** Same checks as the server, so a refused dash is rare. */
    private static boolean canDash(LocalPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !player.isPassenger() && !player.isFallFlying() && !player.isSwimming()
                && !player.isUsingItem() && !player.getAbilities().flying
                && !GuardClient.localGuarding()
                && ActionClient.kind() == 0
                && ChargeClient.localForm() == 0
                && !localDashing();
    }

    /** Body lock of the local dash (melee gate, skill keys). */
    public static boolean localDashing() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && LOCAL.locked(mc.player.level().getGameTime(), DashConfig.get());
    }

    // ------------------------------------------------------------------ move

    /** Start of the client tick, before the player moves: set this tick's dash speed. */
    private static void drive(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            moveTick = -1;
            return;
        }
        if (devKeyQ && mc.screen == null) {
            devKeyQ = false;
            long window = mc.getWindow().handle();
            ((com.kimetsu.eternalnight.client.dash.mixin.KeyboardHandlerInvoker) mc.keyboardHandler).kimetsu$keyPress(window, GLFW.GLFW_PRESS, new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_Q, 0, 0));
            ((com.kimetsu.eternalnight.client.dash.mixin.KeyboardHandlerInvoker) mc.keyboardHandler).kimetsu$keyPress(window, GLFW.GLFW_RELEASE, new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_Q, 0, 0));
        }
        if (devQueued != null && mc.screen == null) {
            int[] q = devQueued;
            devQueued = null;
            start(mc, player, q[0], q[1]);
        }
        if (player.onGround()) {
            LOCAL.landed();
        }
        DashConfig cfg = DashConfig.get();
        if (moveTick < 0) {
            return;
        }
        if (moveTick >= cfg.moveTicks() || !player.isAlive() || (moveTick > 0 && player.horizontalCollision)) {
            finish(player, cfg);
            return;
        }
        double speed = cfg.speedAt(moveTick, scale);
        Vec3 v = player.getDeltaMovement();
        // In the air the dash hangs (no fall) so it reads as a dodge, not a jump.
        double y = air ? Math.max(0.0D, v.y) * 0.3D : v.y;
        player.setDeltaMovement(dirX * speed, y, dirZ * speed);
        moveTick++;
    }

    private static void finish(LocalPlayer player, DashConfig cfg) {
        moveTick = -1;
        // Keep a little speed out of the dash, and flow into a sprint if forward is held.
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x * 0.35D, v.y, v.z * 0.35D);
        if (lastDir == DashFxPayload.FORWARD && player.input.keyPresses.forward() && !player.isUsingItem()) {
            player.setSprinting(true);
        }
    }

    // ------------------------------------------------------------------ server

    private static void onState(Minecraft mc, DashStatePayload payload) {
        if (mc.player == null) {
            return;
        }
        long now = mc.player.level().getGameTime();
        if (!payload.accepted() && payload.seq() == pendingSeq && moveTick >= 0) {
            // Refused: stop the predicted move where it is.
            moveTick = -1;
            Vec3 v = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(v.x * 0.2D, v.y, v.z * 0.2D);
            LOCAL.reset();
            startTick = Long.MIN_VALUE / 2;
        }
        if (payload.seq() == pendingSeq) {
            pendingSeq = -1;
        }
        // Keep the lock and interval from the prediction; take the charges from the server.
        LOCAL.set(payload.charges(), payload.rechargeRemaining(), now, DashConfig.get());
    }

    private static void onFx(Minecraft mc, DashFxPayload fx) {
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(fx.entityId());
        if (fx.kind() == DashFxPayload.DODGE) {
            DashVfx.dodge(entity, new Vec3(fx.x(), fx.y(), fx.z()));
            return;
        }
        if (entity == null || entity == mc.player) {
            return;
        }
        PlayerAnimator.play(entity, DashFxPayload.clip(fx.dir(), fx.sword()));
        DashVfx.dash(entity, new Vec3(fx.x(), fx.y(), fx.z()), fx.dirX(), fx.dirZ(), entity.onGround(), false);
    }

    // ------------------------------------------------------------------ views

    /** Seconds since the local dash started (camera, first-person hand); large when none. */
    public static float sinceStart(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 99.0F;
        }
        return (mc.player.level().getGameTime() - startTick + partialTick) / 20.0F;
    }

    /** Last local dash direction ({@link DashFxPayload#FORWARD} ...). */
    public static int lastDir() {
        return lastDir;
    }

    public static int charges() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : LOCAL.charges(mc.player.level().getGameTime(), DashConfig.get());
    }

    public static float rechargeProgress(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 1.0F;
        }
        DashConfig cfg = DashConfig.get();
        int left = LOCAL.rechargeRemaining(mc.player.level().getGameTime(), cfg);
        return left <= 0 ? 1.0F : 1.0F - Math.max(0.0F, left - partial) / cfg.rechargeTicks();
    }
}
