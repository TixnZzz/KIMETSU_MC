package com.kimetsu.eternalnight.client.screen;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.Appearance;
import com.kimetsu.eternalnight.character.AppearanceSync;
import com.kimetsu.eternalnight.character.HairStyles;
import com.kimetsu.eternalnight.client.appearance.ClientAppearance;
import com.kimetsu.eternalnight.client.appearance.SkinPainter;
import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static com.kimetsu.eternalnight.client.ui.TaishoUi.*;

/**
 * Character creation, opened right after the faction is confirmed.
 *
 * <p>Layout follows the usual three columns: left a washi card with the look
 * (body, skin, anime hair, eyes, Taisho outfit, height, shuffle), centre the
 * character on an enso ring (drag to turn), right a washi card with the
 * character name and Create. Same Taisho kit as the faction picker: washi,
 * ink frames, hanko seals, brush strokes, faction colours (sun or blood).</p>
 *
 * <p>Nothing is saved until Create: the server checks the name, creates the
 * character and answers ({@link #onResult}). Esc goes back to the faction
 * picker.</p>
 */
public final class CharacterCreationScreen extends Screen {

    private static final int FOOTER_H = 20;
    private static final int PANEL_TOP = 36;
    /** Tip dye choices: a "none" swatch first, then every hair colour. */
    private static final int[] TIP_COLOURS = buildTipColours();

    private static int[] buildTipColours() {
        int[] out = new int[Appearance.HAIR_COLOURS.length + 1];
        out[0] = PAPER_SHADE;
        System.arraycopy(Appearance.HAIR_COLOURS, 0, out, 1, Appearance.HAIR_COLOURS.length);
        return out;
    }

    private static final ResourceLocation PREVIEW_ID = KIMETSUETERNALNIGHT.id("character_skin/preview");

    private final boolean demon;
    private final int accent;
    private final int accentLight;
    private final Appearance look;
    private final Random random = new Random();

    private EditBox nameBox;
    private String serverError = "";
    private boolean waiting;
    private int animationTick;

    // Preview.
    private DynamicTexture previewTexture;
    private PlayerSkin previewSkin;
    private PreviewDoll doll;
    private float yaw;
    private boolean draggingDoll;
    private boolean draggingHeight;
    private int heightTrackX;
    private int heightTrackW;

