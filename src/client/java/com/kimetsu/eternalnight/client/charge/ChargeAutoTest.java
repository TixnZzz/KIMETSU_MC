package com.kimetsu.eternalnight.client.charge;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.pvp.ActionClient;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only hold/charge check, like {@code AnimAutoShot}. When
 * {@code kimetsu_chargetest.txt} sits in the game folder of a development run
 * and the world is a {@code KANIM_*} save, its lines run in order, then the
 * file is deleted:
 *
 * <pre>
 * /command ...   server command
 * wait N         wait N ticks
 * hold F         press the skill key of form F (held until release)
 * release        let it go
 * view front|back|first|side
 * hidegui / showgui
 * shot name      screenshots/charge_name.png
 * dragon front|side|quarter   a slow dragon head 3.5 blocks ahead (model check)
 * log text       write the hold state to the log
 * quit
 * </pre>
 */
final class ChargeAutoTest {

    /** Fake key code for a simulated hold (no real key is down). */
    static final int DEV_KEY = -42;

    private static List<String> lines;
    private static int index;
    private static int waitUntil;
    private static int ticks;
    private static int heldForm;
    static boolean devKeyDown;

    private ChargeAutoTest() {
    }

    static void tick(Minecraft client) {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        if (lines == null) {
            if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_chargetest.txt");
            Path root = client.getSingleplayerServer()
                    .getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
            String world = root.getFileName() == null ? "" : root.getFileName().toString();
            if (!Files.exists(marker) || !world.startsWith("KANIM_")) {
                lines = List.of();
                return;
            }
            try {
                lines = new ArrayList<>(Files.readAllLines(marker));
                Files.delete(marker);
            } catch (IOException exception) {
                lines = List.of();
                return;
            }
            waitUntil = 40;
            KIMETSUETERNALNIGHT.LOGGER.info("[chargetest] {} lines", lines.size());
        }
        if (index >= lines.size() || client.player == null) {
            return;
        }
        client.options.pauseOnLostFocus = false;
        if (client.screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
            client.setScreen(null);
        }
        ticks++;
        while (index < lines.size() && ticks >= waitUntil) {
            String line = lines.get(index++).trim();
            if (!line.isEmpty() && !line.startsWith("#")) {
                run(client, line);
            }
        }
    }

    /** A head drifting slowly in front of the camera: towards it, across it, or at 45 degrees. */
    private static void dragon(Minecraft client, String how) {
        net.minecraft.world.phys.Vec3 eye = client.player.getEyePosition();
        net.minecraft.world.phys.Vec3 look = com.kimetsu.eternalnight.combat.HitShape.horizontalLook(client.player);
        net.minecraft.world.phys.Vec3 right = new net.minecraft.world.phys.Vec3(-look.z, 0.0D, look.x);
        net.minecraft.world.phys.Vec3 base = eye.add(look.scale(3.2D)).add(0.0D, -0.3D, 0.0D);
        net.minecraft.world.phys.Vec3 dir = switch (how) {
            case "side" -> right;
            case "quarter" -> right.subtract(look).normalize();
            default -> look.scale(-1.0D);
        };
        com.kimetsu.eternalnight.client.vfx.DragonHeadFx.spawn(
                t -> base.add(dir.scale((t - 30.0D) * 0.015D)), 1.0D, 60.0D, 45.0D, 7L, 0.0D);
    }

    private static void run(Minecraft client, String line) {
        String[] parts = line.split(" ", 2);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        switch (parts[0]) {
            case "wait" -> waitUntil = ticks + Integer.parseInt(arg);
            case "hold" -> {
                heldForm = Integer.parseInt(arg);
                devKeyDown = true;
                ChargeClient.keyDown(client, 0L, DEV_KEY, heldForm);
            }
            case "release" -> {
                devKeyDown = false;
                ChargeClient.keyUp(client, DEV_KEY, heldForm);
            }
            case "view" -> client.options.setCameraType(switch (arg) {
                case "front" -> CameraType.THIRD_PERSON_FRONT;
                case "back", "side" -> CameraType.THIRD_PERSON_BACK;
                default -> CameraType.FIRST_PERSON;
            });
            case "shot" -> Screenshot.grab(client.gameDirectory, "charge_" + arg + ".png", client.getMainRenderTarget(), 1,
                    message -> KIMETSUETERNALNIGHT.LOGGER.info("[chargetest] {}", message.getString()));
            case "hidegui" -> client.options.hideGui = true;
            case "showgui" -> client.options.hideGui = false;
            case "log" -> KIMETSUETERNALNIGHT.LOGGER.info("[chargetest] {}: localForm={} held={} pending={} actionKind={} lock={} wait={}",
                    arg, ChargeClient.localForm(), String.format("%.1f", ChargeClient.localHeld()),
                    ChargeClient.pendingForm(), ActionClient.kind(), ActionClient.lockRemaining(), ActionClient.skillWait());
            case "quit" -> client.stop();
            case "dragon" -> dragon(client, arg);
            default -> {
                if (line.startsWith("/")) {
                    client.player.connection.sendCommand(line.substring(1));
                }
            }
        }
    }
}
