package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.book.CharacterBookScreen;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only UI check: when {@code kimetsu_autoshot.txt} sits in the game folder
 * of a development run, it runs the listed commands after joining a world,
 * then screenshots every tab of the character screen
 * ({@code screenshots/book_<tab>.png}). A line {@code quit} closes the game.
 * Does nothing in a normal (non-dev) install.
 */
public final class DevAutoShot {

    private static final String[] TAB_NAMES = {"inventory", "stats", "skills"};

    private static List<String> lines;
    private static int ticks;

    private DevAutoShot() {
    }

    public static void tick(Minecraft client) {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        if (lines == null) {
            if (client.player == null || client.level == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_autoshot.txt");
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
            KIMETSUETERNALNIGHT.LOGGER.info("[autoshot] start: {}", lines);
        }
        if (lines.isEmpty()) {
            return;
        }

        ticks++;
        if (ticks == 40) {
            for (String line : lines) {
                if (line.startsWith("/")) {
                    client.player.connection.sendCommand(line.substring(1));
                }
            }
        }
        if (lines.contains("dummy")) {
            dummyRun(client);
            return;
        }
        for (int tab = 0; tab < TAB_NAMES.length; tab++) {
            int at = 100 + tab * 30;
            if (ticks == at) {
                if (!(client.screen instanceof CharacterBookScreen)) {
                    client.setScreen(new CharacterBookScreen(client.player));
                }
                ((CharacterBookScreen) client.screen).showTab(tab);
            }
            if (ticks == at + 20) {
                String name = "book_" + TAB_NAMES[tab] + ".png";
                Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1,
                        message -> KIMETSUETERNALNIGHT.LOGGER.info("[autoshot] {}", message.getString()));
            }
        }
        if (ticks == 100 + TAB_NAMES.length * 30 + 20) {
            client.setScreen(null);
            if (lines.contains("quit")) {
                client.stop();
            }
            lines = List.of();
        }
    }

    /** Hits the nearest training dummy 6 times and screenshots the numbers. */
    private static void dummyRun(Minecraft client) {
        int first = 100;
        int gap = 16;
        int hitsWanted = 6;
        if (ticks == 80) {
            client.setScreen(null);
        }
        if (ticks == 95) {
            client.gui.getChat().clearMessages(false);
        }
        if (ticks >= first && ticks < first + gap * hitsWanted && (ticks - first) % gap == 0) {
            client.level.getEntitiesOfClass(com.kimetsu.eternalnight.dummy.TrainingDummy.class,
                            client.player.getBoundingBox().inflate(6.0))
                    .stream().findFirst().ifPresent(dummy -> {
                        client.gameMode.attack(client.player, dummy);
                        client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    });
        }
        int shotA = first + gap * 2 + 5;
        int shotB = first + gap * (hitsWanted - 1) + 5;
        if (ticks == shotA || ticks == shotB || ticks == shotB + 30) {
            String name = ticks == shotA ? "dummy_hit_a.png" : (ticks == shotB ? "dummy_hit_b.png" : "dummy_idle.png");
            Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1,
                    message -> KIMETSUETERNALNIGHT.LOGGER.info("[autoshot] {}", message.getString()));
        }
        if (ticks == shotB + 40) {
            if (lines.contains("quit")) {
                client.stop();
            }
            lines = List.of();
        }
    }
}
