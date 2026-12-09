package com.kimetsu.eternalnight.client.hud;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only HUD check. When {@code kimetsu_hudshot.txt} sits in the game folder
 * of a development run, it plays its lines once a world is loaded:
 * {@code /command}, {@code wait <ticks>}, {@code scale <n>} (GUI scale),
 * {@code swing}, {@code shot <name>} ({@code screenshots/hud_<name>.png}) and
 * {@code quit}.
 */
final class HudAutoShot {

    private static List<String> lines;
    private static int index;
    private static int ticks;
    private static int waitUntil;

    private HudAutoShot() {
    }

    static void register() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            ClientTickEvents.END_CLIENT_TICK.register(HudAutoShot::tick);
        }
    }

    private static void tick(Minecraft client) {
        if (lines == null) {
            if (client.player == null || client.level == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_hudshot.txt");
            lines = List.of();
            if (Files.exists(marker)) {
                try {
                    lines = new ArrayList<>(Files.readAllLines(marker));
                    Files.delete(marker);
                } catch (IOException exception) {
                    KIMETSUETERNALNIGHT.LOGGER.warn("[hudshot] {}", exception.toString());
                }
            }
        }
        if (index >= lines.size() || client.player == null) {
            return;
        }
        client.options.pauseOnLostFocus = false;
        ticks++;
        while (index < lines.size() && ticks >= waitUntil) {
            String line = lines.get(index++).trim();
            if (!line.isEmpty() && !line.startsWith("#")) {
                run(client, line);
            }
        }
    }

    private static void run(Minecraft client, String line) {
        String[] parts = line.split(" ", 2);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        switch (parts[0]) {
            case "wait" -> waitUntil = ticks + Integer.parseInt(arg);
            case "scale" -> {
                client.options.guiScale().set(Integer.parseInt(arg));
                client.resizeDisplay();
            }
            case "swing" -> client.player.swing(InteractionHand.MAIN_HAND);
            case "shot" -> Screenshot.grab(client.gameDirectory, "hud_" + arg + ".png", client.getMainRenderTarget(), 1,
                    message -> KIMETSUETERNALNIGHT.LOGGER.info("[hudshot] {}", message.getString()));
            case "quit" -> client.stop();
            default -> {
                if (line.startsWith("/")) {
                    client.player.connection.sendCommand(line.substring(1));
                }
            }
        }
    }
}
