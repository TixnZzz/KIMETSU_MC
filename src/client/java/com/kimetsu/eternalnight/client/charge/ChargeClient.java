package com.kimetsu.eternalnight.client.charge;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.charge.ChargeFxPayload;
import com.kimetsu.eternalnight.charge.ChargeInputPayload;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.client.ClientFormState;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.anim.ChargeAnimLayer;
import com.kimetsu.eternalnight.client.guard.GuardClient;
import com.kimetsu.eternalnight.client.pvp.ActionClient;
import com.kimetsu.eternalnight.client.vfx.DragonHeadFx;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side of hold-and-release breathing forms.
 *
 * <p>Skill key down: if a form could start now, the body takes the form's
 * hold pose at once (predicted) and the server is told
 * ({@link ChargeInputPayload#START}); otherwise the press waits while the key
 * stays down (or, released early, goes out as a normal buffered press). Key
 * up: the normal {@code use_form} is sent and the form fires. The server
 * times the hold; holding past the limit makes it fire by itself.</p>
 *
 * <p>Holding does not make a form stronger, except Dead Calm, whose ring and
 * HUD bar grow with the charge ({@link ChargeSpec#charges()}).</p>
 */
public final class ChargeClient implements ClientModInitializer {

    /** One player holding a form, as this client sees it. */
    public record Hold(int form, double startTick) {
    }

    private static final Map<Integer, Hold> HOLDS = new HashMap<>();

    // Local key state.
    private static int holdForm;
    private static int holdKey = -1;
    private static long window;
    private static int pendingForm;
    private static int pendingKey = -1;
    private static long retryAt;
    /** Key whose hold already fired (auto-release): ignored until it comes up. */
    private static int spentKey = -1;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ChargeFxPayload.TYPE, (payload, context) -> onFx(context.client(), payload));
        ClientTickEvents.END_CLIENT_TICK.register(ChargeClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                KIMETSUETERNALNIGHT.id("charge_bar"), ChargeHud::render);
        ChargeWorldFx.register();
        DragonHeadFx.register();
        com.kimetsu.eternalnight.client.vfx.SigilFx.register();
        com.kimetsu.eternalnight.client.vfx.ThreadFx.register();
    }

    // ------------------------------------------------------------------ time

    static double now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0.0D : mc.level.getGameTime();
    }

    static double nowPartial() {
        Minecraft mc = Minecraft.getInstance();
        return now() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    // ------------------------------------------------------------------ queries

    public static Map<Integer, Hold> holds() {
        return HOLDS;
    }

    /** Form the local player holds (predicted or confirmed), or 0. */
    public static int localForm() {
        return holdForm;
    }

    /** Ticks the local player has held (fractional), or -1. */
    public static double localHeld() {
        Minecraft mc = Minecraft.getInstance();
        if (holdForm == 0 || mc.player == null) {
            return -1.0D;
        }
        Hold hold = HOLDS.get(mc.player.getId());
        return hold == null ? -1.0D : Math.max(0.0D, nowPartial() - hold.startTick());
    }

    /** A press that waits for the current move to end (shown dim on the HUD). */
    public static int pendingForm() {
        return pendingForm;
    }

    // ------------------------------------------------------------------ keys (HotbarKeyMixin)

    public static void keyDown(Minecraft mc, long glfwWindow, int key, int formId) {
        if (mc.player == null || holdForm != 0 || key == spentKey) {
            return;
        }
        window = glfwWindow;
        ClientSkillMode.notePress(formId);
        ChargeSpec spec = ChargeRules.spec(formId);
        if (spec == null || ClientFormState.remaining(formId) > 0) {
            ClientSkillMode.tryCastById(mc, formId); // casts now, or the soft "not ready" click
            return;
        }
        if (canStart(mc, formId)) {
            start(mc, formId, key);
        } else {
            pendingForm = formId;
            pendingKey = key;
        }
    }

    public static void keyUp(Minecraft mc, int key, int formId) {
        if (key == spentKey) {
            spentKey = -1;
            return;
        }
        if (pendingForm == formId && pendingKey == key) {
            pendingForm = 0;
            pendingKey = -1;
            ClientSkillMode.tryCastById(mc, formId); // late press: the server buffers it
            return;
        }
        if (holdForm == formId && holdKey == key) {
            release(mc);
        }
    }

    private static boolean canStart(Minecraft mc, int formId) {
        return mc.player != null && mc.screen == null && mc.player.isAlive()
                && ClientSkillMode.canUseForm(mc.player, formId)
                && ClientFormState.remaining(formId) == 0
                && ActionClient.skillWait() == 0 && ActionClient.lockRemaining() == 0
                && !GuardClient.localGuarding()
                && now() >= retryAt;
    }

    private static void start(Minecraft mc, int formId, int key) {
        holdForm = formId;
        holdKey = key;
        pendingForm = 0;
        pendingKey = -1;
        HOLDS.put(mc.player.getId(), new Hold(formId, now()));
        ChargeAnimLayer.hold(mc.player, formId);
        ClientPlayNetworking.send(new ChargeInputPayload(formId, ChargeInputPayload.START));
    }

    private static void release(Minecraft mc) {
        int form = holdForm;
        endLocal(mc);
        if (!ClientSkillMode.tryCastById(mc, form)) {
            ClientPlayNetworking.send(new ChargeInputPayload(form, ChargeInputPayload.CANCEL));
        }
    }

    private static void cancel(Minecraft mc) {
        int form = holdForm;
        endLocal(mc);
        if (mc.player != null) {
            ChargeAnimLayer.stop(mc.player);
        }
        ClientPlayNetworking.send(new ChargeInputPayload(form, ChargeInputPayload.CANCEL));
    }

    private static void endLocal(Minecraft mc) {
        holdForm = 0;
        holdKey = -1;
        if (mc.player != null) {
            HOLDS.remove(mc.player.getId());
            // The pose stays until the release clip arrives (ChargeAnimLayer).
            ChargeAnimLayer.stop(mc.player);
        }
    }

    private static boolean keyStillDown(int key) {
        if (key == ChargeAutoTest.DEV_KEY) {
            return ChargeAutoTest.devKeyDown;
        }
        return key >= 0 && window != 0L && GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    // ------------------------------------------------------------------ network

    private static void onFx(Minecraft mc, ChargeFxPayload payload) {
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(payload.casterId());
        boolean local = mc.player != null && payload.casterId() == mc.player.getId();
        if (local) {
            if (!payload.active()) {
                if (holdForm == payload.formId()) {
                    // Refused or broken (stagger, sword lost): drop the hold. Still held? Try again shortly.
                    int key = holdKey;
                    endLocal(mc);
                    if (keyStillDown(key)) {
                        pendingForm = payload.formId();
                        pendingKey = key;
                        retryAt = (long) now() + 6;
                    }
                }
                return;
            }
            if (holdForm == payload.formId()) {
                HOLDS.put(payload.casterId(), new Hold(payload.formId(), now() - payload.charged()));
            }
            return;
        }
        if (payload.active()) {
            HOLDS.put(payload.casterId(), new Hold(payload.formId(), now() - payload.charged()));
            if (entity != null) {
                ChargeAnimLayer.hold(entity, payload.formId());
            }
        } else {
            HOLDS.remove(payload.casterId());
            if (entity != null) {
                ChargeAnimLayer.stop(entity);
            }
        }
    }

    /** A form was cast by this entity (fx event or its skill clip): its hold is over. */
    public static void onCast(int casterId) {
        HOLDS.remove(casterId);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && casterId == mc.player.getId() && holdForm != 0) {
            // Fired by the server at the hold limit while the key is still down.
            spentKey = holdKey;
            holdForm = 0;
            holdKey = -1;
        }
    }

    // ------------------------------------------------------------------ tick

    private static void tick(Minecraft mc) {
        ChargeAutoTest.tick(mc);
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (holdForm == 0) {
            ClientSfx.chargeBar(-1.0D);
        }
        if (holdForm != 0) {
            ChargeSpec spec = ChargeRules.spec(holdForm);
            double held = localHeld();
            ClientSfx.chargeBar(spec != null && spec.charges() && spec.maxTicks() > 0 ? held / spec.maxTicks() : -1.0D);
            if (mc.screen != null || !mc.player.isAlive() || !ClientSkillMode.canUseForm(mc.player, holdForm)) {
                cancel(mc);
            } else if (!keyStillDown(holdKey)) {
                release(mc); // the key-up went to a screen or was missed
            } else if (spec != null && held > spec.holdLimitTicks() + 10) {
                spentKey = holdKey; // the server should have fired it; stop waiting
                endLocal(mc);
            }
        }
        if (pendingForm != 0) {
            if (mc.screen != null || !mc.player.isAlive()) {
                pendingForm = 0;
                pendingKey = -1;
            } else if (!keyStillDown(pendingKey)) {
                int form = pendingForm;
                pendingForm = 0;
                pendingKey = -1;
                ClientSkillMode.tryCastById(mc, form);
            } else if (canStart(mc, pendingForm)) {
                start(mc, pendingForm, pendingKey);
            }
        }
        if (spentKey >= 0 && !keyStillDown(spentKey)) {
            spentKey = -1;
        }
        // Forget remote holds that never got an end (left view, packet lost).
        double now = now();
        HOLDS.entrySet().removeIf(entry -> {
            ChargeSpec spec = ChargeRules.spec(entry.getValue().form());
            int limit = spec == null ? 80 : spec.holdLimitTicks();
            boolean stale = now - entry.getValue().startTick() > limit + 20
                    || mc.level.getEntity(entry.getKey()) == null;
            if (stale && mc.level.getEntity(entry.getKey()) != null) {
                ChargeAnimLayer.stop(mc.level.getEntity(entry.getKey()));
            }
            return stale && entry.getKey() != mc.player.getId();
        });
        ChargeWorldFx.tick(mc);
    }

    private static void clear() {
        HOLDS.clear();
        holdForm = 0;
        holdKey = -1;
        pendingForm = 0;
        pendingKey = -1;
        spentKey = -1;
        ChargeAnimLayer.clear();
        DragonHeadFx.clear();
    }
}
