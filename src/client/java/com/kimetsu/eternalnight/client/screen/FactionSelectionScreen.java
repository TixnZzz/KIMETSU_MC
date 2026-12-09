package com.kimetsu.eternalnight.client.screen;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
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
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

import static com.kimetsu.eternalnight.client.ui.TaishoUi.*;

/**
 * Human vs Demon faction picker, Taisho anime style.
 *
 * <p>Left: the Slayer Corps under a rising sun, ichimatsu checks, 人.
 * Right: the demon side under a blood moon with spider lilies, 鬼.
 * Washi cards, hanko seals and brush strokes tie both halves together.</p>
 */
public final class FactionSelectionScreen extends Screen {
    private static final int HUMAN = 0;
    private static final int DEMON = 1;
    private static final int INFO_HEIGHT = 112;
    private static final int FOOTER_H = 20;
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
        int humanX = split / 2;
        int demonX = split + (w - split) / 2;
        float phase = animationTick + partialTick;

        drawHumanSky(g, 0, split, h, humanX, phase);
        drawDemonSky(g, split, w, h, demonX, phase);

        // Huge faint kanji watermarks behind each fighter.
        text(g, font, "滅", humanX, h * 0.18f, 9.0f, withAlpha(SUN_DARK, 0x2A), true);
        text(g, font, "鬼", demonX, h * 0.18f, 9.0f, withAlpha(BLOOD_LIGHT, 0x2A), true);

        drawAura(g, humanX, h, true, selected == HUMAN, phase);
        drawAura(g, demonX, h, false, selected == DEMON, phase);
        renderShowcase(g, humanX, demonX, h, partialTick);

        // Let the chosen side carry the scene; keep the other readable but quieter.
        if (selected == HUMAN) g.fill(split, 0, w, h, 0x8C05020A);
        else if (selected == DEMON) g.fill(0, 0, split, h, 0x8C05020A);

        // Ink seam between the two worlds, with a 対 (versus) seal.
        verticalBrush(g, split, 0, h - FOOTER_H, 4, INK, 3);
        verticalBrush(g, split, 0, h - FOOTER_H, 1, withAlpha(HANKO, 0xAA), 8);

        drawHeader(g, w, split, humanX, demonX);

        int infoTop = h - INFO_HEIGHT - FOOTER_H + 6;
        drawFactionCard(g, 8, infoTop, split - 8, h - FOOTER_H - 6, true, selected == HUMAN);
        drawFactionCard(g, split + 8, infoTop, w - 8, h - FOOTER_H - 6, false, selected == DEMON);

        String controls = confirming
                ? "ENTER  決定 · CREATE CHARACTER        ESC  取消 · CANCEL"
                : selected < 0
                    ? "A / D  OR  CLICK  ·  CHOOSE YOUR PATH        ESC  BACK"
                    : "A / D  SELECT        ENTER  決定 · CHOOSE        ESC  BACK";
        g.fill(0, h - FOOTER_H, w, h, 0xF00A0605);
        g.fill(0, h - FOOTER_H, w, h - FOOTER_H + 1, HANKO_DARK);
        g.drawCenteredString(font, controls, split, h - FOOTER_H + 6, confirming ? SUN_MID : PAPER_SHADE);

