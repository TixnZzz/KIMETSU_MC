package com.kimetsu.eternalnight.client.vfx.proto;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.book.CharacterBookScreen;
import com.kimetsu.eternalnight.client.screen.FactionSelectionScreen;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * TEMPORARY dev harness for the approval pack: {@code -Dkimetsu.vpcapture=1}
 * (run config {@code runVp}). Builds two sky platforms far from spawn (grass,
 * snow), casts the prototypes in day / night / snow, screenshots them, then
 * screenshots the faction picker and the character book at GUI scale 2, 3, 4,
 * and quits. Files: {@code run/screenshots/vp*.png}.
 */
public final class ProtoCapture {

    private static final List<Step> STEPS = new ArrayList<>();
    private static int tick;

    private ProtoCapture() {
    }

    public static void register() {
        String spec = System.getProperty("kimetsu.vpcapture");

        if (spec == null || spec.isBlank()) {
            return;
        }

        int t = 100;
        at(t, c -> {
            command(c, "gamemode creative");
            command(c, "gamerule doDaylightCycle false");
            command(c, "gamerule doMobSpawning false");
            command(c, "weather clear");
            command(c, "give @s kimetsu-eternal-night:nichirin_sword");
        });

        t = scene(t + 20, "day", 600, "minecraft:grass_block", "noon", false);
        t = scene(t, "night", 600, "minecraft:grass_block", "midnight", false);
        t = scene(t, "snow", 700, "minecraft:snow_block", "noon", false);
        t = scene(t, "fp", 600, "minecraft:grass_block", "noon", true);

        // UI master shots (VP-5).
        at(t, c -> {
            c.options.hideGui = false;
            c.options.setCameraType(CameraType.FIRST_PERSON);
        });
        t += 10;

        for (int scale = 2; scale <= 4; scale++) {
            int s = scale;
            at(t, c -> {
                c.options.guiScale().set(s);
                c.resizeDisplay();
                c.setScreen(new FactionSelectionScreen());
            });
            at(t + 15, c -> shot(c, "vp5_faction_gui" + s));
            at(t + 20, c -> c.setScreen(new CharacterBookScreen(c.player)));
            at(t + 35, c -> shot(c, "vp5_book_gui" + s));
            at(t + 40, c -> c.setScreen(null));
            t += 45;
        }

        at(t + 10, Minecraft::stop);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                return;
            }

            tick++;

            for (Step step : STEPS) {
                if (step.tick == tick) {
                    step.action.accept(client);
                }
            }
        });
    }

    /** One background: platform, time of day, optional dummy, then each prototype. Returns the next free tick. */
    private static int scene(int t, String name, int x, String block, String time, boolean firstPerson) {
        int z = 600;

        at(t, c -> {
            command(c, "time set " + time);
            command(c, "tp @s " + x + " 230 " + z);
        });
        at(t + 30, c -> {
            command(c, "fill " + (x - 12) + " 199 " + (z - 12) + " " + (x + 12) + " 199 " + (z + 12) + " " + block);
            command(c, "kill @e[type=kimetsu-eternal-night:training_dummy,distance=..40]");
        });
        at(t + 34, c -> command(c, "tp @s " + x + ".5 200 " + z + ".5 0 8"));
        at(t + 40, c -> command(c, "kimetsu dummy"));
        at(t + 50, c -> {
            c.options.hideGui = true;
            c.options.setCameraType(firstPerson ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
            c.player.setYRot(0.0F);
            c.player.setXRot(8.0F);
        });

        int k = t + 60;

        for (int variant = 0; variant < 3; variant++) {
            int v = variant;
            at(k, c -> PrototypeVfx.katana(c.player, v));
            at(k + 2, c -> shot(c, "vp1_" + name + "_v" + v));
            k += 15;
        }

        if (!firstPerson) {
            at(k, c -> PrototypeVfx.bloodArt(c.player));
            at(k + 2, c -> shot(c, "vp3_" + name + "_t2"));
            at(k + 5, c -> shot(c, "vp3_" + name + "_t5"));
            at(k + 9, c -> shot(c, "vp3_" + name + "_t9"));
            k += 30;
        }

        return k + 10;
    }

    private static void at(int tick, Consumer<Minecraft> action) {
        STEPS.add(new Step(tick, action));
    }

    private static void command(Minecraft client, String command) {
        client.player.connection.sendCommand(command);
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name + ".png", client.getMainRenderTarget(), 1, message -> { });
        KIMETSUETERNALNIGHT.LOGGER.info("[vpcapture] {} strokes={}", name, ProtoStrokeRenderer.activeCount());
    }

    private record Step(int tick, Consumer<Minecraft> action) {
    }
}
