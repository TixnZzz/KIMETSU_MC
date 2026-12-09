package com.kimetsu.eternalnight.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.Screenshot;

/** TEMPORARY dev harness: -Dkimetsu.vfxcapture=1,2 casts forms and screenshots them. */
public final class VfxCapture {

    private static int tick = 0;

    private VfxCapture() {
    }

    public static void register() {
        String spec = System.getProperty("kimetsu.vfxcapture");

        if (spec == null || spec.isBlank()) {
            return;
        }

        boolean first = "first".equals(System.getProperty("kimetsu.vfxview"));
        boolean front = "front".equals(System.getProperty("kimetsu.vfxview"));
        String view = first ? "fp" : front ? "fr" : "tp";
        String[] forms = spec.split(",");
        String shotSpec = System.getProperty("kimetsu.vfxshots", "");
        int[] shots = shotSpec.isBlank() ? new int[] {4, 10, 18, 28}
                : java.util.Arrays.stream(shotSpec.split(",")).mapToInt(v -> Integer.parseInt(v.trim())).toArray();
        int per = 60;
        int start = 140;

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null || client.screen != null) {
                return;
            }

            tick++;

            if (tick == start - 40) {
                client.player.connection.sendCommand("give @s kimetsu-eternal-night:nichirin_sword");
                client.player.connection.sendCommand("time set noon");
                client.player.connection.sendCommand("weather clear");
                client.player.connection.sendCommand("gamerule doDaylightCycle false");
                // Optional setup, e.g. -Dkimetsu.vfxsetup="kimetsu create human;kimetsu art learn flame"
                String setup = System.getProperty("kimetsu.vfxsetup");
                if (setup != null) {
                    for (String command : setup.split(";")) {
                        if (!command.isBlank()) {
                            client.player.connection.sendCommand(command.trim());
                        }
                    }
                }
                client.options.setCameraType(first ? CameraType.FIRST_PERSON
                        : front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
                client.options.hideGui = true;
            }

            int local = tick - start;

            if (local < 0) {
                return;
            }

            int index = local / per;

            if (index >= forms.length) {
                if (local == forms.length * per + 5) {
                    client.stop();
                }
                return;
            }

            int t = local % per;
            String form = forms[index].trim();

            if (form.startsWith("@") && form.contains("~basic") && t >= 5 && t <= 35 && (t - 5) % 10 == 0) {
                // "basic": right click bare-handed every 10 ticks (the 4-step demon combo).
                com.kimetsu.eternalnight.client.pvp.DemonBasicClient.onUse(client);
            }

            if (t == 5 && form.startsWith("@")) {
                // Inventory clicks wait 5 ticks so the server's item change has reached the client.
                for (String step : form.substring(form.indexOf('=') + 1).split("[|~]")) {
                    if (step.equals("swing")) {
                        client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    } else if (step.startsWith("inv:")) {
                        int slot = Integer.parseInt(step.substring(4));
                        ArtScrollClient.tryRead(client.player.inventoryMenu.getSlot(36 + slot), 1,
                                net.minecraft.world.inventory.ClickType.PICKUP);
                    }
                }
            }

            if (t == 0) {
                client.player.setYRot(0.0F);
                client.player.setXRot(Float.parseFloat(System.getProperty("kimetsu.vfxpitch", "10")));
                if (form.startsWith("@")) {
                    // "@label=cmd1|cmd2": commands ('+' = space); "inv:N" = right click hotbar slot N in the inventory, "swing" = sword swing (both at t5).
                    String body = form.substring(form.indexOf('=') + 1);
                    for (String step : body.split("[|~]")) {
                        if (!step.startsWith("inv:") && !step.equals("swing") && !step.equals("basic")) {
                            client.player.connection.sendCommand(step.replace('+', ' '));
                        }
                    }
                } else {
                    client.player.connection.sendCommand("kimetsu form " + form);
                }
            }

            for (int s : shots) {
                if (t == s) {
                    Screenshot.grab(client.gameDirectory, "vfx_" + view + "_f" + label(form) + "_t" + s + ".png",
                            client.getMainRenderTarget(), 1, message -> { });
                }
            }
        });
    }

    private static String label(String form) {
        return form.startsWith("@") ? form.substring(1, Math.max(1, form.indexOf('='))) : form;
    }
}
