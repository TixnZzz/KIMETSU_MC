package com.kimetsu.eternalnight.client.hud;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.client.ClientProfile;
import com.kimetsu.eternalnight.client.dash.DashClient;
import com.kimetsu.eternalnight.client.sheath.SheathClient;
import com.kimetsu.eternalnight.dash.DashConfig;
import com.kimetsu.eternalnight.progression.ProfileSyncPayload;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;

import java.util.Locale;
import java.util.Map;

import static com.kimetsu.eternalnight.client.ui.TaishoUi.*;

/**
 * Taisho nameplate in the top-left corner: the player's own face in an ink
 * frame with a race seal, then a washi strip with rank and level, an HP bar,
 * armour plates and a stamina row.
 *
 * <p>Replaces the vanilla hearts, armour row and XP bar/level (the jump bar
 * still shows while riding). Stamina is the dash charges until a real stamina
 * pool exists. Motion stays small: HP drops at once and leaves a pale trail
 * that drains, heals rise with a gold glint, a hit nudges the plate and
 * reddens the face, and entering combat mode turns the frame hanko red and
 * stamps a small 戦 seal.</p>
 */
public final class VitalsHud {

    /** Kept off the screen edge (GUI units). */
    private static final int X = 10;
    private static final int Y = 10;
    private static final int FACE_BOX = 44;
    private static final int FACE = 32;
    private static final int STRIP_X = X + FACE_BOX + 6;
    private static final int STRIP_W = 150;
    private static final int STRIP_H = 44;
    /** Left column of the strip that holds the row kanji. */
    private static final int LABEL_W = 13;
    private static final int BAR_W = 94;
    private static final int TUBE_W = 10;

    /** Same quiet window as SheathServer.COMBAT_TIMEOUT (6 s). */
    private static final long COMBAT_MS = 6000L;

    private static final int STEEL = 0xFF9AA6B2;
    private static final int STEEL_LIGHT = 0xFFDDE4EA;
    private static final int STEEL_DARK = 0xFF4E5964;
    private static final int POISON = 0xFF6E8F2A;
    private static final int WITHER = 0xFF3B3129;

    private static final Map<String, String> RANK_KANJI = Map.ofEntries(
            Map.entry("KINOE", "甲"), Map.entry("KINOTO", "乙"), Map.entry("HINOE", "丙"),
            Map.entry("HINOTO", "丁"), Map.entry("TSUCHINOE", "戊"), Map.entry("TSUCHINOTO", "己"),
            Map.entry("KANOE", "庚"), Map.entry("KANOTO", "辛"), Map.entry("MIZUNOE", "壬"),
            Map.entry("MIZUNOTO", "癸"), Map.entry("HASHIRA", "柱"), Map.entry("UNRANKED", "無"),
            Map.entry("LOWER_MOON", "下"), Map.entry("UPPER_MOON", "上"));

    // Animation state (client, one local player).
    private static int playerId = Integer.MIN_VALUE;
    private static long lastMs;
    private static float lastHealth = -1;
    private static float shown;
    private static float ghost;
    private static long ghostHoldUntil;
    private static long hitAt = -100000L;
    private static long healAt = -100000L;
    private static long activeAt = -100000L;
    private static long combatSince = -100000L;
    private static boolean combat;
    private static float combatT;
    private static int lastCharges = -1;
    private static long spentAt = -100000L;
    private static int spentIndex;

    private VitalsHud() {
    }

