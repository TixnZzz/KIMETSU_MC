package com.kimetsu.eternalnight.client.sheath;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only check of the saya and combat mode. When {@code kimetsu_sheathshot.txt}
 * sits in the game folder of a development run it runs the listed
 * {@code /commands}, then screenshots (third person, front and back): the
 * sheathed blade, a swing (draws at once), the server putting the blade away
 * after the combat timeout (sheathe motion mid-way and done) and the draw
 * motion; it logs the drawn state as {@code [sheathshot]}. Lines
 * {@code sheath x y z scale tilt} tune {@link SheathLayer}; {@code quit} closes.
 */
public final class SheathAutoShot {

    private static List<String> lines;
    private static int ticks;

    private SheathAutoShot() {
    }

    public static void tick(Minecraft client) {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        if (lines == null) {
            if (client.player == null || client.level == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_sheathshot.txt");
            if (!Files.exists(marker)) {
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
            ticks = 0;
            for (String line : lines) {
                if (line.startsWith("sheath ")) {
                    String[] v = line.substring(7).trim().split("\\s+");
                    SheathLayer.ax = Float.parseFloat(v[0]);
                    SheathLayer.ay = Float.parseFloat(v[1]);
                    SheathLayer.az = Float.parseFloat(v[2]);
                    SheathLayer.scale = Float.parseFloat(v[3]);
                    SheathLayer.tilt = Float.parseFloat(v[4]);
                }
            }
        }
        if (lines.isEmpty() || client.player == null) {
            return;
        }
        ticks++;
        var p = client.player;
        if (ticks == 40) {
            for (String line : lines) {
                if (line.startsWith("/")) {
                    p.connection.sendCommand(line.substring(1));
                }
            }
        }
        if (ticks == 70) {
            client.options.hideGui = true;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            log(client, "start");
        }
        if (ticks == 80) {
            shot(client, "sheath_front.png");
        }
        if (ticks >= 72 && ticks <= 80 && lines.contains("side")) {
            // Side view: turn the body (not the camera) so the left hip faces the front camera.
            p.yBodyRot = p.getYRot() + 85.0F;
            p.yBodyRotO = p.yBodyRot;
            p.yHeadRot = p.yBodyRot;
            p.yHeadRotO = p.yBodyRot;
        }
        if (ticks == 84) {
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (ticks == 92) {
            shot(client, "sheath_back.png");
        }
        if (ticks == 96) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (ticks == 104) {
            shot(client, "sheath_fp.png");
        }
        if (ticks == 110) {
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            // A swing (left click on air): combat mode at once.
            p.swing(InteractionHand.MAIN_HAND);
        }
        if (ticks == 112) {
            log(client, "after swing");
            shot(client, "sheath_swing.png");
        }
        if (ticks == 135) {
            shot(client, "sheath_drawn.png");
        }
        // The server times out after 120 ticks without fighting and sends the sheathe.
        if (ticks > 135 && ticks < 300 && !SheathClient.isDrawn(p) && lines.contains("waitShot")) {
            lines.remove("waitShot");
            log(client, "server sheathed at tick " + ticks);
            ticks = 400;
        }
        if (ticks == 300) {
            log(client, "no server sheathe by now");
            ticks = 400;
        }
        if (ticks == 405) {
            shot(client, "sheath_noto_mid.png");
        }
        if (ticks == 420) {
            shot(client, "sheath_noto_done.png");
        }
        if (ticks == 430) {
            SheathClient.devSet(p, true, true);
        }
        if (ticks == 433) {
            shot(client, "sheath_draw_mid.png");
        }
        if (ticks == 445) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (ticks == 452) {
            shot(client, "sheath_fp_drawn.png");
        }
        if (ticks == 470) {
            client.options.hideGui = false;
            if (lines.contains("quit")) {
                client.stop();
            }
            lines = List.of();
        }
    }

    private static void log(Minecraft client, String when) {
        KIMETSUETERNALNIGHT.LOGGER.info("[sheathshot] {}: drawn={} inHand={} wears={}", when,
                SheathClient.isDrawn(client.player), SheathClient.bladeInHand(client.player),
                SheathClient.wearsSaya(client.player));
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1,
                message -> KIMETSUETERNALNIGHT.LOGGER.info("[sheathshot] {}", message.getString()));
    }
}