        if (confirming) drawConfirmation(g, w, h, split);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // The scene paints the full screen; skip the vanilla blur so pixels stay crisp.
    }

    // ---------------------------------------------------------------------
    // Backdrops
    // ---------------------------------------------------------------------

    private void drawHumanSky(GuiGraphics g, int left, int right, int h, int cx, float phase) {
        g.fillGradient(left, 0, right, h, 0xFF0D1226, 0xFF4A2616);
        // Rising sun: stepped pixel discs, Sun palette.
        int sunY = (int) (h * 0.62f);
        int r = (int) Math.min((right - left) * 0.40f, h * 0.36f);
        disc(g, cx, sunY, r, 4, withAlpha(SUN_DARK, 0x26));
        disc(g, cx, sunY, (int) (r * 0.80f), 4, withAlpha(SUN_DARK, 0x30));
        disc(g, cx, sunY, (int) (r * 0.60f), 4, withAlpha(SUN_MID, 0x38));
        disc(g, cx, sunY, (int) (r * 0.40f), 4, withAlpha(SUN_LIGHT, 0x40));
        // Sun rays, blocky.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI + Math.PI * i / 11.0;
            for (int s = r + 6; s < r + 30; s += 4) {
                int px = cx + (int) (Math.cos(a) * s);
                int py = sunY + (int) (Math.sin(a) * s);
                g.fill(px, py, px + 2, py + 2, withAlpha(SUN_MID, 0x30));
            }
        }
        drawMountains(g, left, right, h, 0xFF141826, 0xFF1D2030, 7);
        // Embers.
        for (int i = 0; i < 14; i++) {
            int hv = hash(i, 1, 5);
            int x = left + Math.floorMod(hv, right - left);
            int y = h - (int) ((phase * (0.6f + (hv >>> 20 & 3) * 0.2f) + (hv >>> 8 & 255) * 3) % (h + 20));
            g.fill(x, y, x + 2, y + 2, withAlpha((i & 1) == 0 ? SUN_MID : SUN_DARK, 0xB0));
        }
    }

    private void drawDemonSky(GuiGraphics g, int left, int right, int h, int cx, float phase) {
        g.fillGradient(left, 0, right, h, 0xFF0C0206, 0xFF3C0712);
        // Blood moon.
        int mr = (int) Math.max(22, Math.min(h * 0.14f, (right - left) * 0.14f));
        int mx = right - mr - 34;
        int my = mr + 30;
        disc(g, mx, my, mr + 8, 2, withAlpha(BLOOD, 0x30));
        disc(g, mx, my, mr + 3, 2, withAlpha(BLOOD, 0x50));
        disc(g, mx, my, mr, 2, BLOOD);
        disc(g, mx - mr / 4, my - mr / 4, (int) (mr * 0.6f), 2, BLOOD_LIGHT);
        disc(g, mx - mr / 4, my - mr / 4, (int) (mr * 0.3f), 2, 0xFFFF8A80);
        disc(g, mx + mr / 3, my + mr / 5, Math.max(2, mr / 6), 2, BLOOD_DARK);
        disc(g, mx - mr / 6, my + mr / 2, Math.max(2, mr / 8), 2, BLOOD_DARK);
        // Thin cloud bars across the moon.
        g.fill(mx - mr - 20, my + mr / 3, mx + mr / 2, my + mr / 3 + 3, 0xC0120308);
        g.fill(mx - mr / 2, my + mr / 3 + 6, mx + mr + 24, my + mr / 3 + 8, 0xA0120308);

        drawMountains(g, left, right, h, 0xFF1A050C, 0xFF240810, 13);

        // Spider lilies along the ground.
        int ground = h - INFO_HEIGHT - FOOTER_H + 6;
        for (int i = 0; i < 9; i++) {
            int hv = hash(i, 4, 21);
            int x = left + 10 + Math.floorMod(hv, Math.max(1, right - left - 20));
            spiderLily(g, x, ground - 2 - (hv >>> 10 & 7), phase + i * 7);
        }
        // Falling petals.
        for (int i = 0; i < 14; i++) {
            int hv = hash(i, 2, 9);
            int x = left + Math.floorMod(hv + (int) (Math.sin((phase + i * 9) * 0.03f) * 10), right - left);
            int y = (int) ((phase * (0.5f + (hv >>> 20 & 3) * 0.2f) + (hv >>> 8 & 255) * 3) % (h + 20)) - 10;
            g.fill(x, y, x + 2, y + 1, withAlpha(BLOOD_LIGHT, 0xC0));
            g.fill(x + 1, y + 1, x + 3, y + 2, withAlpha(BLOOD, 0xC0));
        }
    }

    private void drawMountains(GuiGraphics g, int left, int right, int h, int far, int near, int seed) {
        int base = h - INFO_HEIGHT - FOOTER_H + 10;
        int width = right - left;
        for (int layer = 0; layer < 2; layer++) {
            int color = layer == 0 ? far : near;
            for (int i = 0; i < 3; i++) {
                int hv = hash(i, layer, seed);
                int peakX = left + Math.floorMod(hv, Math.max(1, width));
                int peakH = h / 6 + Math.floorMod(hv >>> 8, Math.max(8, h / 8)) - layer * 12;
                for (int row = 0; row < peakH; row += 4) {
                    int half = (int) (row * 1.7f) + 4;
                    int l = Math.max(left, peakX - half);
                    int r = Math.min(right, peakX + half);
                    if (r > l) g.fill(l, base - peakH + row, r, base - peakH + row + 4, color);
                }
            }
            g.fill(left, base, right, h, color);
        }
    }

    private static void spiderLily(GuiGraphics g, int x, int y, float phase) {
        int sway = (int) Math.round(Math.sin(phase * 0.05f));
        g.fill(x, y, x + 1, y + 12, 0xFF1F3A1A);
        int hx = x + sway;
        int hy = y - 3;
        g.fill(hx - 1, hy, hx + 2, hy + 3, BLOOD);
        // Curling petals.
        g.fill(hx - 4, hy + 1, hx - 1, hy + 2, BLOOD);
        g.fill(hx - 5, hy, hx - 4, hy + 1, BLOOD_LIGHT);
        g.fill(hx + 2, hy + 1, hx + 5, hy + 2, BLOOD);
        g.fill(hx + 5, hy, hx + 6, hy + 1, BLOOD_LIGHT);
        g.fill(hx - 3, hy + 3, hx - 1, hy + 4, BLOOD_DARK);
        g.fill(hx + 2, hy + 3, hx + 4, hy + 4, BLOOD_DARK);
        // Long stamens.
        g.fill(hx - 3, hy - 4, hx - 2, hy, BLOOD_LIGHT);
        g.fill(hx, hy - 6, hx + 1, hy, BLOOD_LIGHT);
        g.fill(hx + 3, hy - 4, hx + 4, hy, BLOOD_LIGHT);
    }

    private void drawHeader(GuiGraphics g, int w, int split, int humanX, int demonX) {
        // Game title tag.
        String game = "KIMETSU · ETERNAL NIGHT";
        int tw = font.width(game) + 30;
        washi(g, 10, 8, tw, 16, 71);
        hanko(g, font, 12, 9, 14, "滅", 4);
        g.drawString(font, game, 30, 12, INK, false);

        // Big faction kanji with English labels.
        text(g, font, "人", humanX + 1, 31, 3.0f, SUN_OUTLINE, true);
        text(g, font, "人", humanX, 30, 3.0f, PAPER, true);
        text(g, font, "鬼", demonX + 1, 31, 3.0f, BLOOD_OUTLINE, true);
        text(g, font, "鬼", demonX, 30, 3.0f, PAPER, true);
        g.drawCenteredString(font, "SLAYER CORPS · 鬼殺隊", humanX, 58, SUN_MID);
        g.drawCenteredString(font, "DEMON · 鬼", demonX, 58, BLOOD_LIGHT);
        brushStroke(g, humanX - 40, 69, 80, 2, SUN_DARK, 2);
        brushStroke(g, demonX - 40, 69, 80, 2, BLOOD, 6);

        // Nobori banners on the outer edges.
        if (w >= 360) {
            nobori(g, 22, 34, "人ノ道", INK, HANKO);
            nobori(g, w - 22, 34, "鬼ノ道", BLOOD_DARK, INK);
        }

        // 対 seal on the seam.
        hanko(g, font, split - 10, 24, 20, "対", 12);
    }

    private void nobori(GuiGraphics g, int x, int top, String kanji, int ink, int band) {
        int len = kanji.codePointCount(0, kanji.length());
        int h = len * 20 + 14;
        g.fill(x - 1, top - 10, x + 1, top + h + 10, WOOD);
        g.fill(x - 13, top - 3, x + 13, top - 1, WOOD);
        washi(g, x - 11, top, 22, h, x * 3 + 1);
        g.fill(x - 11, top, x + 11, top + 3, band);
        verticalText(g, font, kanji, x, top + 7, 2.0f, ink);
    }

    /** Pixel halo in each fighter's own palette. */
    private void drawAura(GuiGraphics g, int cx, int screenHeight, boolean human, boolean active, float phase) {
        int top = Math.max(82, screenHeight / 2 - 216) + PREVIEW_DROP;
        int bottom = screenHeight + 130;
        int centerY = (top + bottom) / 2;
        int halfHeight = Math.max(1, (bottom - top) / 2);
        float strength = selected < 0 ? 1.0f : active ? 2.1f : 0.34f;
        int outer = Math.max(60, Math.min(130, (int) (width / 7.5f * (selected < 0 ? 1.0f : active ? 1.13f : 0.82f))));
        int tint = human ? SUN_DARK : BLOOD;

        for (int band = 0; band < 4; band++) {
            float radius = 1.0f - band * 0.16f;
            int alpha = Math.min(0x48, (int) ((0x09 + band * 3) * strength));
            int yRadius = Math.max(1, (int) (halfHeight * (0.88f - band * 0.035f)));
            int xRadius = Math.max(1, (int) (outer * radius));
            int color = withAlpha(tint, alpha);
            for (int y = -yRadius; y <= yRadius; y += 4) {
                float norm = y / (float) yRadius;
                int taper = (int) (xRadius * Math.sqrt(Math.max(0, 1 - norm * norm)));
                int ripple = (int) (Math.sin((y + phase * 1.7f + band * 13) * 0.045f) * (3 + band));
                int l = cx - taper + ripple;
                int r = cx + taper + ripple;
                if (r > l) g.fill(l, centerY + y, r, centerY + y + 4, color);
            }
        }
    }

    // ---------------------------------------------------------------------
    // 3D previews
    // ---------------------------------------------------------------------

    private void renderShowcase(GuiGraphics g, int heroX, int demonX, int screenHeight, float partialTick) {
        if (minecraft == null || minecraft.level == null) return;
        if (rengoku == null) {
            rengoku = new PreviewPlayer(minecraft, "Kyojuro Rengoku", "showcase/rengoku");
            akaza = new PreviewPlayer(minecraft, "Akaza", "showcase/akaza");
        }
        int scale = Math.min(206, (int) (screenHeight * 0.34f));
        int boundTop = 44 + PREVIEW_DROP;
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

    // ---------------------------------------------------------------------
    // Cards and dialog
    // ---------------------------------------------------------------------

    private void drawFactionCard(GuiGraphics g, int left, int top, int right, int bottom,
                                 boolean human, boolean active) {
        int w = right - left;
        int h = bottom - top;
        int accent = human ? SUN_DARK : BLOOD;

        g.fill(left + 3, top + 3, right + 3, bottom + 3, 0x80000000);
        if (active) g.fill(left - 2, top - 2, right + 2, bottom + 2, withAlpha(accent, 0x90));
        washi(g, left, top, w, h, human ? 101 : 202);

        // Pattern band: Slayer Corps ichimatsu or demon blood checks.
        if (human) checker(g, left, top, w, 8, 4, CHECK_GREEN, CHECK_BLACK);
        else checker(g, left, top, w, 8, 4, BLOOD_DARK, BLOOD_OUTLINE);
        inkFrame(g, left, top, w, h, active ? 2 : 1, INK, human ? 5 : 9);

        int pad = 10;
        int sealSize = 26;
        hanko(g, font, left + pad, top + 16, sealSize, human ? "人" : "鬼", human ? 31 : 32);

        int tx = left + pad + sealSize + 8;
        g.drawString(font, human ? "HUMAN · 人間" : "DEMON · 鬼", tx, top + 16, INK, false);
        g.drawString(font, human ? "DEMON SLAYER CORPS" : "SERVANTS OF THE NIGHT", tx, top + 28, INK_SOFT, false);
        brushStroke(g, tx, top + 39, Math.min(110, right - tx - 10), 2, accent, human ? 3 : 4);

        int line = top + 50;
        g.drawString(font, "LIVES", left + pad, line, INK_FADE, false);
        int lives = human ? 3 : 2;
        int px = left + pad + font.width("LIVES") + 6;
        for (int i = 0; i < lives; i++) {
            hanko(g, font, px + i * 17, line - 4, 15, "命", 50 + i);
        }
        g.drawString(font, "RANK  無 UNRANKED", left + pad, line + 16, INK_FADE, false);
        g.drawString(font, human ? "SHOWCASE  KYOJURO RENGOKU" : "SHOWCASE  AKAZA", left + pad, line + 30, INK_FADE, false);

        // Selection stamp, tilted like it was pressed by hand.
        if (active) {
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(right - 30, top + 30);
            pose.rotate(-0.22f);
            hanko(g, font, -16, -16, 32, "決", 88);
            pose.popMatrix();
        } else {
            String hint = selected < 0 ? "PRESS " + (human ? "A" : "D") : (human ? "A" : "D");
            int hw = font.width(hint);
            g.drawString(font, hint, right - pad - hw, top + 16, INK_FADE, false);
            if (selected >= 0) g.fill(left, top, right, bottom, 0x50000000);
        }
    }

    private void drawConfirmation(GuiGraphics g, int w, int h, int split) {
        g.fill(0, 0, w, h, 0xA0040206);
        int boxW = Math.min(320, w - 40);
        int bx = (w - boxW) / 2;
        int by = h / 2 - 52;
        boolean human = selected == HUMAN;
        scroll(g, bx, by, boxW, 104, 303);
        hanko(g, font, bx + 16, by + 18, 40, human ? "人" : "鬼", 7);
        int tx = bx + 66;
        g.drawString(font, human ? "JOIN THE SLAYER CORPS?" : "BECOME A DEMON?", tx, by + 20, INK, false);
        g.drawString(font, human ? "CREATE HUMAN CHARACTER" : "CREATE DEMON CHARACTER", tx, by + 34, INK_SOFT, false);
        brushStroke(g, tx, by + 46, Math.min(160, boxW - 80), 2, human ? SUN_DARK : BLOOD, 5);
        g.drawString(font, "Your faction sets your starting path.", tx, by + 54, INK_FADE, false);
        g.drawCenteredString(font, "ENTER  決定        ESC  取消", split, by + 80, human ? SUN_DARK : BLOOD_LIGHT);
    }

    // ---------------------------------------------------------------------
    // Input
    // ---------------------------------------------------------------------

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
        ClientSfx.ui(KimetsuSounds.UI_SELECT);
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
            if (mouseY >= height / 2 - 52 && mouseY <= height / 2 + 52) chooseFaction();
            else {
                confirming = false;
                ClientSfx.ui(KimetsuSounds.UI_CLICK, 1.0F, 0.85F);
            }
            return true;
        }
        int clickedSide = mouseX < split ? HUMAN : DEMON;
        if (mouseY >= height - FOOTER_H && selected >= 0) {
            confirming = true;
        } else if (selected == clickedSide) {
            confirming = true;
        } else {
            selected = clickedSide;
        }
        ClientSfx.ui(KimetsuSounds.UI_CLICK);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