    // Click zones rebuilt every frame.
    private record Zone(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Zone> zones = new ArrayList<>();

    public CharacterCreationScreen(boolean demon) {
        super(Component.literal("Character Creation"));
        this.demon = demon;
        this.accent = demon ? BLOOD : SUN_DARK;
        this.accentLight = demon ? BLOOD_LIGHT : SUN_MID;
        this.look = Appearance.random(random, 0, demon);
        this.look.eyes = 0;
        this.look.height = 0;
    }

    // ---------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------

    @Override
    protected void init() {
        String keep = nameBox == null ? "" : nameBox.getValue();
        int[] right = rightPanel();
        int boxX = right[0] + 12;
        int boxW = right[2] - 24;
        nameBox = new EditBox(font, boxX + 3, nameBoxY() + 4, boxW - 6, 10, Component.literal("Character name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(Appearance.NAME_MAX);
        nameBox.setFilter(s -> s.chars().allMatch(ch -> ch == '_' || ch < 128 && Character.isLetterOrDigit(ch)));
        nameBox.setTextColor(INK);
        nameBox.setTextColorUneditable(INK_FADE);
        nameBox.setHint(Component.literal("Your name").withColor(INK_FADE));
        nameBox.setValue(keep);
        nameBox.setResponder(value -> serverError = "");
        addRenderableWidget(nameBox);
        setInitialFocus(nameBox);
        refreshPreview();
    }

    private int[] leftPanel() {
        int pw = Math.max(150, Math.min(220, (int) (width * 0.34f)));
        return new int[]{10, PANEL_TOP, pw, height - FOOTER_H - 8 - PANEL_TOP};
    }

    private int[] rightPanel() {
        int pw = Math.max(140, Math.min(200, (int) (width * 0.30f)));
        return new int[]{width - 10 - pw, PANEL_TOP, pw, height - FOOTER_H - 8 - PANEL_TOP};
    }

    private int nameBoxY() {
        return rightPanel()[1] + 66;
    }

    private void refreshPreview() {
        if (minecraft == null) {
            return;
        }
        if (previewTexture == null) {
            NativeImage image = new NativeImage(64, 64, true);
            SkinPainter.paint(image, look);
            previewTexture = new DynamicTexture(PREVIEW_ID::toString, image);
            minecraft.getTextureManager().register(PREVIEW_ID, previewTexture);
        } else {
            SkinPainter.paint(previewTexture.getPixels(), look);
            previewTexture.upload();
        }
        ClientAppearance.mapLook(PREVIEW_ID, look); // the 3D hair layer reads the look from the skin
        ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(PREVIEW_ID, PREVIEW_ID);
        previewSkin = PlayerSkin.insecure(asset, null, null, look.female() ? PlayerModelType.SLIM : PlayerModelType.WIDE);
    }

    private void changed() {
        look.clamp(demon);
        refreshPreview();
        ClientSfx.ui(KimetsuSounds.UI_CLICK);
    }

    @Override
    public void removed() {
        if (minecraft != null && previewTexture != null) {
            ClientAppearance.unmapLook(PREVIEW_ID);
            minecraft.getTextureManager().release(PREVIEW_ID);
            previewTexture = null;
        }
        super.removed();
    }

    @Override
    public void tick() {
        animationTick++;
        if (!draggingDoll) {
            // Settle slowly back toward the front.
            yaw *= 0.96f;
        }
    }

    // ---------------------------------------------------------------------
    // Render
    // ---------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Painted fully in render().
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        zones.clear();
        int w = width;
        int h = height;
        float phase = animationTick + partialTick;

        drawBackdrop(g, w, h, phase);
        drawTitle(g, w);

        int[] lp = leftPanel();
        int[] rp = rightPanel();
        int midL = lp[0] + lp[2];
        int midR = rp[0];
        drawPreview(g, (midL + midR) / 2, PANEL_TOP, h - FOOTER_H - 8, phase);

        drawPanel(g, lp, "YOUR LOOK", "容姿", 401);
        drawAppearance(g, lp, mouseX, mouseY);
        drawPanel(g, rp, "IDENTITY", "名", 402);
        drawNamePanel(g, rp, mouseX, mouseY);

        drawFooter(g, w, h);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBackdrop(GuiGraphics g, int w, int h, float phase) {
        if (demon) g.fillGradient(0, 0, w, h, 0xFF0C0206, 0xFF3C0712);
        else g.fillGradient(0, 0, w, h, 0xFF0D1226, 0xFF4A2616);
        // Faint ichimatsu checks: a few hundred fills, never per-pixel patterns on the whole screen.
        int cell = 20;
        int a = withAlpha(demon ? BLOOD_LIGHT : SUN_MID, 0x0C);
        for (int cy = 0; cy * cell < h; cy++) {
            for (int cx = (cy & 1); cx * cell < w; cx += 2) {
                g.fill(cx * cell, cy * cell, Math.min(w, cx * cell + cell), Math.min(h, cy * cell + cell), a);
            }
        }
        // Drifting embers or petals.
        for (int i = 0; i < 18; i++) {
            int hv = hash(i, 3, demon ? 17 : 5);
            int x = Math.floorMod(hv + (int) (Math.sin((phase + i * 9) * 0.03f) * 8), Math.max(1, w));
            int y = h - (int) ((phase * (0.4f + (hv >>> 20 & 3) * 0.15f) + (hv >>> 8 & 255) * 3) % (h + 20));
            g.fill(x, y, x + 2, y + 1 + (i & 1), withAlpha((i & 1) == 0 ? accentLight : accent, 0x90));
        }
    }

    private void drawTitle(GuiGraphics g, int w) {
        String title = "A NEW LIFE · 新生";
        int tw = Math.max(150, font.width(title) + 70);
        int x = (w - tw) / 2;
        g.fill(x + 3, 9, x + tw + 3, 31, 0x66000000);
        washi(g, x, 6, tw, 22, 77);
        inkFrame(g, x, 6, tw, 22, 1, INK, 78);
        hanko(g, font, x + 5, 9, 16, "作", 79);
        g.drawCenteredString(font, title, x + tw / 2 + 8, 10, INK);
        brushStroke(g, x + 28, 21, tw - 40, 2, GOLD, 80);
    }

    private void drawPanel(GuiGraphics g, int[] p, String title, String kanji, int seed) {
        int x = p[0], y = p[1], w = p[2], h = p[3];
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x80000000);
        washi(g, x, y, w, h, seed);
        if (demon) checker(g, x, y, w, 6, 3, BLOOD_DARK, BLOOD_OUTLINE);
        else checker(g, x, y, w, 6, 3, CHECK_GREEN, CHECK_BLACK);
        inkFrame(g, x, y, w, h, 1, INK, seed + 3);
        String head = title + " · " + kanji;
        g.drawCenteredString(font, head, x + w / 2, y + 11, INK);
        g.fill(x + 10, y + 22, x + w - 10, y + 23, INK_SOFT);
        brushStroke(g, x + w / 2 - 24, y + 24, 48, 2, accent, seed + 5);
    }

    // ----- Left: appearance -----

    private void drawAppearance(GuiGraphics g, int[] p, int mx, int my) {
        int x = p[0] + 8;
        int top = p[1] + 30;
        int bottom = p[1] + p[3] - 8;
        int shuffleH = 14;
        int rows = 10;
        int rowH = Math.max(12, Math.min(22, (bottom - top - shuffleH - 4) / rows));
        int labelW = 50;
        int cx = x + labelW;
        int cw = p[2] - 16 - labelW;
        int ch = Math.min(12, rowH - 2);

        int y = top;
        label(g, "Frame", x, y, rowH);
        int half = (cw - 3) / 2;
        toggle(g, cx, rowCtrlY(y, rowH, ch), half, ch, "Man", look.body == 0, mx, my, () -> { look.body = 0; changed(); });
        toggle(g, cx + half + 3, rowCtrlY(y, rowH, ch), cw - half - 3, ch, "Woman", look.body == 1, mx, my, () -> { look.body = 1; changed(); });
        y += rowH;

        label(g, "Complexion", x, y, rowH);
        swatches(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.SKIN_TONES, look.skin, mx, my, i -> look.skin = i);
        y += rowH;

        label(g, "Hairstyle", x, y, rowH);
        stepper(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.hairNames(look.body)[look.hair], mx, my,
                d -> look.hair = Math.floorMod(look.hair + d, HairStyles.COUNT));
        y += rowH;

        label(g, "Hair Dye", x, y, rowH);
        swatches(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.HAIR_COLOURS, look.hairColour, mx, my, i -> look.hairColour = i);
        y += rowH;

        label(g, "Tip Dye", x, y, rowH);
        swatches(g, cx, rowCtrlY(y, rowH, ch), cw, ch, TIP_COLOURS, look.hairColour2, mx, my, i -> look.hairColour2 = i, true);
        y += rowH;

        label(g, "Gaze", x, y, rowH);
        int eyeCount = demon ? Appearance.EYES.length : Appearance.EYES.length - 1;
        stepper(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.EYES[look.eyes], mx, my,
                d -> look.eyes = Math.floorMod(look.eyes + d, eyeCount));
        y += rowH;

        label(g, "Iris", x, y, rowH);
        swatches(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.EYE_COLOURS, look.eyeColour, mx, my, i -> look.eyeColour = i);
        y += rowH;

        label(g, "Outfit", x, y, rowH);
        stepper(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.OUTFITS[look.outfit], mx, my,
                d -> look.outfit = Math.floorMod(look.outfit + d, Appearance.OUTFITS.length));
        y += rowH;

        label(g, "Fabric", x, y, rowH);
        swatches(g, cx, rowCtrlY(y, rowH, ch), cw, ch, Appearance.OUTFIT_COLOURS, look.outfitColour, mx, my, i -> look.outfitColour = i);
        y += rowH;

        label(g, "Stature", x, y, rowH);
        heightSlider(g, cx, rowCtrlY(y, rowH, ch), cw, ch);
        y += rowH;

        int sy = Math.max(y + 2, bottom - shuffleH);
        woodButton(g, x, sy, p[2] - 16, shuffleH, "RANDOMISE · 運", mx, my, () -> {
            Appearance r = Appearance.random(random, look.body, demon);
            look.skin = r.skin;
            look.hair = r.hair;
            look.hairColour = r.hairColour;
            look.hairColour2 = r.hairColour2;
            look.eyes = r.eyes;
            look.eyeColour = r.eyeColour;
            look.outfit = r.outfit;
            look.outfitColour = r.outfitColour;
            look.height = r.height;
            changed();
        });
    }

    private static int rowCtrlY(int y, int rowH, int ch) {
        return y + (rowH - ch) / 2;
    }

    private void label(GuiGraphics g, String text, int x, int y, int rowH) {
        text(g, font, text, x, y + (rowH - 7) / 2.0f, 0.8f, INK_SOFT, false);
    }

    private void toggle(GuiGraphics g, int x, int y, int w, int h, String text, boolean on,
                        int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, on ? accent : hover ? PAPER : PAPER_SHADE);
        inkFrame(g, x, y, w, h, 1, on ? INK : INK_SOFT, x + y);
        if (hover && !on) g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, GOLD);
        text(g, font, text, x + w / 2.0f, y + (h - 7) / 2.0f, 0.8f, on ? PAPER : INK, true);
        zones.add(new Zone(x, y, w, h, action));
    }

