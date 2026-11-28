package com.kimetsu.eternalnight.client.screen;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.network.ChooseFactionPayload;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

public final class FactionSelectionScreen extends Screen {
    private static final int HUMAN = 0;
    private static final int DEMON = 1;
    private static final int INFO_HEIGHT = 126;
    private static final int PREVIEW_DROP = 70;

    private int selected = -1;
    private boolean confirming;
    private int animationTick;
    private PreviewPlayer rengoku;
    private PreviewPlayer akaza;

    public FactionSelectionScreen() {
        super(Component.literal("Choose your faction"));
    }

    @Override
    public void tick() {
        animationTick++;
        float idleTurn = (float) Math.sin(animationTick * 0.035f) * 2.0f;
        if (rengoku != null) setPreviewYaw(rengoku, 180.0f + idleTurn);
        if (akaza != null) setPreviewYaw(akaza, 180.0f - idleTurn);
    }

    private static void setPreviewYaw(PreviewPlayer player, float yaw) {
        player.setYRot(yaw);
        player.setYBodyRot(yaw);
        player.setYHeadRot(yaw);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int w = width;
        int h = height;
        int split = w / 2;
        int humanAccent = 0xffe79a3b;
        int demonAccent = 0xff51b7db;

        // Two different night palettes make the halves readable before the player focuses one.
        g.fill(0, 0, split, h, 0xff111a24);
        g.fill(split, 0, w, h, 0xff111522);
        g.fill(0, h / 2, split, h, 0xff17232d);
        g.fill(split, h / 2, w, h, 0xff1b1b2a);
        drawDistantSilhouettes(g, 0, split, h, 0xff101b1d, 0xff0b151a);
        drawDistantSilhouettes(g, split, w, h, 0xff16151f, 0xff10121b);

        // A single center seam keeps the two character stages distinct without boxing them in.
        g.fill(split - 1, 0, split + 1, h, 0xff46515d);
        g.fill(split - 1, 0, split + 1, h, 0x6653bad8);
        drawAura(g, split / 2, h, true, selected == HUMAN, animationTick + partialTick);
        drawAura(g, split + (w - split) / 2, h, false, selected == DEMON, animationTick + partialTick);

        int humanX = split / 2;
        int demonX = split + (w - split) / 2;
        renderShowcase(g, humanX, demonX, h, partialTick);

        // Let the chosen side carry the scene; keep the other readable but quieter.
        if (selected == HUMAN) g.fill(split, 0, w, h, 0x66050a13);
        else if (selected == DEMON) g.fill(0, 0, split, h, 0x66050a13);

        // Titles sit above the heads; details stay in a quiet, full-width lower strip per side.
        g.drawString(font, "KIMETSU  /  ETERNAL NIGHT", 22, 17, 0xffb8c9d5, false);
        g.drawCenteredString(font, "CHOOSE YOUR PATH", split / 2, 43, 0xfff2eee6);
        g.drawCenteredString(font, "CHOOSE YOUR PATH", split + (w - split) / 2, 43, 0xfff2eee6);
        g.drawCenteredString(font, "SLAYER CORPS", split / 2, 62, 0xffe9a154);
        g.drawCenteredString(font, "DEMON FACTION", split + (w - split) / 2, 62, 0xffd476a1);

        int infoTop = h - INFO_HEIGHT;
        drawFactionDetails(g, 0, infoTop, split, h, true, selected == HUMAN, humanAccent);
        drawFactionDetails(g, split, infoTop, w, h, false, selected == DEMON, demonAccent);
        String controls = confirming
                ? "ENTER  CREATE CHARACTER      ESC  CANCEL"
                : selected < 0
                    ? "A / D OR CLICK  SELECT      ESC  BACK"
                    : "A / D  SELECT      ENTER  CHOOSE      ESC  BACK";
        g.fill(0, h - 23, w, h, 0xc8080d15);
        g.drawCenteredString(font, controls, split, h - 17, confirming ? 0xffffd37c : 0xffc0cbd3);

        if (confirming) drawConfirmation(g, w, h, split);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawDistantSilhouettes(GuiGraphics g, int left, int right, int h, int crown, int trunk) {
        int width = right - left;
        for (int i = 0; i < 6; i++) {
            int x = left + (i * 97 + 28) % Math.max(1, width);
            int treeHeight = h / 7 + Math.floorMod(i * 29, Math.max(32, h / 7));
            int base = h - INFO_HEIGHT + 8;
            g.fill(x - 3, base - treeHeight / 3, x + 3, base, trunk);
            g.fill(x - 22, base - treeHeight, x + 22, base - treeHeight / 3, crown);
            g.fill(x - 15, base - treeHeight - 20, x + 15, base - treeHeight / 2, crown);
        }
    }

    /** Draws a restrained, breathing pixel halo in each fighter's own palette. */
    private void drawAura(GuiGraphics g, int cx, int screenHeight, boolean human, boolean active, float phase) {
        int top = Math.max(82, screenHeight / 2 - 216) + PREVIEW_DROP;
        int bottom = screenHeight + 130;
        int centerY = (top + bottom) / 2;
        int halfHeight = Math.max(1, (bottom - top) / 2);
        int drift = (int) Math.sin(phase * 0.035f) * 3;
        float strength = selected < 0 ? 1.0f : active ? 2.1f : 0.34f;
        int outer = Math.max(70, Math.min(142, (int) (width / 7.0f * (selected < 0 ? 1.0f : active ? 1.13f : 0.82f))));
        int tint = human ? 0xffff9a35 : 0xff4e9fe5;

        // Scanline ellipses keep the aura crisp enough to belong in Minecraft's pixel UI.
        for (int band = 0; band < 5; band++) {
            float radius = 1.0f - band * 0.14f;
            int alpha = Math.min(0x48, (int) ((0x09 + band * 3) * strength));
            int yRadius = Math.max(1, (int) (halfHeight * (0.88f - band * 0.035f)));
            int xRadius = Math.max(1, (int) (outer * radius));
            int color = (alpha << 24) | (tint & 0x00ffffff);
            for (int y = -yRadius; y <= yRadius; y += 4) {
                float norm = y / (float) yRadius;
                int taper = (int) (xRadius * Math.sqrt(Math.max(0, 1 - norm * norm)));
                int ripple = (int) (Math.sin((y + phase * 1.7f + band * 13) * 0.045f) * (3 + band));
                int left = cx - taper + ripple;
                int right = cx + taper + ripple;
                if (right > left) g.fill(left, centerY + y + drift, right, centerY + y + drift + 4, color);
            }
        }

        // A few drifting embers / cold sparks give the idle pose a little life.
        int sparkCount = selected < 0 ? 9 : active ? 15 : 4;
        int sparkAlpha = selected < 0 ? 0x9f : active ? 0xdf : 0x45;
        for (int i = 0; i < sparkCount; i++) {
            float orbit = phase * 0.018f + i * 0.74f + (human ? 0 : 1.4f);
            int x = cx + (int) (Math.sin(orbit) * (outer - 18));
            int y = centerY + (int) (Math.cos(orbit * 0.82f) * (halfHeight - 12));
            int size = (i % 3 == 0) ? 4 : 2;
            int sparkColor = human ? 0xffbd67 : 0x7de3ff;
            g.fill(x, y, x + size, y + size, (sparkAlpha << 24) | sparkColor);
        }
    }

    private void renderShowcase(GuiGraphics g, int heroX, int demonX, int screenHeight, float partialTick) {
        if (minecraft == null || minecraft.level == null) return;
        if (rengoku == null) {
            rengoku = new PreviewPlayer(minecraft, "Kyojuro Rengoku", "showcase/rengoku");
            akaza = new PreviewPlayer(minecraft, "Akaza", "showcase/akaza");
        }
        int top = Math.max(76, screenHeight / 2 - 255);
        int bottom = screenHeight - 12;
        int breath = (int) Math.round(Math.sin((animationTick + partialTick) * 0.045f) * 2.0f);
        int centerY = (top + bottom) / 2 + breath;
        int scale = Math.min(206, (int) (screenHeight * 0.34f));
        int boundTop = 44 + PREVIEW_DROP;
        // Keep the clipping window's top edge clear of the titles, while centering the
        // preview on the bottom screen edge so the fighters stand on the viewport floor.
        int boundBottom = screenHeight * 2 - boundTop;
        Quaternionf upright = new Quaternionf().rotateZ((float) Math.PI);
        InventoryScreen.renderEntityInInventory(g,
                heroX - 170, boundTop, heroX + 170, boundBottom, scale,
                new Vector3f(0, 0, 0), upright, new Quaternionf(), rengoku);
        InventoryScreen.renderEntityInInventory(g,
                demonX - 170, boundTop, demonX + 170, boundBottom, scale,
                new Vector3f(0, 0, 0), upright, new Quaternionf(), akaza);
    }

    private static final class PreviewPlayer extends RemotePlayer {
        private final PlayerSkin skin;

        private PreviewPlayer(Minecraft minecraft, String name, String texturePath) {
            super(minecraft.level, new GameProfile(UUID.nameUUIDFromBytes(("kimetsu:" + name).getBytes()), name));
            setPreviewYaw(this, 180.0f);
            ResourceLocation texture = KIMETSUETERNALNIGHT.id("textures/entity/" + texturePath + ".png");
            ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(texture, texture);
            this.skin = PlayerSkin.insecure(asset, null, null, PlayerModelType.WIDE);
        }

        @Override
        public PlayerSkin getSkin() {
            return skin;
        }
    }

    private void drawFactionDetails(GuiGraphics g, int left, int top, int right, int bottom,
                                    boolean human, boolean active, int accent) {
        int panel = human ? 0xb80a121a : 0xb80d101a;
        g.fill(left, top, right, bottom - 23, panel);
        g.fill(left, top, right, top + 3, active ? accent : 0xff394451);
        if (active) {
            g.fill(left, top, left + 3, bottom - 23, accent);
            g.fill(right - 3, top, right, bottom - 23, accent);
        }
        int pad = Math.max(18, (right - left) / 14);
        g.drawString(font, human ? "HUMAN" : "DEMON", left + pad, top + 15, accent, true);
        g.drawString(font, human ? "THE DEMON SLAYER CORPS" : "THE DEMON FACTION", left + pad, top + 37, 0xffe2e8ed, false);
        g.drawString(font, human ? "3 LIVES" : "2 LIVES", left + pad, top + 59, 0xffb7c6d1, false);
        g.drawString(font, human ? "KYOJURO RENGOKU" : "AKAZA", left + pad, top + 81, 0xff99aaba, false);
        String state = active ? "SELECTED" : "PRESS " + (human ? "A" : "D");
        int stateX = Math.max(left + pad, right - pad - font.width(state));
        g.drawString(font, state, stateX, top + 15, active ? accent : 0xff82919e, false);
    }

    private void drawConfirmation(GuiGraphics g, int w, int h, int split) {
        g.fill(0, 0, w, h, 0x99040a12);
        int boxW = Math.min(360, w - 36);
        int bx = (w - boxW) / 2;
        int by = h / 2 - 52;
        int accent = selected == HUMAN ? 0xffe79a3b : 0xff51b7db;
        g.fill(bx, by, bx + boxW, by + 108, 0xff111b28);
        g.fill(bx, by, bx + boxW, by + 3, accent);
        g.drawCenteredString(font, "CREATE " + (selected == HUMAN ? "HUMAN" : "DEMON") + " CHARACTER?", split, by + 20, 0xffffffff);
        g.drawCenteredString(font, "Your faction sets your starting path.", split, by + 43, 0xffbfcbd3);
        g.drawCenteredString(font, "ENTER  CREATE        ESC  CANCEL", split, by + 77, 0xffffd27a);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == 263 || keyCode == 65) { selected = HUMAN; confirming = false; return true; }
        if (keyCode == 262 || keyCode == 68) { selected = DEMON; confirming = false; return true; }
        if (keyCode == 256) { if (confirming) confirming = false; else onClose(); return true; }
        if (keyCode == 257 || keyCode == 335) {
            if (selected < 0) return true;
            if (!confirming) { confirming = true; return true; }
            chooseFaction();
            return true;
        }
        return super.keyPressed(event);
    }

    private void chooseFaction() {
        if (selected < 0) return;
        ClientPlayNetworking.send(new ChooseFactionPayload(selected == HUMAN ? "HUMAN" : "DEMON"));
        minecraft.setScreen(null);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        int mouseX = (int) event.x();
        int mouseY = (int) event.y();
        int split = width / 2;
        if (confirming) {
            if (mouseY >= height / 2 - 52 && mouseY <= height / 2 + 56) chooseFaction();
            else confirming = false;
            return true;
        }
        int clickedSide = mouseX < split ? HUMAN : DEMON;
        if (mouseY >= height - 23 && selected >= 0) {
            confirming = true;
        } else {
            selected = clickedSide;
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
