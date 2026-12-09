package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only animation check. When {@code kimetsu_animshot.txt} sits in the game
 * folder of a development run, its lines run one after another once a world
 * is joined, then the file is deleted:
 *
 * <pre>
 * /command ...      server command
 * kanim ...         same as the /kanim client command (play, base, read)
 * wait N            wait N ticks
 * swing             swing the main hand (sword combo)
 * attack / use      real left / right click (right click bare-handed as Thread demon = claw)
 * view front|back|first
 * hidegui           hide the HUD for clean shots
 * shot name         screenshot screenshots/anim_name.png
 * quit              close the game
 * </pre>
 */
final class AnimAutoShot {

    private static List<String> lines;
    private static int index;
    private static int waitUntil;
    private static int ticks;

    private AnimAutoShot() {
    }

    /**
     * Only the dedicated KANIM saves (KANIM, or a copy such as KANIM_SHOT used while
     * someone plays in KANIM) run the marker, so other dev runs in the same folder
     * leave it alone. The marker is read once, on joining.
     */
    private static boolean inShotWorld(Minecraft client) {
        var server = client.getSingleplayerServer();
        if (server == null) {
            return false;
        }
        Path root = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
        String name = root.getFileName() == null ? "" : root.getFileName().toString();
        return name.equals("KANIM") || name.startsWith("KANIM_");
    }

    static void tick(Minecraft client) {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        if (lines == null) {
            if (client.player == null || client.level == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_animshot.txt");
            if (!Files.exists(marker) || !inShotWorld(client)) {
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
            KIMETSUETERNALNIGHT.LOGGER.info("[animshot] {} lines", lines.size());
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
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            run(client, line);
        }
    }

    private static void run(Minecraft client, String line) {
        String[] parts = line.split(" ", 2);
        String arg = parts.length > 1 ? parts[1] : "";
        switch (parts[0]) {
            case "wait" -> waitUntil = ticks + Integer.parseInt(arg.trim());
            case "swing" -> client.player.swing(InteractionHand.MAIN_HAND);
            // A real left click (attack what the crosshair is on), through the melee gate.
            case "attack" -> ((com.kimetsu.eternalnight.client.pvp.mixin.MinecraftAttackInvoker) client).kimetsu$startAttack();
            // A real right click (Thread demon bare-handed: thread claw).
            case "use" -> ((com.kimetsu.eternalnight.client.pvp.mixin.MinecraftAttackInvoker) client).kimetsu$startUseItem();
            case "view" -> client.options.setCameraType(switch (arg) {
                case "front" -> CameraType.THIRD_PERSON_FRONT;
                case "back" -> CameraType.THIRD_PERSON_BACK;
                default -> CameraType.FIRST_PERSON;
            });
            case "shot" -> Screenshot.grab(client.gameDirectory, "anim_" + arg + ".png", client.getMainRenderTarget(), 1,
                    message -> KIMETSUETERNALNIGHT.LOGGER.info("[animshot] {}", message.getString()));
            case "hidegui" -> client.options.hideGui = true;
            case "quit" -> client.stop();
            case "kanim" -> kanim(client, arg);
            default -> {
                if (line.startsWith("/")) {
                    client.player.connection.sendCommand(line.substring(1));
                }
            }
        }
    }

    private static void kanim(Minecraft client, String arg) {
        String[] p = arg.split(" ", 2);
        String value = p.length > 1 ? p[1] : "";
        for (Entity e : KimetsuAnimClient.targets(client)) {
            switch (p[0]) {
                case "play" -> PlayerAnimator.play(e, value);
                case "base" -> PlayerAnimator.forceBase(e, "auto".equals(value) ? null : value);
                case "read" -> PlayerAnimator.devReading(e, "on".equals(value));
                case "reload" -> AnimLibrary.reload();
                default -> { }
            }
        }
    }
}