    /** Call after InventoryHud wrapped the vitals, so these replacements win. */
    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> (g, d) -> { });
        HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, original -> (g, d) -> { });
        // Food is the bamboo tube beside the plate.
        HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, original -> (g, d) -> { });
        HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, original -> (g, d) -> { });
        // The info bar is the XP bar, the locator bar or the mount jump bar: keep only the jump bar.
        HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, original -> (g, d) -> {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.jumpableVehicle() != null) {
                original.render(g, d);
            }
        });
        HudAutoShot.register();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                KIMETSUETERNALNIGHT.id("vitals"), VitalsHud::render);
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()
                || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - lastMs) / 1000.0F);
        lastMs = now;
        if (player.getId() != playerId) {
            reset(player, now);
        }
        float max = Math.max(1.0F, player.getMaxHealth());
        float health = Math.max(0.0F, Math.min(max, player.getHealth()));
        track(player, health, max, now, dt);

        // Hit nudge: one-pixel shake for 160 ms.
        int shake = now - hitAt < 160L ? ((now / 40L) % 2 == 0 ? 1 : -1) : 0;
        g.pose().pushMatrix();
        g.pose().translate(shake, 0.0F);

        ProfileSyncPayload p = ClientProfile.get();
        boolean demon = Faction.DEMON.name().equals(p.faction());
        boolean threadArt = SkillArts.THREAD.equals(p.art());
        drawPortrait(g, mc.font, player, p, demon, health / max, now);
        drawStrip(g, mc.font, player, p, demon, threadArt, health, max, now, delta);

        g.pose().popMatrix();
    }

    // ------------------------------------------------------------------ state

    private static void reset(LocalPlayer player, long now) {
        playerId = player.getId();
        lastHealth = player.getHealth();
        shown = lastHealth;
        ghost = lastHealth;
        hitAt = healAt = activeAt = combatSince = -100000L;
        combat = false;
        combatT = 0.0F;
        lastCharges = -1;
        lastMs = now;
    }

    private static void track(LocalPlayer player, float health, float max, long now, float dt) {
        if (health < lastHealth - 0.01F) {
            ghost = Math.max(ghost, lastHealth);
            ghostHoldUntil = now + 420L;
            hitAt = now;
            activeAt = now;
            shown = health;
        } else if (health > lastHealth + 0.01F) {
            healAt = now;
        }
        lastHealth = health;
        if (shown < health) {
            shown = Math.min(health, shown + Math.max(max * 0.6F * dt, (health - shown) * Math.min(1.0F, dt * 9.0F)));
        } else {
            shown = health;
        }
        if (now > ghostHoldUntil) {
            ghost = Math.max(health, ghost - max * 0.75F * dt);
        }
        if (ghost < health) {
            ghost = health;
        }

        if (player.swinging || SheathClient.isDrawn(player)) {
            activeAt = now;
        }
        boolean nowCombat = now - activeAt < COMBAT_MS;
        if (nowCombat && !combat) {
            combatSince = now;
        }
        combat = nowCombat;
        float target = combat ? 1.0F : 0.0F;
        combatT += (target - combatT) * Math.min(1.0F, dt * (combat ? 10.0F : 4.0F));
        if (Math.abs(combatT - target) < 0.005F) {
            combatT = target;
        }
    }

    // ------------------------------------------------------------------ portrait

    private static void drawPortrait(GuiGraphics g, Font font, LocalPlayer player, ProfileSyncPayload p,
                                     boolean demon, float frac, long now) {
        int x = X;
        int y = Y;
        int frameColor = lerpColor(INK, HANKO_DARK, combatT);
        if (frac <= 0.25F && frac > 0.0F) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(now / 1000.0 * Math.PI * 2.0);
            frameColor = lerpColor(frameColor, BLOOD, pulse);
        }

        g.fill(x + 2, y + 2, x + FACE_BOX + 2, y + FACE_BOX + 2, 0x55000000);
        washi(g, x, y, FACE_BOX, FACE_BOX, 31);
        // Faction backing behind the face: ichimatsu for the Corps, blood for demons.
        int in = (FACE_BOX - FACE) / 2;
        if (demon) {
            checker(g, x + in - 1, y + in - 1, FACE + 2, FACE + 2, 4, BLOOD_DARK, BLOOD_OUTLINE);
        } else {
            checker(g, x + in - 1, y + in - 1, FACE + 2, FACE + 2, 4, CHECK_GREEN, CHECK_BLACK);
        }
        float hurt = Math.max(0.0F, 1.0F - (now - hitAt) / 300.0F);
        int tint = lerpColor(0xFFFFFFFF, 0xFFFF7060, hurt);
        PlayerFaceRenderer.draw(g, player.getSkin(), x + in, y + in, FACE, tint);
        inkFrame(g, x, y, FACE_BOX, FACE_BOX, 2, frameColor, 11);

        // Level tag on the top-left corner.
        String level = String.valueOf(Math.max(1, p.level()));
        int lw = font.width(level) + 4;
        g.fill(x - 1, y - 1, x + lw, y + 9, INK);
        g.drawString(font, level, x + 2, y, PAPER, false);

        // Race seal on the corner.
        String race = !p.hasCharacter() ? "?" : demon ? "鬼" : "人";
        hanko(g, font, x + FACE_BOX - 11, y + FACE_BOX - 11, 14, race, 5);
        drawCombatSeal(g, font, x + FACE_BOX - 11, y - 3, now);
    }

    // ------------------------------------------------------------------ strip

    private static void drawStrip(GuiGraphics g, Font font, LocalPlayer player, ProfileSyncPayload p,
                                  boolean demon, boolean threadArt, float health, float max, long now,
                                  DeltaTracker delta) {
        int x = STRIP_X;
        int y = Y;
        int paper = withAlpha(PAPER, 0xE6 + Math.round(0x19 * combatT));
        washi(g, x, y, STRIP_W, STRIP_H, 47, paper, withAlpha(PAPER_SHADE, 0xE6), withAlpha(PAPER_FIBER, 0xD0));
        inkFrame(g, x, y, STRIP_W, STRIP_H, 1, lerpColor(INK_SOFT, HANKO_DARK, combatT), 23);

        // Haori band along the bottom: ichimatsu for the Corps, blood checks for demons.
        checker(g, x + 2, y + STRIP_H - 4, STRIP_W - 4, 2, 2,
                demon ? BLOOD_DARK : CHECK_GREEN, demon ? BLOOD_OUTLINE : CHECK_BLACK);

        // Row 0: rank kanji + rank name, faction on the right.
        int ty = y + 5;
        String rankKey = p.rank() == null ? "" : p.rank().toUpperCase(Locale.ROOT);
        String rankText;
        if (p.hasCharacter()) {
            String kanji = RANK_KANJI.getOrDefault(rankKey, "");
            rankText = (kanji.isEmpty() ? "" : kanji + " ") + titleCase(rankKey.replace('_', ' '));
        } else {
            rankText = player.getGameProfile().name();
        }
        g.drawString(font, rankText, x + 6, ty, INK, false);
        if (p.hasCharacter()) {
            String faction = demon ? "Demon" : "Slayer Corps";
            g.drawString(font, faction, x + STRIP_W - 6 - font.width(faction), ty, INK_FADE, false);
        }
        g.fill(x + 6, ty + 10, x + STRIP_W - 6, ty + 11, withAlpha(INK_FADE, 0x60));

        int bx = x + 6 + LABEL_W;
        // Row 1: HP.
        label(g, font, "命", x + 6, y + 17, HANKO_DARK);
        drawHp(g, font, player, bx, y + 18, health, max, now);

        // Row 2: armour plates.
        label(g, font, "鎧", x + 6, y + 27, STEEL_DARK);
        drawArmor(g, font, player.getArmorValue(), bx, y + 29);

        // Row 3: stamina (dash charges).
        drawStamina(g, bx, y + 36, demon || threadArt, now, delta);

        // Food: a bamboo tube standing beside the plate.
        drawFoodTube(g, player, x + STRIP_W + 4, y, now);
    }

    private static void label(GuiGraphics g, Font font, String kanji, int x, int y, int color) {
        text(g, font, kanji, x, y, 0.85F, color, false);
    }

    private static void drawFoodTube(GuiGraphics g, LocalPlayer player, int x, int y, long now) {
        int w = TUBE_W;
        int h = STRIP_H;
        int food = player.getFoodData().getFoodLevel();
        float sat = player.getFoodData().getSaturationLevel();
        boolean hunger = player.hasEffect(MobEffects.HUNGER);

        g.fill(x + 1, y + 1, x + w + 1, y + h + 1, 0x55000000);
        // Bamboo wall.
        g.fill(x, y, x + w, y + h, INK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF5E7A2E);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0xFF9DBA5A);
        // Hollow inside.
        int ix = x + 3;
        int iw = w - 6;
        int top = y + 3;
        int bottom = y + h - 3;
        g.fill(ix, top, ix + iw, bottom, BLOOD_OUTLINE);
        int fillH = Math.round((bottom - top) * Math.min(20, food) / 20.0F);
        int body = hunger ? POISON : SUN_MID;
        int light = hunger ? 0xFFA9C45A : SUN_LIGHT;
        if (food <= 6 && food > 0) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(now / 1000.0 * Math.PI * 2.0);
            body = lerpColor(body, SUN_DARK, pulse);
        }
        if (fillH > 0) {
            g.fill(ix, bottom - fillH, ix + iw, bottom, body);
            g.fill(ix, bottom - fillH, ix + iw, bottom - fillH + 1, light);
        }
        // Saturation: a gold seam up the middle.
        int satH = Math.round((bottom - top) * Math.min(20.0F, sat) / 20.0F);
        if (satH > 0) {
            g.fill(ix + iw / 2, bottom - satH, ix + iw / 2 + 1, bottom, withAlpha(GOLD, 0xC0));
        }
        // Bamboo nodes.
        for (int ny : new int[]{y + h / 3, y + 2 * h / 3}) {
            g.fill(x, ny, x + w, ny + 1, INK);
            g.fill(x + 1, ny + 1, x + w - 1, ny + 2, 0xFF9DBA5A);
        }
        g.fill(x - 1, y, x + w + 1, y + 1, INK);
        g.fill(x - 1, y + h - 1, x + w + 1, y + h, INK);
    }

    private static void drawHp(GuiGraphics g, Font font, LocalPlayer player, int x, int y,
                               float health, float max, long now) {
        int h = 7;
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + h + 1, INK);
        g.fill(x, y, x + BAR_W, y + h, BLOOD_OUTLINE);

        int ghostW = Math.round(BAR_W * ghost / max);
        int fillW = Math.round(BAR_W * shown / max);
        if (ghostW > fillW) {
            g.fill(x + fillW, y, x + ghostW, y + h, 0xFFF2D7C4);
        }
        int body = BLOOD;
        int light = BLOOD_LIGHT;
        if (player.hasEffect(MobEffects.WITHER)) {
            body = WITHER;
            light = INK_FADE;
        } else if (player.hasEffect(MobEffects.POISON)) {
            body = POISON;
            light = 0xFFA9C45A;
        } else if (player.isFullyFrozen()) {
            body = WATER_MID2;
            light = WATER_LIGHT;
        }
        if (fillW > 0) {
            g.fill(x, y, x + fillW, y + h, body);
            g.fill(x, y, x + fillW, y + 1, light);
            g.fill(x, y + h - 1, x + fillW, y + h, BLOOD_DARK);
            // Brush-cut end: a ragged last column.
            if (fillW > 2) {
                g.fill(x + fillW - 1, y + 1, x + fillW, y + 2, BLOOD_OUTLINE);
                g.fill(x + fillW - 1, y + h - 2, x + fillW, y + h - 1, BLOOD_OUTLINE);
            }
        }
        // Hit flash.
        float flash = Math.max(0.0F, 1.0F - (now - hitAt) / 110.0F);
        if (flash > 0.0F) {
            g.fill(x, y, x + BAR_W, y + h, withAlpha(0xFFFFFF, Math.round(150 * flash)));
        }
        // Heal glint: a gold band runs across the filled part once.
        float heal = (now - healAt) / 380.0F;
        if (heal >= 0.0F && heal < 1.0F && fillW > 0) {
            int gx = x + Math.round(fillW * heal);
            g.fill(Math.max(x, gx - 2), y, Math.min(x + fillW, gx + 1), y + h, withAlpha(GOLD, 0xD0));
            g.fill(Math.max(x, gx - 1), y, Math.min(x + fillW, gx), y + h, withAlpha(SUN_LIGHT, 0xE0));
        }
        // Absorption: a gold line over the top.
        float absorb = player.getAbsorptionAmount();
        if (absorb > 0.0F) {
            int aw = Math.round(BAR_W * Math.min(1.0F, absorb / max));
            g.fill(x, y - 1, x + aw, y + 1, GOLD);
        }

        String num = (int) Math.ceil(player.getHealth()) + "/" + (int) Math.ceil(max);
        int nx = x + BAR_W + 4;
        g.drawString(font, num, nx, y, absorb > 0.0F ? 0xFF8A5A00 : INK, false);
    }

    private static void drawArmor(GuiGraphics g, Font font, int armor, int x, int y) {
        int plates = 10;
        int pw = 8;
        int gap = 1;
        for (int i = 0; i < plates; i++) {
            int px = x + i * (pw + gap);
            int units = Math.max(0, Math.min(2, armor - i * 2));
            g.fill(px, y, px + pw, y + 3, units == 0 ? withAlpha(PAPER_DARK, 0xC0) : STEEL_DARK);
            if (units > 0) {
                int w = units == 2 ? pw : 3;
                g.fill(px, y, px + w, y + 3, STEEL);
                g.fill(px, y, px + w, y + 1, STEEL_LIGHT);
            }
        }
        // Armour value, small, after the plates (where the HP numbers sit above).
        int nx = x + BAR_W + 4;
        g.drawString(font, String.valueOf(armor), nx, y - 2, armor > 0 ? STEEL_DARK : INK_FADE, false);
    }

    private static void drawStamina(GuiGraphics g, int x, int y, boolean silk, long now, DeltaTracker delta) {
        int max = Math.max(1, DashConfig.get().maxCharges());
        int charges = DashClient.charges();
        if (lastCharges >= 0 && charges < lastCharges) {
            spentAt = now;
            spentIndex = charges;
        }
        lastCharges = charges;
        float progress = DashClient.rechargeProgress(delta.getGameTimeDeltaPartialTick(false));

        int full = silk ? THREAD_SILK_MID : WATER_MID;
        int top = silk ? THREAD_SILK : WATER_LIGHT;
        int refill = silk ? withAlpha(THREAD_SILK_MID, 0x90) : withAlpha(WATER_MID2, 0x90);
        int gap = 2;
        int seg = (BAR_W - (max - 1) * gap) / max;
        for (int i = 0; i < max; i++) {
            int sx = x + i * (seg + gap);
            g.fill(sx - 1, y - 1, sx + seg + 1, y + 3, INK);
            g.fill(sx, y, sx + seg, y + 2, withAlpha(INK_SOFT, 0xFF));
            if (i < charges) {
                g.fill(sx, y, sx + seg, y + 2, full);
                g.fill(sx, y, sx + seg, y + 1, top);
            } else if (i == charges) {
                int w = Math.round(seg * progress);
                g.fill(sx, y, sx + w, y + 2, refill);
            }
            float spend = Math.max(0.0F, 1.0F - (now - spentAt) / 180.0F);
            if (i == spentIndex && spend > 0.0F) {
                g.fill(sx, y, sx + seg, y + 2, withAlpha(0xFFFFFF, Math.round(220 * spend)));
            }
        }
    }

    /** Small 戦 seal stamped while in combat mode; pops in, then sits still. */
    private static void drawCombatSeal(GuiGraphics g, Font font, int x, int y, long now) {
        if (combatT <= 0.01F) {
            return;
        }
        float t = Math.min(1.0F, (now - combatSince) / 220.0F);
        float scale = combat ? 1.0F + (1.0F - t) * 0.6F : 1.0F;
        int size = 14;
        g.pose().pushMatrix();
        g.pose().translate(x + size / 2.0F, y + size / 2.0F);
        g.pose().scale(scale, scale);
        g.pose().translate(-size / 2.0F, -size / 2.0F);
        if (combatT > 0.6F) {
            hanko(g, font, 0, 0, size, "刀", 17);
        } else {
            g.fill(0, 0, size, size, withAlpha(HANKO, Math.round(255 * combatT)));
        }
        g.pose().popMatrix();
    }

    private static String titleCase(String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        return value.charAt(0) + value.substring(1).toLowerCase(Locale.ROOT);
    }
}
