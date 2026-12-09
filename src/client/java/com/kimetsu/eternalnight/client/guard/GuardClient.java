package com.kimetsu.eternalnight.client.guard;

import com.kimetsu.eternalnight.client.CameraShake;
import com.kimetsu.eternalnight.client.KeyBindings;
import com.kimetsu.eternalnight.client.anim.PlayerAnimator;
import com.kimetsu.eternalnight.guard.GuardFxPayload;
import com.kimetsu.eternalnight.guard.GuardInputPayload;
import com.kimetsu.eternalnight.guard.GuardStatePayload;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import org.lwjgl.glfw.GLFW;

/**
 * Client entry of the guard: key, intent packet, local prediction, state and
 * VFX receivers. The server decides; the client only predicts its own pose so
 * the guard comes up on the key press, not one round trip later.
 */
public final class GuardClient implements ClientModInitializer {

    public static final KeyMapping GUARD = new KeyMapping(
            "key.kimetsu.guard",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            KeyBindings.KIMETSU_CATEGORY);

    private static boolean sentDown;

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(GUARD);

        ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE, (payload, context) -> {
            Entity entity = context.client().level == null ? null : context.client().level.getEntity(payload.entityId());
            if (entity != null) {
                GuardAnimLayer.setStance(entity, payload.stance());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(GuardFxPayload.TYPE, (payload, context) -> onFx(context.client(), payload));

        ClientTickEvents.END_CLIENT_TICK.register(GuardClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            sentDown = false;
            GuardAnimLayer.clear();
            GuardVfx.clear();
        });
        GuardVfx.register();

        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            // Dev: hold/release the guard from a script (tools/anim/make_guard_shot.py).
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                    ClientCommandManager.literal("kguard")
                            .then(ClientCommandManager.literal("down").executes(ctx -> {
                                devHeld = true;
                                return 1;
                            }))
                            .then(ClientCommandManager.literal("up").executes(ctx -> {
                                devHeld = false;
                                return 1;
                            }))));
        }
    }

    private static boolean devHeld;

    /** True while the local player's guard is up (predicted or confirmed). */
    public static boolean localGuarding() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && GuardAnimLayer.stance(mc.player.getId()) != GuardStatePayload.NONE;
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        boolean down = (GUARD.isDown() || devHeld) && client.screen == null && client.player.isAlive();
        if (down != sentDown) {
            sentDown = down;
            ClientPlayNetworking.send(new GuardInputPayload(down));
            // Prediction: the server answers with the real stance either way.
            int stance = !down ? GuardStatePayload.NONE
                    : PlayerAnimator.holdsSword(client.player) ? GuardStatePayload.SWORD : GuardStatePayload.FIST;
            GuardAnimLayer.setStance(client.player, stance);
        }
    }

    private static void onFx(Minecraft client, GuardFxPayload fx) {
        if (client.level == null) {
            return;
        }
        Entity entity = client.level.getEntity(fx.entityId());
        if (entity != null) {
            GuardAnimLayer.onHit(entity, fx.kind());
        }
        boolean self = client.player != null && entity == client.player;
        boolean firstPerson = self && client.options.getCameraType().isFirstPerson();
        GuardVfx.spawn(fx, firstPerson);
        if (self) {
            boolean perfect = fx.kind() == GuardFxPayload.PERFECT;
            CameraShake.shake(perfect ? 1.2F : 0.5F, perfect ? 6 : 4);
        }
    }
}
