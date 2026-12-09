package com.kimetsu.eternalnight.client.inventory;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.client.book.CharacterBookScreen;
import com.kimetsu.eternalnight.inventory.WeaponSlot;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev-only check of the hand slot and the hotbar-less HUD. When
 * {@code kimetsu_invshot.txt} sits in the game folder of a development run, it
 * runs the listed {@code /commands}, then: drags the first sword in the bag
 * onto the hand slot, tries to drag a non-weapon there (must fail), logs the
 * results ({@code [invshot]}), and screenshots the book's Inventory page
 * ({@code inv_book.png}, {@code inv_book_drag.png}) and the HUD
 * ({@code inv_hud.png}). A line {@code quit} closes the game.
 */
public final class InventoryAutoShot {

    private static List<String> lines;
    private static int ticks;

    private InventoryAutoShot() {
    }

    public static void tick(Minecraft client) {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        if (lines == null) {
            if (client.player == null || client.level == null) {
                return;
            }
            Path marker = client.gameDirectory.toPath().resolve("kimetsu_invshot.txt");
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
        }
        if (lines.isEmpty() || client.player == null) {
            return;
        }
        ticks++;
        InventoryMenu menu = client.player.inventoryMenu;
        int hand = InventoryMenu.USE_ROW_SLOT_START + WeaponSlot.INDEX;

        if (ticks == 40) {
            for (String line : lines) {
                if (line.startsWith("/")) {
                    client.player.connection.sendCommand(line.substring(1));
                }
            }
        }
        if (ticks == 80) {
            log(client, "before");
            client.setScreen(new CharacterBookScreen(client.player));
            ((CharacterBookScreen) client.screen).showTab(0);
        }
        if (ticks == 90) {
            // Non-weapon onto the hand slot: pick up the first non-weapon in the bag, click the hand slot.
            int other = find(menu, false);
            if (other >= 0) {
                click(client, other);
                click(client, hand);
                log(client, "after non-weapon drop (hand must not hold it), carried=" + menu.getCarried());
                click(client, other); // put it back
            }
        }
        if (ticks == 100) {
            // Pick up a sword and keep it on the cursor for the drag screenshot.
            int sword = find(menu, true);
            if (sword >= 0) {
                click(client, sword);
            }
        }
        if (ticks == 110) {
            shot(client, "inv_book_drag.png");
        }
        if (ticks == 120) {
            click(client, hand);
            log(client, "after sword drop");
        }
        if (ticks == 128) {
            // Off hand: drag a non-weapon onto it (any item allowed).
            int other = find(menu, false);
            if (other >= 0) {
                click(client, other);
                click(client, InventoryMenu.SHIELD_SLOT);
                log(client, "after off-hand drop, carried=" + menu.getCarried());
            }
        }
        if (ticks == 135) {
            shot(client, "inv_book.png");
        }
        if (ticks == 150) {
            client.setScreen(null);
            // Mouse wheel / number keys can no longer move the selection.
            client.player.getInventory().setSelectedSlot(4);
            log(client, "after setSelectedSlot(4)");
        }
        if (ticks == 190) {
            shot(client, "inv_hud.png");
        }
        if (ticks == 210) {
            lines.stream().filter(l -> l.startsWith("after:")).forEach(l ->
                    client.player.connection.sendCommand(l.substring(8)));
        }
        if (ticks == 240) {
            shot(client, "inv_hud2.png");
        }
        if (ticks == 260) {
            if (lines.contains("quit")) {
                client.stop();
            }
            lines = List.of();
        }
    }

    private static int find(InventoryMenu menu, boolean weapon) {
        for (int i = InventoryMenu.INV_SLOT_START; i < InventoryMenu.USE_ROW_SLOT_END; i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (i != InventoryMenu.USE_ROW_SLOT_START + WeaponSlot.INDEX && !stack.isEmpty()
                    && WeaponSlot.isWeapon(stack) == weapon) {
                return i;
            }
        }
        return -1;
    }

    private static void click(Minecraft client, int slot) {
        client.gameMode.handleInventoryMouseClick(client.player.inventoryMenu.containerId, slot, 0,
                ClickType.PICKUP, client.player);
    }

    private static void log(Minecraft client, String when) {
        KIMETSUETERNALNIGHT.LOGGER.info("[invshot] {}: selected={} hand={} mainHand={} offHand={}", when,
                client.player.getInventory().getSelectedSlot(), WeaponSlot.get(client.player),
                client.player.getMainHandItem(), client.player.getOffhandItem());
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1,
                message -> KIMETSUETERNALNIGHT.LOGGER.info("[invshot] {}", message.getString()));
    }
}