    private interface Pick {
        void set(int index);
    }

    private void swatches(GuiGraphics g, int x, int y, int w, int h, int[] colors, int selected,
                          int mx, int my, Pick pick) {
        swatches(g, x, y, w, h, colors, selected, mx, my, pick, false);
    }

    private void swatches(GuiGraphics g, int x, int y, int w, int h, int[] colors, int selected,
                          int mx, int my, Pick pick, boolean noneFirst) {
        int n = colors.length;
        int step = Math.max(5, Math.min(h + 1, w / n));
        int size = step - 1;
        int sy = y + (h - size) / 2;
        for (int i = 0; i < n; i++) {
            int sx = x + i * step;
            boolean on = i == selected;
            boolean hover = mx >= sx && mx < sx + size && my >= sy && my < sy + size;
            if (on) {
                g.fill(sx - 2, sy - 2, sx + size + 2, sy + size + 2, INK);
                g.fill(sx - 1, sy - 1, sx + size + 1, sy + size + 1, GOLD);
            } else {
                g.fill(sx, sy, sx + size, sy + size, hover ? INK : INK_SOFT);
            }
            g.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, colors[i]);
            if (noneFirst && i == 0) {
                // "No second colour": a crossed-out paper swatch.
                for (int k = 2; k < size - 2; k++) {
                    g.fill(sx + k, sy + size - 1 - k, sx + k + 1, sy + size - k, INK_SOFT);
                }
            }
            int index = i;
            zones.add(new Zone(sx, sy, size, size, () -> { pick.set(index); changed(); }));
        }
    }

    private interface Step {
        void move(int delta);
    }

    private void stepper(GuiGraphics g, int x, int y, int w, int h, String value, int mx, int my, Step step) {
        int bw = Math.max(12, h + 2);
        arrowButton(g, x, y, bw, h, "<", mx, my, () -> { step.move(-1); changed(); });
        arrowButton(g, x + w - bw, y, bw, h, ">", mx, my, () -> { step.move(1); changed(); });
        g.fill(x + bw + 2, y + h - 1, x + w - bw - 2, y + h, PAPER_DARK);
        text(g, font, value, x + w / 2.0f, y + (h - 7) / 2.0f, 0.8f, INK, true);
    }

    private void arrowButton(GuiGraphics g, int x, int y, int w, int h, String glyph, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, hover ? WOOD_LIGHT : WOOD);
        g.fill(x, y, x + w, y + 1, GOLD);
        g.fill(x, y + h - 1, x + w, y + h, INK);
        g.drawCenteredString(font, glyph, x + w / 2, y + (h - 8) / 2, hover ? SUN_LIGHT : PAPER);
        zones.add(new Zone(x, y, w, h, action));
    }

    private void woodButton(GuiGraphics g, int x, int y, int w, int h, String text, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x60000000);
        g.fill(x, y, x + w, y + h, hover ? WOOD_LIGHT : WOOD);
        g.fill(x, y, x + w, y + 1, GOLD);
        g.fill(x, y + h - 1, x + w, y + h, INK);
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, hover ? SUN_LIGHT : PAPER);
        zones.add(new Zone(x, y, w, h, action));
    }

    private void heightSlider(GuiGraphics g, int x, int y, int w, int h) {
        String value = (look.height > 0 ? "+" : "") + look.height + "%";
        int valueW = font.width("+8%") + 4;
        int tx = x + 3;
        int tw = w - valueW - 6;
        heightTrackX = tx;
        heightTrackW = tw;
        int cy = y + h / 2;
        g.fill(tx, cy - 1, tx + tw, cy + 1, PAPER_DARK);
        float t = (look.height - Appearance.MIN_HEIGHT) / (float) (Appearance.MAX_HEIGHT - Appearance.MIN_HEIGHT);
        int knob = tx + Math.round(t * tw);
        int mid = tx + tw / 2;
        g.fill(Math.min(mid, knob), cy - 1, Math.max(mid, knob), cy + 1, accent);
        g.fill(mid, cy - 3, mid + 1, cy + 3, INK_SOFT);
        g.fill(knob - 3, cy - 4, knob + 3, cy + 4, INK);
        g.fill(knob - 2, cy - 3, knob + 2, cy + 3, HANKO);
        text(g, font, value, x + w - valueW + 2, y + (h - 7) / 2.0f, 0.8f, INK, false);
        zones.add(new Zone(tx - 4, y, tw + 8, h, () -> draggingHeight = true));
    }

    private void setHeightFromMouse(double mx) {
        float t = (float) ((mx - heightTrackX) / Math.max(1, heightTrackW));
        t = Math.max(0, Math.min(1, t));
        int value = Math.round(Appearance.MIN_HEIGHT + t * (Appearance.MAX_HEIGHT - Appearance.MIN_HEIGHT));
        if (value != look.height) {
            look.height = value;
            ClientSfx.ui(KimetsuSounds.UI_CLICK, 0.5F, 1.4F);
        }
    }

    // ----- Centre: preview -----

    private void drawPreview(GuiGraphics g, int cx, int top, int bottom, float phase) {
        int floorY = bottom - 34;
        int avail = floorY - top - 12;
        float scale = Math.max(20, Math.min(avail / 2.0f, 110));
        // Enso floor ring in the faction colour.
        int ringR = (int) (scale * 0.55f);
        for (int i = 0; i < 3; i++) {
            int a = 0x30 - i * 0x0C;
            g.fill(cx - ringR + i * 6, floorY - 1 - i, cx + ringR - i * 6, floorY + 2 + i, withAlpha(accent, a));
        }
        enso(g, cx, floorY, ringR / 3, 2, phase * 0.01, Math.PI * 1.8, withAlpha(accentLight, 0xA0), 9);

        if (minecraft != null && minecraft.level != null && previewSkin != null) {
            if (doll == null) {
                doll = new PreviewDoll(minecraft);
            }
            float bodyYaw = 180.0f + yaw;
            doll.setYRot(bodyYaw);
            doll.setYBodyRot(bodyYaw);
            doll.setYHeadRot(bodyYaw);
            float s = scale * (1.0f + look.height / 100.0f);
            int r = (int) (s * 2.3f);
            Quaternionf upright = new Quaternionf().rotateZ((float) Math.PI);
            InventoryScreen.renderEntityInInventory(g, cx - r, floorY - r, cx + r, floorY + r, s,
                    new Vector3f(0, 0, 0), upright, new Quaternionf(), doll);
        }
        zones.add(new Zone(cx - (int) scale, top, (int) scale * 2, floorY - top + 4, () -> draggingDoll = true));

        // Name plate.
        String shown = nameBox == null || nameBox.getValue().isEmpty() ? "???" : nameBox.getValue();
        int pw = Math.max(60, font.width(shown) + 20);
        washi(g, cx - pw / 2, floorY + 8, pw, 14, 91);
        inkFrame(g, cx - pw / 2, floorY + 8, pw, 14, 1, INK, 92);
        g.drawCenteredString(font, shown, cx, floorY + 11, INK);
        text(g, font, "SPIN WITH MOUSE", cx, floorY + 26, 0.75f, PAPER_SHADE, true);
    }

    // ----- Right: name -----

    private void drawNamePanel(GuiGraphics g, int[] p, int mx, int my) {
        int x = p[0] + 12;
        int w = p[2] - 24;
        int y = p[1] + 32;

        // Chosen path.
        hanko(g, font, x, y, 18, demon ? "鬼" : "人", demon ? 32 : 31);
        g.drawString(font, demon ? "DEMON" : "SLAYER CORPS", x + 24, y + 1, INK, false);
        text(g, font, "Esc: pick another path", x + 24, y + 11, 0.75f, INK_FADE, false);

        int by = nameBoxY();
        text(g, font, "The name this world will know", x, by - 10, 0.8f, INK_SOFT, false);
        boolean focused = nameBox != null && nameBox.isFocused();
        g.fill(x, by, x + w, by + 16, focused ? PAPER : PAPER_SHADE);
        g.fill(x, by + 15, x + w, by + 17, focused ? GOLD : INK_SOFT);
        zones.add(new Zone(x, by, w, 17, () -> { if (nameBox != null) setFocused(nameBox); }));

        String value = nameBox == null ? "" : nameBox.getValue();
        boolean valid = Appearance.isValidName(value);
        int ruleColor = value.isEmpty() || valid ? INK_FADE : HANKO;
        text(g, font, "3-16 characters: A-Z, 0-9 and _", x, by + 21, 0.8f, ruleColor, false);
        if (!serverError.isEmpty()) {
            text(g, font, serverError, x, by + 31, 0.8f, HANKO, false);
        }

        int ty = by + 46;
        List<FormattedCharSequence> lines = font.split(Component.literal(
                "This name and this look are all anyone will ever see. Your account name and own "
                        + "skin stay hidden. Only an admin can rename you."), w);
        int createY = p[1] + p[3] - 26;
        for (FormattedCharSequence line : lines) {
            if (ty + 9 > createY - 4) break;
            g.drawString(font, line, x, ty, INK_SOFT, false);
            ty += 10;
        }

        // Create button.
        boolean ready = valid && !waiting;
        boolean hover = ready && mx >= x && mx < x + w && my >= createY && my < createY + 18;
        g.fill(x + 2, createY + 2, x + w + 2, createY + 20, 0x60000000);
        g.fill(x, createY, x + w, createY + 18, ready ? (hover ? HANKO_LIGHT : HANKO) : PAPER_DARK);
        inkFrame(g, x, createY, w, 18, 1, ready ? HANKO_DARK : INK_FADE, 93);
        String label = waiting ? "WEAVING FATE..." : "BEGIN LIFE · 決定";
        g.drawCenteredString(font, label, x + w / 2, createY + 5, ready ? PAPER : INK_FADE);
        zones.add(new Zone(x, createY, w, 18, this::create));
    }

    private void drawFooter(GuiGraphics g, int w, int h) {
        g.fill(0, h - FOOTER_H, w, h, 0xF00A0605);
        g.fill(0, h - FOOTER_H, w, h - FOOTER_H + 1, HANKO_DARK);
        String controls = "CLICK  PICK      DRAG  SPIN      ENTER  決定 · BEGIN      ESC  BACK";
        g.drawCenteredString(font, controls, w / 2, h - FOOTER_H + 6, PAPER_SHADE);
    }

    // ---------------------------------------------------------------------
    // Actions
    // ---------------------------------------------------------------------

    private void create() {
        if (waiting || nameBox == null) {
            return;
        }
        String name = nameBox.getValue().trim();
        if (!Appearance.isValidName(name)) {
            serverError = "Name must be 3 to 16 letters, numbers or _.";
            ClientSfx.ui(KimetsuSounds.UI_DENY);
            return;
        }
        waiting = true;
        serverError = "";
        ClientSfx.ui(KimetsuSounds.UI_SELECT);
        ClientPlayNetworking.send(new AppearanceSync.CreatePayload(demon ? "DEMON" : "HUMAN", name,
                look.copy().clamp(demon).toArray()));
    }

    /** Server answer to Create. */
    public void onResult(boolean ok, String message) {
        waiting = false;
        if (ok) {
            if (minecraft != null) minecraft.setScreen(null);
            return;
        }
        serverError = message;
        ClientSfx.ui(KimetsuSounds.UI_DENY);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(new FactionSelectionScreen());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == 257 || key == 335) { // Enter
            create();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && (nameBox == null || !nameBox.isMouseOver(event.x(), event.y()))) {
            for (int i = zones.size() - 1; i >= 0; i--) {
                Zone zone = zones.get(i);
                if (zone.contains(event.x(), event.y())) {
                    zone.action().run();
                    if (draggingHeight) {
                        setHeightFromMouse(event.x());
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingDoll) {
            yaw = (yaw - (float) dragX * 1.6f) % 360.0f;
            return true;
        }
        if (draggingHeight) {
            setHeightFromMouse(event.x());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingHeight) {
            draggingHeight = false;
            look.clamp(demon);
            refreshPreview();
        }
        draggingDoll = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------------
    // Preview entity
    // ---------------------------------------------------------------------

    private final class PreviewDoll extends RemotePlayer {
        private PreviewDoll(Minecraft minecraft) {
            super(minecraft.level, new GameProfile(UUID.nameUUIDFromBytes("kimetsu:creation_preview".getBytes()),
                    "preview"));
        }

        @Override
        public PlayerSkin getSkin() {
            return previewSkin;
        }
    }
}
