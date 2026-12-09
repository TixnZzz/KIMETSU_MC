package com.kimetsu.eternalnight.client.book;

import com.kimetsu.eternalnight.client.sound.ClientSfx;
import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.mojang.blaze3d.platform.Window;

import com.kimetsu.eternalnight.ability.ArtActionPayload;
import com.kimetsu.eternalnight.ability.BreathForm;
import com.kimetsu.eternalnight.ability.SkillArts;
import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.client.ClientProfile;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.KeyBindings;
import com.kimetsu.eternalnight.client.SkillBindings;
import com.kimetsu.eternalnight.client.mixin.SlotAccessor;
import com.kimetsu.eternalnight.client.screen.FactionSelectionScreen;
import com.kimetsu.eternalnight.inventory.WeaponSlot;
import com.kimetsu.eternalnight.item.KIMETSUItems;
import com.kimetsu.eternalnight.ability.AbilityHandler;
import com.kimetsu.eternalnight.progression.AllocateStatsPayload;
import com.kimetsu.eternalnight.progression.ProfileSyncPayload;
import com.kimetsu.eternalnight.progression.RequestProfilePayload;
import com.kimetsu.eternalnight.progression.StatBalance;
import com.kimetsu.eternalnight.progression.StatType;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static com.kimetsu.eternalnight.client.ui.TaishoUi.*;

/**
 * Character screen (key I). Replaces the vanilla survival inventory.
 *
 * <p>Look: a full-screen night scene (wisteria for slayers, blood moon and
 * spider lilies for demons). On it hang a kakejiku scroll with the character
 * and gear, and a stab-bound Taisho notebook (yotsume toji, indigo cover,
 * white thread) with red index tabs: Inventory, Stats, Skills. Everything is
 * drawn with plain fills, no vanilla textures.</p>
 *
 * <p>It runs on the player's own {@link InventoryMenu}, so item moves are the
 * normal, server-checked ones. The screen only moves slots onto its pages.</p>
 */
public final class CharacterBookScreen extends AbstractContainerScreen<InventoryMenu> {

    // ------------------------------------------------------------------
    // Layout (relative to leftPos / topPos)
    // ------------------------------------------------------------------

    private static final int W = 366;
    private static final int H = 204;
    private static final int TOP_ROOM = 16;
    /** Space kept free around the book when picking a GUI scale that fits. */
    private static final int FIT_MARGIN = 4;

    // Hanging scroll.
    private static final int S_W = 140;
    private static final int ARMOR_X = 6;
    private static final int COSTUME_X = S_W - 6 - 16;
    private static final int[] ROW_Y = {38, 58, 78, 98};
    private static final int WEAPON_Y = 122;
    private static final int MODEL_X0 = 28;
    private static final int MODEL_X1 = S_W - 28;
    private static final int MODEL_Y0 = 32;
    private static final int MODEL_Y1 = 142;

    // Notebook.
    private static final int N_X = 150;
    private static final int SPINE_W = 16;
    private static final int P_X = N_X + SPINE_W;
    private static final int P_W = 172;
    private static final int TAB_X = P_X + P_W;
    private static final int TAB_W = W - TAB_X;

    private static final int GRID_X = P_X + 5;
    /** Equipped-weapon card on the Inventory page. */
    private static final int CARD_Y = 28;
    private static final int CARD_H = 46;
    /** Bag: a 9 x 4 tansu chest (27 old inventory slots + 8 old hotbar slots + crest). */
    private static final int BAG_Y = 94;
    private static final int BAG_COLS = 9;
    private static final int BAG_ROWS = 4;

    private static final int VIEW_TOP = 82;
    private static final int VIEW_BOTTOM = 174;
    private static final int SKILL_VIEW_TOP = 34;
    private static final int STAT_ROW = 30;
    private static final int SKILL_ROW = 22;
    private static final int FOOTER_Y = 180;

    private static final int HIDDEN = -10000;

    /** Menu index of the hand slot (player inventory slot WeaponSlot.INDEX). */
    private static final int HAND_SLOT = InventoryMenu.USE_ROW_SLOT_START + WeaponSlot.INDEX;

    /** Helmet, chest, legs, feet: kabuto, do, hakama, tabi. */
    private static final String[] ARMOR_GLYPHS = {"兜", "胴", "袴", "足"};

    // Palette on top of TaishoUi.
    private static final int INDIGO = 0xFF1B2440;
    private static final int INDIGO_LIGHT = 0xFF2C3A63;
    private static final int THREAD = 0xFFEDE6D6;
    private static final int SLOT_FILL = 0xFFD9C7A0;
    private static final int RED_FILL = 0xFFE7C2B2;
    private static final int WISTERIA_LIGHT = 0xFFC9B2F0;
    private static final int WISTERIA = 0xFF9B7FD0;
    private static final int WISTERIA_DARK = 0xFF5E4796;
    private static final int VINE = 0xFF2E4A2A;
    private static final int LACQUER = 0xFF120D0B;
    private static final int LACQUER_LIGHT = 0xFF3A2A22;
    private static final int LACQUER_INNER = 0xFF1E1512;
    private static final int KIRI = 0xFFD8BE94;
    private static final int KIRI_ALT = 0xFFD2B68A;
    private static final int KIRI_DARK = 0xFF6B4A2C;

    private enum Tab {
        INVENTORY("Inventory", "袋"), STATS("Stats", "録"), SKILLS("Skills", "技");

        final String label;
        final String kanji;

        Tab(String label, String kanji) {
            this.label = label;
            this.kanji = kanji;
        }
    }

    /** Clickable area, rebuilt every frame while drawing. */
    private record Hit(int x, int y, int w, int h, int clipTop, int clipBottom, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
        }
    }

    private static final int NO_CLIP_TOP = Integer.MIN_VALUE;
    private static final int NO_CLIP_BOTTOM = Integer.MAX_VALUE;

    private static Tab lastTab = Tab.INVENTORY;

    private final Player player;
    private final int[][] home;
    private final int[] pending = new int[StatType.COUNT];
    private final List<Hit> hits = new ArrayList<>();

    private Tab tab = lastTab;
    private boolean kimetsu$opened;
    private double statsScroll;
    private double skillsScroll;
    private int statsContentH;
    private int skillsContentH;
    private int bindingForm = -1;
    private Component tooltip;

    public CharacterBookScreen(Player player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("Character"));
        this.player = player;
        this.imageWidth = W;
        this.imageHeight = H;

        home = new int[menu.slots.size()][2];
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            home[i][0] = slot.x;
            home[i][1] = slot.y;
        }
    }

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @Override
    protected void init() {
        if (!kimetsu$opened) {
            kimetsu$opened = true; // init also runs on resize: only the first one opens the book
            ClientSfx.ui(KimetsuSounds.UI_BOOK_OPEN);
        }
        fitGuiScale();
        super.init();
        topPos = Math.max(TOP_ROOM, (height - H - TOP_ROOM) / 2 + TOP_ROOM);
        layoutSlots();
        if (ClientPlayNetworking.canSend(RequestProfilePayload.TYPE)) {
            ClientPlayNetworking.send(RequestProfilePayload.INSTANCE);
        }
    }

    @Override
    public void removed() {
        for (int i = 0; i < menu.slots.size() && i < home.length; i++) {
            SlotAccessor slot = (SlotAccessor) menu.slots.get(i);
            slot.kimetsu$setX(home[i][0]);
            slot.kimetsu$setY(home[i][1]);
        }
        restoreGuiScale();
        ClientSfx.ui(KimetsuSounds.UI_BOOK_CLOSE);
        super.removed();
    }

    /**
     * Follows the player's GUI Scale like vanilla screens, but if the book
     * would not fit the window at that scale, steps the scale down (only
     * while this screen is open) until it does. Runs again on every resize.
     */
    private void fitGuiScale() {
        Window window = minecraft.getWindow();
        int wanted = normalGuiScale();
        int scale = wanted;
        while (scale > 1 && (window.getWidth() / scale < W + 2 * FIT_MARGIN
                || window.getHeight() / scale < H + TOP_ROOM + 2 * FIT_MARGIN)) {
            scale--;
        }
        if (scale != window.getGuiScale()) {
            window.setGuiScale(scale);
        }
        width = window.getGuiScaledWidth();
        height = window.getGuiScaledHeight();
    }

    private void restoreGuiScale() {
        Window window = minecraft.getWindow();
        int normal = normalGuiScale();
        if (window.getGuiScale() != normal) {
            window.setGuiScale(normal);
        }
    }

    private int normalGuiScale() {
        return minecraft.getWindow().calculateScale(minecraft.options.guiScale().get(), minecraft.isEnforceUnicode());
    }

    /** 0 Inventory, 1 Stats, 2 Skills. Also used by the dev screenshot helper. */
    public void showTab(int index) {
        Tab[] tabs = Tab.values();
        setTab(tabs[Math.max(0, Math.min(tabs.length - 1, index))]);
    }

    private void setTab(Tab next) {
        if (tab == next) {
            return;
        }
        tab = next;
        lastTab = next;
        bindingForm = -1;
        layoutSlots();
        ClientSfx.ui(KimetsuSounds.UI_PAGE_TURN);
    }

    private void layoutSlots() {
        for (int i = 0; i < menu.slots.size(); i++) {
            int[] pos = slotPos(i);
            SlotAccessor slot = (SlotAccessor) menu.slots.get(i);
            slot.kimetsu$setX(pos[0]);
            slot.kimetsu$setY(pos[1]);
        }
    }

    private int[] slotPos(int index) {
        if (index >= InventoryMenu.ARMOR_SLOT_START && index < InventoryMenu.ARMOR_SLOT_END) {
            return new int[]{ARMOR_X, ROW_Y[index - InventoryMenu.ARMOR_SLOT_START]};
        }
        if (index == HAND_SLOT) {
            // The hand slot (WeaponSlot.INDEX): drag a weapon here to wield it. Shown on every tab.
            return new int[]{ARMOR_X, WEAPON_Y};
        }
        if (index == InventoryMenu.SHIELD_SLOT) {
            // Off hand (vanilla slot 40), beside the hand slot. Shown on every tab.
            return new int[]{COSTUME_X, WEAPON_Y};
        }
        if (tab != Tab.INVENTORY) {
            return new int[]{HIDDEN, HIDDEN};
        }
        // No crafting: the 2x2 grid and result slot stay hidden.
        if (index >= InventoryMenu.INV_SLOT_START && index < InventoryMenu.INV_SLOT_END) {
            return bagCell(index - InventoryMenu.INV_SLOT_START);
        }
        if (index > HAND_SLOT && index < InventoryMenu.USE_ROW_SLOT_END) {
            // Old hotbar slots 1-8 are now the bag's last row.
            return bagCell(27 + index - HAND_SLOT - 1);
        }
        return new int[]{HIDDEN, HIDDEN};
    }

    private static int[] bagCell(int n) {
        return new int[]{GRID_X + (n % BAG_COLS) * 18, BAG_Y + (n / BAG_COLS) * 18};
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (tooltip != null && hoveredSlot == null && menu.getCarried().isEmpty()) {
            g.setTooltipForNextFrame(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // No backdrop, blur or dim: the game world stays visible behind the
        // scroll and notebook. (drawWisteriaNight / drawDemonNight kept for
        // a possible toggle later.)
        renderBg(g, partialTick, mouseX, mouseY);
    }

    /** Empty armor / off-hand slots: skip the vanilla silhouette, our glyph is in renderBg. */
    @Override
    protected void renderSlot(GuiGraphics g, Slot slot) {
        int index = slot.index;
        boolean equip = index >= InventoryMenu.ARMOR_SLOT_START && index < InventoryMenu.ARMOR_SLOT_END
                || index == InventoryMenu.SHIELD_SLOT || index == HAND_SLOT;
        boolean hover = slot == hoveredSlot;
        if (hover) {
            // Own hover look; the vanilla white one is cancelled by BookSlotHighlightMixin.
            g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, withAlpha(HANKO_LIGHT, 0x55));
        }
        if (!(equip && !slot.hasItem() && !quickCraftSlots.contains(slot))) {
            super.renderSlot(g, slot);
        }
        if (hover) {
            outline(g, slot.x - 1, slot.y - 1, 18, 18, HANKO);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Everything is drawn in renderBg.
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        hits.clear();
        tooltip = null;
        int x = leftPos;
        int y = topPos;

        drawScroll(g, x, y, mouseX, mouseY);
        drawNotebook(g, x, y);
        drawTabs(g, x, y, mouseX, mouseY);

        switch (tab) {
            case INVENTORY -> drawInventoryPage(g, x, y);
            case STATS -> drawStatsPage(g, x, y, mouseX, mouseY);
            case SKILLS -> drawSkillsPage(g, x, y, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------
    // Night scenes
    // ------------------------------------------------------------------

    /** Slayer side: indigo night under hanging wisteria, the flower demons hate. */
    private void drawWisteriaNight(GuiGraphics g) {
        int w = width;
        int h = height;
        long t = Util.getMillis();
        g.fillGradient(0, 0, w, h, 0xFF090D1F, 0xFF1C1430);
        text(g, font, "藤", w * 0.12F, h * 0.30F, 8.0F, withAlpha(WISTERIA, 0x1C), true);
        text(g, font, "滅", w * 0.88F, h * 0.30F, 8.0F, withAlpha(WISTERIA, 0x1C), true);

        // Trellis and hanging clusters along the top.
        g.fill(0, 0, w, 3, VINE);
        for (int cx = 4, i = 0; cx < w; cx += 14, i++) {
            int hv = hash(i, 3, 41);
            int len = 18 + Math.floorMod(hv, 34);
            int sway = (int) Math.round(Math.sin(t / 900.0 + i * 0.7) * 1.2);
            g.fill(cx + 4, 2, cx + 5, 6, VINE);
            // Raceme: pairs of small florets, wide and dark at the top, pale and
            // single at the tip, with gaps so it reads as flowers, not a drip.
            for (int row = 0; row < len; row += 3) {
                float k = row / (float) len;
                int spread = Math.max(0, Math.round(4 * (1.0F - k)));
                int color = k < 0.35F ? WISTERIA_DARK : (k < 0.75F ? WISTERIA : WISTERIA_LIGHT);
                int off = (int) (sway * k);
                int fy = 5 + row;
                int stagger = (row / 3) & 1;
                g.fill(cx + 4 + off, fy, cx + 5 + off, fy + 3, withAlpha(VINE, 0x90));
                if (spread > 0) {
                    int lx = cx + 4 - spread - stagger + off;
                    int rx = cx + 4 + spread + stagger + off;
                    g.fill(lx - 1, fy, lx + 1, fy + 2, withAlpha(color, 0xD0));
                    g.fill(rx, fy, rx + 2, fy + 2, withAlpha(color, 0xD0));
                    g.fill(lx - 1, fy, lx, fy + 1, withAlpha(WISTERIA_LIGHT, 0xD0));
                    g.fill(rx, fy, rx + 1, fy + 1, withAlpha(WISTERIA_LIGHT, 0xD0));
                } else {
                    g.fill(cx + 3 + off, fy, cx + 6 + off, fy + 2, withAlpha(color, 0xD0));
                }
            }
        }
        // Falling petals.
        for (int i = 0; i < 18; i++) {
            int hv = hash(i, 9, 13);
            int px = Math.floorMod(hv + (int) (Math.sin(t / 1300.0 + i) * 8), Math.max(1, w));
            int py = (int) ((t / (28 + (hv >>> 20 & 7)) + (hv >>> 8 & 255) * 3) % (h + 20)) - 10;
            g.fill(px, py, px + 2, py + 1, withAlpha(WISTERIA_LIGHT, 0xB0));
        }
        // Slayer Corps checks along the floor.
        int band = 6;
        for (int px = 0; px < w; px += band) {
            int c = ((px / band) & 1) == 0 ? CHECK_GREEN : CHECK_BLACK;
            g.fill(px, h - band, px + band, h, withAlpha(c, 0xC0));
        }
        g.fill(0, h - band - 1, w, h - band, withAlpha(INK, 0xC0));
    }

    /** Demon side: blood moon, red night, spider lilies. */
    private void drawDemonNight(GuiGraphics g) {
        int w = width;
        int h = height;
        long t = Util.getMillis();
        g.fillGradient(0, 0, w, h, 0xFF0C0206, 0xFF3C0712);
        text(g, font, "鬼", w * 0.12F, h * 0.30F, 8.0F, withAlpha(BLOOD_LIGHT, 0x1C), true);

        int mr = Math.max(18, Math.min(h / 8, 40));
        int mx = w - mr - 24;
        int my = mr + 20;
        disc(g, mx, my, mr + 8, 2, withAlpha(BLOOD, 0x30));
        disc(g, mx, my, mr, 2, BLOOD);
        disc(g, mx - mr / 4, my - mr / 4, (int) (mr * 0.6F), 2, BLOOD_LIGHT);
        disc(g, mx + mr / 3, my + mr / 5, Math.max(2, mr / 6), 2, BLOOD_DARK);
        g.fill(mx - mr - 20, my + mr / 3, mx + mr / 2, my + mr / 3 + 3, 0xC0120308);

        for (int i = 0; i < w / 22; i++) {
            int hv = hash(i, 4, 21);
            int lx = 6 + i * 22 + Math.floorMod(hv, 10);
            spiderLily(g, lx, h - 12 - (hv >>> 10 & 7), t / 50.0F + i * 7);
        }
        for (int i = 0; i < 14; i++) {
            int hv = hash(i, 2, 9);
            int px = Math.floorMod(hv + (int) (Math.sin(t / 1500.0 + i) * 10), Math.max(1, w));
            int py = (int) ((t / (30 + (hv >>> 20 & 7)) + (hv >>> 8 & 255) * 3) % (h + 20)) - 10;
            g.fill(px, py, px + 2, py + 1, withAlpha(BLOOD_LIGHT, 0xC0));
        }
    }

    private static void spiderLily(GuiGraphics g, int x, int y, float phase) {
        int sway = (int) Math.round(Math.sin(phase * 0.05F));
        g.fill(x, y, x + 1, y + 12, 0xFF1F3A1A);
        int hx = x + sway;
        int hy = y - 3;
        g.fill(hx - 1, hy, hx + 2, hy + 3, BLOOD);
        g.fill(hx - 4, hy + 1, hx - 1, hy + 2, BLOOD);
        g.fill(hx - 5, hy, hx - 4, hy + 1, BLOOD_LIGHT);
        g.fill(hx + 2, hy + 1, hx + 5, hy + 2, BLOOD);
        g.fill(hx + 5, hy, hx + 6, hy + 1, BLOOD_LIGHT);
        g.fill(hx - 3, hy - 4, hx - 2, hy, BLOOD_LIGHT);
        g.fill(hx, hy - 6, hx + 1, hy, BLOOD_LIGHT);
        g.fill(hx + 3, hy - 4, hx + 4, hy, BLOOD_LIGHT);
    }

    // ------------------------------------------------------------------
    // Left: hanging scroll with the character
    // ------------------------------------------------------------------

    private void drawScroll(GuiGraphics g, int x, int y, int mx, int my) {
        ProfileSyncPayload p = ClientProfile.get();
        boolean demon = isDemon();
        int accent = demon ? BLOOD : HANKO;

        // Cord and top rod.
        int apexX = x + S_W / 2;
        for (int i = 0; i <= 12; i++) {
            int lx = x + 8 + (apexX - x - 8) * i / 12;
            int rx = x + S_W - 8 - (x + S_W - 8 - apexX) * i / 12;
            int ly = y - 4 - i;
            g.fill(lx, ly, lx + 1, ly + 1, GOLD);
            g.fill(rx, ly, rx + 1, ly + 1, GOLD);
        }
        g.fill(x + 2, y + 3, x + S_W + 4, y + H + 6, 0x99000000);
        g.fill(x - 4, y - 5, x + S_W + 4, y, WOOD);
        g.fill(x - 4, y - 5, x + S_W + 4, y - 4, WOOD_LIGHT);
        g.fill(x - 6, y - 6, x - 3, y + 1, GOLD);
        g.fill(x + S_W + 3, y - 6, x + S_W + 6, y + 1, GOLD);

        // Silk border (indigo or blood) around the washi body.
        g.fill(x, y, x + S_W, y + H - 6, demon ? BLOOD_DARK : INDIGO);
        washi(g, x + 3, y + 3, S_W - 6, H - 12, 101);

        // Bottom roller.
        g.fill(x - 5, y + H - 7, x + S_W + 5, y + H, WOOD);
        g.fill(x - 5, y + H - 7, x + S_W + 5, y + H - 6, WOOD_LIGHT);
        g.fill(x - 8, y + H - 8, x - 4, y + H + 1, INK);
        g.fill(x + S_W + 4, y + H - 8, x + S_W + 8, y + H + 1, INK);

        // Name and rank.
        String name = p.hasCharacter() && !p.name().isEmpty() ? p.name() : player.getName().getString();
        text(g, font, name, x + S_W / 2.0F, y + 9, 1.0F, INK, true);
        String sub = p.hasCharacter() ? titleCase(p.rank()) + ", " + factionName(p.faction()) : "No character yet";
        text(g, font, sub, x + S_W / 2.0F, y + 20, 0.75F, INK_SOFT, true);
        brushStroke(g, x + 24, y + 28, S_W - 48, 2, accent, 7);

        // Character frame: a shoji panel.
        int m0 = x + MODEL_X0;
        int m1 = x + MODEL_X1;
        int t0 = y + MODEL_Y0;
        int t1 = y + MODEL_Y1;
        g.fillGradient(m0, t0, m1, t1, 0xFFEFE4CC, 0xFFD8C7A2);
        for (int gx = m0 + 14; gx < m1; gx += 14) {
            g.fill(gx, t0, gx + 1, t1, withAlpha(WOOD_LIGHT, 0x40));
        }
        for (int gy = t0 + 18; gy < t1; gy += 18) {
            g.fill(m0, gy, m1, gy + 1, withAlpha(WOOD_LIGHT, 0x40));
        }
        enso(g, (m0 + m1) / 2, t0 + 42, 32, 3, -1.2, 5.6, withAlpha(accent, 0x70), 17);
        outline(g, m0 - 1, t0 - 1, m1 - m0 + 2, t1 - t0 + 2, WOOD);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, m0 + 1, t0 + 1, m1 - 1, t1 - 1,
                44, 0.0625F, mx, my, player);

        // Armor (real slots) and costume (not live yet).
        for (int i = 0; i < 4; i++) {
            slotFrame(g, x + ARMOR_X, y + ROW_Y[i], INK_SOFT, SLOT_FILL);
            if (!menu.slots.get(InventoryMenu.ARMOR_SLOT_START + i).hasItem()) {
                text(g, font, ARMOR_GLYPHS[i], x + ARMOR_X + 8.5F, y + ROW_Y[i] + 4, 1.0F,
                        withAlpha(INK_FADE, 0xA0), true);
            }

            int cx = x + COSTUME_X;
            int cy = y + ROW_Y[i];
            g.fill(cx - 1, cy - 1, cx + 17, cy + 17, INK_FADE);
            g.fill(cx, cy, cx + 16, cy + 16, PAPER_SHADE);
            for (int d = 0; d < 16; d += 4) {
                g.fill(cx + d, cy + d, cx + d + 2, cy + d + 2, withAlpha(INK_FADE, 0x50));
            }
            text(g, font, "衣", cx + 8.5F, cy + 4, 1.0F, withAlpha(INK_FADE, 0x90), true);
            if (inRect(mx, my, cx, cy, 16, 16)) {
                tooltip = Component.literal("Costume slot (coming soon). Looks only, no stats.");
            }
        }

        // Hand slot (a real slot, see WeaponSlot): red lacquer with gold corner fittings.
        int wx = x + ARMOR_X;
        int wy = y + WEAPON_Y;
        if (WeaponSlot.isWeapon(menu.getCarried())) {
            // A weapon is on the cursor: the hand slot calls for it.
            float pulse = 0.5F + 0.5F * (float) Math.sin(Util.getMillis() / 160.0);
            g.fill(wx - 4, wy - 4, wx + 20, wy + 20, withAlpha(GOLD, 0x50 + (int) (0x70 * pulse)));
        }
        slotFrame(g, wx, wy, accent, RED_FILL);
        lacquerCorners(g, wx - 2, wy - 2, 20, 20);
        if (!menu.slots.get(HAND_SLOT).hasItem()) {
            text(g, font, "手", wx + 8.5F, wy + 4, 1.0F, withAlpha(HANKO_DARK, 0x90), true);
            if (inRect(mx, my, wx, wy, 16, 16)) {
                tooltip = Component.literal("Hand: drag any item here to hold it. Breathing needs a Nichirin sword.");
            }
        }
        text(g, font, "Hand", wx + 8, wy + 19, 0.75F, HANKO_DARK, true);
        // Off-hand slot (vanilla slot 40): same lacquer as the hand, "左" (left) when empty.
        int ox = x + COSTUME_X;
        slotFrame(g, ox, wy, accent, RED_FILL);
        lacquerCorners(g, ox - 2, wy - 2, 20, 20);
        if (!menu.slots.get(InventoryMenu.SHIELD_SLOT).hasItem()) {
            text(g, font, "左", ox + 8.5F, wy + 4, 1.0F, withAlpha(HANKO_DARK, 0x90), true);
            if (inRect(mx, my, ox, wy, 16, 16)) {
                tooltip = Component.literal("Off hand: drag any item here to hold it in your left hand.");
            }
        }
        text(g, font, "Off", ox + 8, wy + 19, 0.75F, HANKO_DARK, true);

        // Level, XP and health.
        int bx = x + 8;
        int by = y + 150;
        int bw = S_W - 16;
        if (p.hasCharacter()) {
            hanko(g, font, bx, by, 20, raceKanji(p.faction()), 9);
            text(g, font, "Lv. " + p.level(), bx + 26, by + 1, 1.5F, INK, false);
            rightText(g, raceName(p.faction()), bx + bw, by + 5, 1.0F, INK_SOFT);
            xpBar(g, bx + 26, by + 16, bw - 26, p, accent);
        }
        String hp = "HP " + fmt1(player.getHealth()) + " / " + fmt1(player.getMaxHealth());
        text(g, font, hp, bx, by + 32, 0.75F, HANKO_DARK, false);
        rightText(g, "Armor " + player.getArmorValue(), bx + bw, by + 32, 0.75F, INK_SOFT);
    }

    private void xpBar(GuiGraphics g, int bx, int by, int bw, ProfileSyncPayload p, int accent) {
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 4, INK);
        g.fill(bx, by, bx + bw, by + 3, PAPER_DARK);
        boolean max = p.level() >= StatBalance.MAX_LEVEL || p.xpToNext() <= 0;
        float t = max ? 1.0F : Math.min(1.0F, p.experience() / (float) p.xpToNext());
        int fill = Math.round(bw * t);
        g.fill(bx, by, bx + fill, by + 3, accent);
        g.fill(bx, by, bx + fill, by + 1, HANKO_LIGHT);
        String label = max ? "Max level" : p.experience() + " / " + p.xpToNext() + " XP";
        rightText(g, label, bx + bw, by + 6, 0.75F, INK_SOFT);
    }

    // ------------------------------------------------------------------
    // Right: stab-bound notebook and index tabs
    // ------------------------------------------------------------------

    private void drawNotebook(GuiGraphics g, int x, int y) {
        int nx = x + N_X;
        int nr = x + TAB_X;
        g.fill(nx + 3, y + 2, nr + 5, y + H + 6, 0x99000000);

        // Indigo cover peeking out around the page.
        g.fill(nx, y - 2, nr + 2, y + H + 2, INDIGO);
        g.fill(nx, y - 2, nr + 2, y - 1, INDIGO_LIGHT);
        // Page block edge (stacked sheets) on the right.
        for (int i = 0; i < 3; i++) {
            g.fill(nr - 1 + i, y + 2 + i, nr + i, y + H - 2 - i, i == 1 ? PAPER_DARK : PAPER_SHADE);
        }
        washi(g, x + P_X, y + 2, P_W - 1, H - 4, 202);

        // Spine with yotsume toji: four holes, white thread over the edge.
        int sx = nx + 2;
        int threadX = nx + SPINE_W / 2 + 1;
        g.fill(sx, y + 2, sx + SPINE_W - 3, y + H - 2, INDIGO_LIGHT);
        int[] holes = {y + 14, y + 66, y + 138, y + H - 16};
        g.fill(threadX, holes[0], threadX + 1, holes[3], THREAD);
        for (int hy : holes) {
            g.fill(nx - 1, hy, threadX + 1, hy + 1, THREAD);
            g.fill(threadX - 1, hy - 1, threadX + 2, hy + 2, INK);
            g.fill(threadX, hy, threadX + 1, hy + 1, THREAD);
        }
        // Binding crease into the page.
        for (int i = 0; i < 5; i++) {
            g.fill(x + P_X + i, y + 2, x + P_X + i + 1, y + H - 2, withAlpha(INK, 0x2A - i * 7));
        }
        // Title slip on the cover strip, like a daisen label.
        g.fill(sx + 1, y + 22, sx + SPINE_W - 4, y + 58, PAPER);
        verticalText(g, font, "隊帳", sx + (SPINE_W - 3) / 2, y + 26, 1.0F, INK);
    }

    private void drawTabs(GuiGraphics g, int x, int y, int mx, int my) {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            boolean active = t == tab;
            int tx = x + TAB_X + (active ? -3 : 0);
            int ty = y + 12 + i * 46;
            int th = 40;
            int tw = TAB_W + (active ? 3 : -1);
            boolean hover = inRect(mx, my, x + TAB_X, ty, TAB_W, th);

            int base = active ? (isDemon() ? BLOOD : HANKO) : (hover ? PAPER : PAPER_SHADE);
            g.fill(tx + 1, ty + 2, tx + tw + 1, ty + th + 2, 0x66000000);
            g.fill(tx, ty, tx + tw, ty + th, base);
            g.fill(tx, ty, tx + tw, ty + 1, active ? HANKO_LIGHT : PAPER);
            g.fill(tx + tw - 1, ty, tx + tw, ty + th, active ? HANKO_DARK : PAPER_DARK);
            g.fill(tx, ty + th - 1, tx + tw, ty + th, active ? HANKO_DARK : PAPER_DARK);

            int ink = active ? PAPER : INK_SOFT;
            text(g, font, t.kanji, tx + tw / 2.0F + 0.5F, ty + 6, 1.5F, ink, true);
            text(g, font, t.label, tx + tw / 2.0F + 0.5F, ty + th - 10, 0.5F, ink, true);

            final Tab target = t;
            hits.add(new Hit(x + TAB_X - 3, ty, TAB_W + 3, th, NO_CLIP_TOP, NO_CLIP_BOTTOM, () -> setTab(target)));
            if (hover && !active) {
                tooltip = Component.literal(t.label);
            }
        }
    }

    private void pageHeader(GuiGraphics g, int x, int y, String title) {
        int px = x + P_X;
        text(g, font, title, px + 10, y + 9, 1.0F, INK, false);
        brushStroke(g, px + 10, y + 19, font.width(title) + 14, 2, isDemon() ? BLOOD : HANKO, 11);
    }

    // ------------------------------------------------------------------
    // Page: Inventory
    // ------------------------------------------------------------------

    private void drawInventoryPage(GuiGraphics g, int x, int y) {
        pageHeader(g, x, y, "Inventory");
        boolean demon = isDemon();
        int accent = demon ? BLOOD : HANKO;

        // Equipped weapon: a black lacquer sword rack (katana-kake) card.
        int cx = x + P_X + 6;
        int cy = y + CARD_Y;
        int cw = P_W - 14;
        g.fill(cx + 1, cy + 2, cx + cw + 1, cy + CARD_H + 2, 0x55000000);
        g.fill(cx, cy, cx + cw, cy + CARD_H, LACQUER);
        g.fill(cx, cy, cx + cw, cy + 1, LACQUER_LIGHT);
        g.fill(cx + 2, cy + 2, cx + cw - 2, cy + CARD_H - 2, LACQUER_INNER);
        outline(g, cx + 2, cy + 2, cw - 4, CARD_H - 4, withAlpha(GOLD, 0x70));
        lacquerCorners(g, cx, cy, cw, CARD_H);
        // The rack's two arms, in vermilion.
        int armY = cy + CARD_H - 10;
        for (int ax : new int[]{cx + 10, cx + 44}) {
            g.fill(ax, armY - 18, ax + 3, armY + 4, HANKO_DARK);
            g.fill(ax, armY - 18, ax + 3, armY - 16, HANKO_LIGHT);
            g.fill(ax - 2, armY + 4, ax + 5, armY + 6, HANKO_DARK);
        }
        ItemStack weapon = menu.slots.get(HAND_SLOT).getItem();
        int textX = cx + 62;
        if (weapon.isEmpty()) {
            g.fill(cx + 8, armY - 12, cx + 52, armY - 11, withAlpha(GOLD, 0x40));
            text(g, font, "帯刀", cx + 31, cy + 9, 1.0F, withAlpha(GOLD, 0x80), true);
            text(g, font, "Empty hand", textX, cy + 10, 0.75F, PAPER, false);
            text(g, font, "Drag any item onto", textX, cy + 22, 0.75F, PAPER_DARK, false);
            text(g, font, "the Hand slot (手).", textX, cy + 30, 0.75F, PAPER_DARK, false);
        } else {
            // The blade rests across both arms at double size.
            g.pose().pushMatrix();
            g.pose().translate(cx + 15, cy + 6);
            g.pose().scale(2.0F, 2.0F);
            g.renderItem(weapon, 0, 0);
            g.pose().popMatrix();
            String name = weapon.getHoverName().getString();
            int room = (int) ((cw - 66) / 0.75F);
            if (font.width(name) > room) {
                name = font.plainSubstrByWidth(name, room - font.width("..")) + "..";
            }
            text(g, font, name, textX, cy + 8, 0.75F, PAPER, false);
            brushStroke(g, textX, cy + 15, 40, 1, accent, 3);
            // Only the six Nichirin blades count (the swords tag also holds vanilla swords).
            boolean nichirin = KIMETSUItems.NICHIRIN_SWORDS.contains(weapon.getItem());
            boolean blade = WeaponSlot.isWeapon(weapon);
            text(g, font, nichirin ? "Nichirin blade" : blade ? "Blade" : "Held item", textX, cy + 20, 0.75F, GOLD, false);
            text(g, font, "Damage " + fmt1(attackDamage(weapon)), textX, cy + 29, 0.75F, PAPER_DARK, false);
            String note = isDemon() ? (nichirin ? "Nichirin steel" : blade ? "Plain steel" : "Held item")
                    : nichirin ? "Breathing forms ready" : "No Breathing: needs Nichirin";
            text(g, font, note, textX, cy + 37, 0.5F,
                    withAlpha(PAPER_DARK, 0xC0), false);
        }

        // Bag: a paulownia (kiri) tansu chest, dark wood lattice with gold fittings.
        int bx = x + GRID_X;
        int by = y + BAG_Y;
        int bw = BAG_COLS * 18;
        int bh = BAG_ROWS * 18;
        text(g, font, "行李", bx, by - 13, 1.0F, INK, false);
        text(g, font, "Bag", bx + 22, by - 10, 0.75F, INK_SOFT, false);
        int used = 0;
        for (int i = InventoryMenu.INV_SLOT_START; i < InventoryMenu.USE_ROW_SLOT_END; i++) {
            if (i != HAND_SLOT && menu.slots.get(i).hasItem()) {
                used++;
            }
        }
        rightText(g, used + " / 35", bx + bw, by - 10, 0.75F, INK_FADE);
        g.fill(bx - 4, by - 2, bx + bw + 4, by + bh + 4, 0x55000000);
        g.fill(bx - 5, by - 4, bx + bw + 3, by + bh + 2, WOOD);
        g.fill(bx - 5, by - 4, bx + bw + 3, by - 3, WOOD_LIGHT);
        g.fill(bx - 2, by - 1, bx + bw, by + bh - 1, KIRI_DARK);
        for (int r = 0; r < BAG_ROWS; r++) {
            for (int c = 0; c < BAG_COLS; c++) {
                int sx = bx + c * 18;
                int sy = by + r * 18;
                if (r == BAG_ROWS - 1 && c == BAG_COLS - 1) {
                    // 36th cell: the corps crest instead of a drawer.
                    g.fill(sx, sy, sx + 16, sy + 16, WOOD);
                    disc(g, sx + 8, sy + 8, 7, 1, withAlpha(GOLD, 0xB0));
                    disc(g, sx + 8, sy + 8, 6, 1, WOOD);
                    text(g, font, demon ? "鬼" : "滅", sx + 8.5F, sy + 4, 1.0F, GOLD, true);
                    continue;
                }
                drawer(g, sx, sy, r * BAG_COLS + c);
            }
        }
        lacquerCorners(g, bx - 5, by - 4, bw + 8, bh + 6);

        text(g, font, "Drag a weapon onto Hand to wield it  ·  Shift-click moves items",
                x + P_X + P_W / 2.0F, y + FOOTER_Y + 8, 0.5F, INK_FADE, true);
    }

    /** One tansu drawer face: kiri wood with a small pull at the bottom edge. */
    private static void drawer(GuiGraphics g, int sx, int sy, int seed) {
        int tone = (hash(seed, 3, 17) & 1) == 0 ? KIRI : KIRI_ALT;
        g.fill(sx, sy, sx + 16, sy + 16, tone);
        g.fill(sx, sy, sx + 16, sy + 1, withAlpha(0xFFFFFFFF, 0x30));
        g.fill(sx, sy + 15, sx + 16, sy + 16, withAlpha(INK, 0x30));
        int gy = sy + 3 + (hash(seed, 5, 9) & 7);
        g.fill(sx + 2, gy, sx + 14, gy + 1, withAlpha(KIRI_DARK, 0x30));
        g.fill(sx + 7, sy + 13, sx + 9, sy + 14, withAlpha(INK, 0x50));
    }

    /** Gold L-shaped corner fittings, like tansu and lacquer box hardware. */
    private static void lacquerCorners(GuiGraphics g, int x, int y, int w, int h) {
        int c = GOLD;
        g.fill(x, y, x + 4, y + 1, c);
        g.fill(x, y, x + 1, y + 4, c);
        g.fill(x + w - 4, y, x + w, y + 1, c);
        g.fill(x + w - 1, y, x + w, y + 4, c);
        g.fill(x, y + h - 1, x + 4, y + h, c);
        g.fill(x, y + h - 4, x + 1, y + h, c);
        g.fill(x + w - 4, y + h - 1, x + w, y + h, c);
        g.fill(x + w - 1, y + h - 4, x + w, y + h, c);
    }

    /** Melee damage with this weapon in hand: bare-hand base 1 plus its main-hand modifiers. */
    private static double attackDamage(ItemStack stack) {
        double[] total = {1.0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)
                    && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                total[0] += modifier.amount();
            }
        });
        return total[0];
    }

    // ------------------------------------------------------------------
    // Page: Stats
    // ------------------------------------------------------------------

    private void drawStatsPage(GuiGraphics g, int x, int y, int mx, int my) {
        ProfileSyncPayload p = ClientProfile.get();
        int px = x + P_X;
        int bx = px + 6;
        int bw = P_W - 14;

        if (!ClientProfile.received()) {
            pageHeader(g, x, y, "Stats");
            text(g, font, "Loading...", px + P_W / 2.0F, y + 60, 1.0F, INK_SOFT, true);
            return;
        }
        if (!p.hasCharacter()) {
            pageHeader(g, x, y, "Stats");
            text(g, font, "You have no character yet.", px + P_W / 2.0F, y + 50, 1.0F, INK, true);
            text(g, font, "Pick Human or Demon to start.", px + P_W / 2.0F, y + 62, 0.75F, INK_SOFT, true);
            int cbx = px + P_W / 2 - 50;
            button(g, cbx, y + 80, 100, 16, "Choose your path", true, inRect(mx, my, cbx, y + 80, 100, 16));
            hits.add(new Hit(cbx, y + 80, 100, 16, NO_CLIP_TOP, NO_CLIP_BOTTOM,
                    () -> Minecraft.getInstance().setScreen(new FactionSelectionScreen())));
            return;
        }

        // --- Personal record ------------------------------------------------
        boolean demon = isDemon();
        hanko(g, font, bx + 2, y + 8, 24, raceKanji(p.faction()), 21);
        text(g, font, p.name(), bx + 32, y + 9, 1.0F, INK, false);
        rightText(g, "Lv. " + p.level(), bx + bw, y + 9, 1.0F, demon ? BLOOD_DARK : HANKO_DARK);
        brushStroke(g, bx + 32, y + 19, bw - 32, 1, INK_SOFT, 3);
        infoLine(g, bx + 32, y + 24, "Race", raceName(p.faction()));
        infoLine(g, bx + 32, y + 32, "Faction", factionName(p.faction()));
        infoLine(g, bx + 32, y + 40, "Rank", titleCase(p.rank()));
        infoLine(g, bx + 32, y + 48, "Lives", String.valueOf(p.lives()));
        xpBar(g, bx + 2, y + 60, bw - 2, p, demon ? BLOOD : HANKO);

        // --- Stat allocation (scrolls) ---------------------------------------
        int spent = sumPending();
        if (spent > p.unspentPoints()) {
            Arrays.fill(pending, 0);
            spent = 0;
        }
        int free = p.unspentPoints() - spent;

        int vt = y + VIEW_TOP;
        int vb = y + VIEW_BOTTOM;
        g.fill(px + 4, vt - 2, px + P_W - 6, vt - 1, INK_SOFT);
        statsScroll = clampScroll(statsScroll, statsContentH);
        g.enableScissor(px + 2, vt, px + P_W - 2, vb);
        int cy = vt + 3 - (int) statsScroll;

        for (StatType stat : StatType.values()) {
            int i = stat.ordinal();
            int base = p.stats()[i];
            int now = base + pending[i];
            int ry = cy + i * STAT_ROW;

            g.fill(bx, ry + 1, bx + 22, ry + 11, INK);
            text(g, font, stat.shortName(), bx + 11, ry + 3, 0.75F, PAPER, true);
            text(g, font, stat.displayName(), bx + 26, ry + 2, 1.0F, INK, false);

            String value = String.valueOf(now);
            int valueRight = bx + bw - 32;
            rightText(g, value, valueRight, ry + 2, 1.0F, now > StatBalance.SOFT_CAP ? HANKO_DARK : INK);
            if (pending[i] > 0) {
                rightText(g, "+" + pending[i], valueRight - font.width(value) - 3, ry + 3, 0.75F, WATER_DARK);
            }

            int minusX = bx + bw - 28;
            int plusX = bx + bw - 13;
            boolean inView = my >= vt && my < vb;
            smallButton(g, minusX, ry, "-", pending[i] > 0, inView && inRect(mx, my, minusX, ry, 12, 12));
            smallButton(g, plusX, ry, "+", free > 0 && now < StatBalance.HARD_CAP,
                    inView && inRect(mx, my, plusX, ry, 12, 12));
            hits.add(new Hit(minusX, ry, 12, 12, vt, vb, () -> changePending(stat, -1)));
            hits.add(new Hit(plusX, ry, 12, 12, vt, vb, () -> changePending(stat, +1)));

            String side = stat == StatType.TECHNIQUE
                    ? (demon ? "Blood Art efficiency" : "breathing efficiency")
                    : stat.sideEffect();
            text(g, font, stat.mainEffect() + ", " + side, bx + 2, ry + 14, 0.75F, INK_FADE, false);

            // Value bar, soft cap marked in red.
            int barX = bx + 2;
            int barW = bw - 4;
            int barY = ry + 22;
            g.fill(barX, barY, barX + barW, barY + 3, PAPER_DARK);
            int baseW = Math.round(barW * base / (float) StatBalance.HARD_CAP);
            g.fill(barX, barY, barX + baseW, barY + 3, INK_SOFT);
            if (pending[i] > 0) {
                g.fill(barX + baseW, barY, barX + Math.round(barW * now / (float) StatBalance.HARD_CAP), barY + 3, WATER_MID2);
            }
            int capX = barX + Math.round(barW * StatBalance.SOFT_CAP / (float) StatBalance.HARD_CAP);
            g.fill(capX, barY - 1, capX + 1, barY + 4, HANKO);
        }

        // Derived power, pending points previewed. Slayers use Total
        // Concentration Breathing, demons their Blood Demon Art.
        int dy = cy + StatType.COUNT * STAT_ROW + 2;
        text(g, font, "Power", bx + 2, dy, 1.0F, INK, false);
        brushStroke(g, bx + 2, dy + 10, 34, 1, demon ? BLOOD : HANKO, 61);
        int str = now(p, StatType.STRENGTH);
        int agi = now(p, StatType.AGILITY);
        int vit = now(p, StatType.VITALITY);
        int sta = now(p, StatType.STAMINA);
        int tec = now(p, StatType.TECHNIQUE);
        String[] art = demon
                ? new String[]{"Blood Demon Art Power", fmt1(StatBalance.bloodArtPower(str, tec))}
                : new String[]{"Breathing Power", fmt1(StatBalance.breathingPower(str, tec))};
        String[][] lines = {
                {"Physical Power (+ weapon)", fmt1(StatBalance.physicalPower(0, str, tec))},
                art,
                {"Bonus melee damage", "+" + fmt2(StatBalance.bonusAttackDamage(str, tec))},
                {"Bonus max HP", "+" + fmt1(StatBalance.bonusMaxHealth(vit))},
                {"Move speed", "+" + fmt1(StatBalance.bonusMoveSpeed(agi) * 100) + "%"},
                {"Attack speed", "+" + fmt2(StatBalance.bonusAttackSpeed(agi))},
                {"Max stamina (soon)", fmt1(StatBalance.maxStamina(sta))},
        };
        int ly = dy + 15;
        for (String[] line : lines) {
            text(g, font, line[0], bx + 2, ly, 0.75F, INK_SOFT, false);
            rightText(g, line[1], bx + bw - 2, ly, 0.75F, INK);
            g.fill(bx + 2, ly + 7, bx + bw - 2, ly + 8, withAlpha(PAPER_DARK, 0x80));
            ly += 9;
        }
        ly += 4;
        text(g, font, StatBalance.POINTS_PER_LEVEL + " points per level. Stats cannot be reset.",
                bx + 2, ly, 0.75F, INK_FADE, false);
        text(g, font, "Soft cap " + StatBalance.SOFT_CAP + " (35% after), hard cap " + StatBalance.HARD_CAP + ".",
                bx + 2, ly + 9, 0.75F, INK_FADE, false);
        statsContentH = ly + 20 - cy;
        g.disableScissor();
        scrollBar(g, px + P_W - 6, vt, vb, statsScroll, statsContentH);

        // --- Footer -----------------------------------------------------------
        int fy = y + FOOTER_Y;
        g.fill(px + 4, fy - 4, px + P_W - 6, fy - 3, INK_SOFT);
        text(g, font, "Points", bx, fy + 3, 1.0F, INK_SOFT, false);
        text(g, font, String.valueOf(free), bx + 36, fy + 3, 1.0F, free > 0 ? HANKO : INK_FADE, false);
        int cancelX = bx + bw - 92;
        int confirmX = bx + bw - 46;
        boolean any = spent > 0;
        button(g, cancelX, fy, 42, 14, "Cancel", any, inRect(mx, my, cancelX, fy, 42, 14));
        button(g, confirmX, fy, 46, 14, "Confirm", any, inRect(mx, my, confirmX, fy, 46, 14));
        hits.add(new Hit(cancelX, fy, 42, 14, NO_CLIP_TOP, NO_CLIP_BOTTOM, () -> Arrays.fill(pending, 0)));
        hits.add(new Hit(confirmX, fy, 46, 14, NO_CLIP_TOP, NO_CLIP_BOTTOM, this::confirmStats));
        if (any && inRect(mx, my, confirmX, fy, 46, 14)) {
            tooltip = Component.literal("Spend " + spent + " point" + (spent == 1 ? "" : "s") + "? Stats cannot be reset.");
        }
    }

    private int sumPending() {
        int spent = 0;
        for (int v : pending) {
            spent += v;
        }
        return spent;
    }

    private int now(ProfileSyncPayload p, StatType stat) {
        return p.stats()[stat.ordinal()] + pending[stat.ordinal()];
    }

    private void changePending(StatType stat, int delta) {
        ProfileSyncPayload p = ClientProfile.get();
        int i = stat.ordinal();
        int steps = Minecraft.getInstance().hasShiftDown() ? 5 : 1;
        for (int s = 0; s < steps; s++) {
            if (delta > 0) {
                if (sumPending() >= p.unspentPoints() || p.stats()[i] + pending[i] >= StatBalance.HARD_CAP) {
                    return;
                }
                pending[i]++;
            } else {
                if (pending[i] <= 0) {
                    return;
                }
                pending[i]--;
            }
        }
    }

    private void confirmStats() {
        if (sumPending() <= 0 || !ClientPlayNetworking.canSend(AllocateStatsPayload.TYPE)) {
            return;
        }
        ClientPlayNetworking.send(new AllocateStatsPayload(pending.clone()));
        Arrays.fill(pending, 0);
    }

    private void infoLine(GuiGraphics g, int x, int y, String label, String value) {
        text(g, font, label, x, y, 0.75F, INK_FADE, false);
        text(g, font, value, x + 32, y, 0.75F, INK, false);
    }

    // ------------------------------------------------------------------
    // Page: Skills
    // ------------------------------------------------------------------

    /** Until when the "Remove art" button waits for its second click (ms). */
    private long removeArmedUntil;

    private void drawSkillsPage(GuiGraphics g, int x, int y, int mx, int my) {
        int px = x + P_X;
        int bx = px + 6;
        int bw = P_W - 14;
        String art = ClientSkillMode.art();
        boolean thread = SkillArts.THREAD.equals(art);
        boolean flame = SkillArts.FLAME.equals(art);

        if (SkillArts.NONE.equals(art)) {
            drawNoArt(g, x, y, mx, my);
            return;
        }

        // Theme of the learned art: Water = blues + 水, Thread = silk on blood + 糸.
        int tOutline = thread ? THREAD_OUTLINE : flame ? FLAME_OUTLINE : WATER_OUTLINE;
        int tDark = thread ? THREAD_RED_DARK : flame ? FLAME_DARK : WATER_DARK;
        int tMid = thread ? THREAD_RED : flame ? FLAME_MID : WATER_MID2;
        int tLight = thread ? THREAD_SILK : flame ? FLAME_LIGHT : WATER_LIGHT;
        int tCore = thread ? THREAD_CORE : flame ? FLAME_CORE : WATER_CORE;
        String title = thread ? "Blood Demon Art: Thread" : flame ? "Flame Breathing" : "Water Breathing";
        String seal = thread ? "糸" : flame ? "炎" : "水";
        com.kimetsu.eternalnight.ability.breath.BreathElement breath =
                com.kimetsu.eternalnight.ability.breath.BreathElement.ofArt(art);
        if (breath != null) {
            tOutline = 0xFF000000 | breath.outline;
            tDark = 0xFF000000 | breath.dark;
            tMid = 0xFF000000 | breath.cube;
            tLight = 0xFF000000 | breath.light;
            tCore = 0xFF000000 | breath.core;
            title = breath.fullTitle();
            seal = breath.kanji;
        }

        pageHeader(g, x, y, title);
        hanko(g, font, px + P_W - 26, y + 6, 16, seal, 3);
        boolean noBlade = !thread && !(breath != null && breath.demon())
                && !AbilityHandler.holdsNichirin(Minecraft.getInstance().player);
        String hint = bindingForm > 0
                ? "Press 1-9, 0 or -  (Del clears)"
                : thread ? "R-click claws. Click a key to rebind."
                : noBlade ? "Hold a Nichirin sword to cast. Click a key to rebind."
                : "Click a key to rebind it.";
        text(g, font, hint, bx + 4, y + 25, 0.75F, bindingForm > 0 ? tDark : noBlade ? HANKO_DARK : INK_FADE, false);

        int vt = y + SKILL_VIEW_TOP;
        int vb = y + VIEW_BOTTOM;
        skillsScroll = clampScroll(skillsScroll, skillsContentH);
        g.enableScissor(px + 2, vt, px + P_W - 2, vb);
        int cy = vt + 1 - (int) skillsScroll;
        long blink = Util.getMillis() / 300L;

        int row = 0;
        for (int slot = 1; slot <= ClientSkillMode.FORM_COUNT; slot++) {
            int wire = ClientSkillMode.wire(slot);
            if (wire == 0) {
                continue; // the art has no form on this slot yet
            }
            int ry = cy + row * SKILL_ROW;
            row++;
            boolean inView = my >= vt && my < vb;
            boolean hover = inView && inRect(mx, my, bx, ry, bw, SKILL_ROW - 2);
            boolean binding = bindingForm == slot;
            if (hover || binding) {
                g.fill(bx, ry, bx + bw, ry + SKILL_ROW - 2, withAlpha(binding ? tLight : PAPER_SHADE, 0xC0));
            }
            g.fill(bx, ry + SKILL_ROW - 2, bx + bw, ry + SKILL_ROW - 1, withAlpha(PAPER_DARK, 0x90));

            // Kanji numeral tile in the art's colours (thread: a strand across the tile).
            g.fill(bx + 1, ry + 1, bx + 19, ry + 19, tOutline);
            g.fill(bx + 2, ry + 2, bx + 18, ry + 18, tDark);
            g.fill(bx + 2, ry + 2, bx + 18, ry + 4, tMid);
            if (thread) {
                for (int i = 0; i < 15; i++) {
                    g.fill(bx + 2 + i, ry + 16 - i / 2, bx + 3 + i, ry + 17 - i / 2, withAlpha(THREAD_SILK_MID, 0x90));
                }
            }
            String kanji = numeral(slot);
            boolean wide = kanji.length() > 1;
            text(g, font, kanji, bx + 10.5F, ry + (wide ? 7 : 6), wide ? 0.75F : 1.0F, tCore, true);

            String name = Component.translatable(SkillIds.nameKey(wire) + ".short").getString();
            text(g, font, name, bx + 24, ry + 3, 1.0F, INK, false);
            BreathForm form = ClientSkillMode.formAtSlot(slot);
            String cd = form == null ? "" : "Cooldown " + fmt1(form.cooldownTicks() / 20.0) + "s";
            text(g, font, cd, bx + 24, ry + 12, 0.75F, INK_FADE, false);

            // Key chip, like a small hanko.
            int kx = bx + bw - 26;
            int key = SkillBindings.keyOf(slot);
            String label = binding ? ((blink & 1) == 0 ? "?" : "") : (key >= 0 ? SkillBindings.keyLabel(key) : "-");
            boolean chipHover = inView && inRect(mx, my, kx, ry + 2, 22, 15);
            int chip = binding ? tDark : (key >= 0 ? HANKO : PAPER_DARK);
            g.fill(kx, ry + 2, kx + 22, ry + 17, chipHover && !binding ? HANKO_LIGHT : chip);
            g.fill(kx, ry + 16, kx + 22, ry + 17, binding ? tOutline : HANKO_DARK);
            text(g, font, label, kx + 11.5F, ry + 6, 1.0F, key >= 0 || binding ? PAPER : INK_FADE, true);

            final int id = slot;
            hits.add(new Hit(bx, ry, bw, SKILL_ROW - 2, vt, vb, () -> bindingForm = bindingForm == id ? -1 : id));
            if (hover) {
                tooltip = Component.translatable(SkillIds.nameKey(wire));
            }
        }
        skillsContentH = row * SKILL_ROW + 2;
        g.disableScissor();
        scrollBar(g, px + P_W - 6, vt, vb, skillsScroll, skillsContentH);

        int fy = y + FOOTER_Y;
        g.fill(px + 4, fy - 4, px + P_W - 6, fy - 3, INK_SOFT);
        int resetX = bx + bw - 64;
        button(g, resetX, fy, 64, 14, "Reset keys", true, inRect(mx, my, resetX, fy, 64, 14));
        hits.add(new Hit(resetX, fy, 64, 14, NO_CLIP_TOP, NO_CLIP_BOTTOM, () -> {
            SkillBindings.resetDefaults();
            bindingForm = -1;
        }));

        // Remove the art (two clicks): frees the skill keys for another art.
        boolean armed = Util.getMillis() < removeArmedUntil;
        int removeX = bx + 2;
        button(g, removeX, fy, 70, 14, armed ? "Sure? Remove" : "Remove art", true, inRect(mx, my, removeX, fy, 70, 14));
        hits.add(new Hit(removeX, fy, 70, 14, NO_CLIP_TOP, NO_CLIP_BOTTOM, () -> {
            if (Util.getMillis() < removeArmedUntil) {
                removeArmedUntil = 0L;
                bindingForm = -1;
                ClientPlayNetworking.send(new ArtActionPayload(ArtActionPayload.REMOVE, ""));
            } else {
                removeArmedUntil = Util.getMillis() + 3000L;
            }
        }));
    }

    /** No art learned: say so and offer the art this faction can learn. */
    private void drawNoArt(GuiGraphics g, int x, int y, int mx, int my) {
        int px = x + P_X;
        boolean demon = isDemon();
        pageHeader(g, x, y, "Skill Art");
        int color = demon ? BLOOD : WATER_DARK;
        enso(g, px + P_W / 2, y + 86, 32, 4, -1.0, 5.4, withAlpha(color, 0xB0), 29);
        text(g, font, demon ? "血鬼術" : "呼吸", px + P_W / 2.0F, y + 78, 1.5F, demon ? BLOOD_DARK : WATER_OUTLINE, true);
        text(g, font, "No art learned.", px + P_W / 2.0F, y + 126, 0.75F, INK_SOFT, true);
        text(g, font, "One art at a time: skill keys 1-11 cast it.", px + P_W / 2.0F, y + 136, 0.75F, INK_FADE, true);

        if (demon) {
            // Blood Demon Arts are granted by command (/kimetsu art grant <player> thread), not picked here.
            text(g, font, "A Blood Demon Art is granted to you", px + P_W / 2.0F, y + 150, 0.75F, BLOOD_DARK, true);
            text(g, font, "(/kimetsu art grant <player> thread)", px + P_W / 2.0F, y + 160, 0.75F, INK_FADE, true);
            return;
        }
        // Nobody starts with a breathing: it comes from an art scroll (or the learn command).
        float cx = px + P_W / 2.0F;
        text(g, font, "Read a Breathing art scroll to learn one", cx, y + 150, 0.75F, WATER_DARK, true);
        text(g, font, "(/kimetsu art learn water|flame)", cx, y + 160, 0.75F, INK_FADE, true);
        text(g, font, "Breathing forms need a Nichirin sword in hand.", cx, y + 174, 0.75F, INK_SOFT, true);
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Hit hit : hits) {
                if (hit.contains(event.x(), event.y())) {
                    hit.action().run();
                    ClientSfx.ui(KimetsuSounds.UI_CLICK);
                    return true;
                }
            }
        }
        bindingForm = -1;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int px = leftPos + P_X;
        boolean overPage = mouseX >= px && mouseX < px + P_W && mouseY >= topPos && mouseY < topPos + H;
        if (overPage && tab == Tab.STATS) {
            statsScroll = clampScroll(statsScroll - scrollY * 14, statsContentH);
            return true;
        }
        if (overPage && tab == Tab.SKILLS) {
            skillsScroll = clampScroll(skillsScroll - scrollY * 14, skillsContentH);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (bindingForm > 0) {
            int key = skillKeyIndex(event);
            if (key >= 0) {
                SkillBindings.bind(bindingForm, key);
                bindingForm = -1;
            } else if (event.key() == GLFW.GLFW_KEY_DELETE || event.key() == GLFW.GLFW_KEY_BACKSPACE) {
                SkillBindings.unbind(bindingForm);
                bindingForm = -1;
            } else if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                bindingForm = -1;
            }
            return true;
        }
        if (KeyBindings.CHARACTER_BOOK.matches(event)) {
            onClose();
            return true;
        }
        if (Minecraft.getInstance().options.keyInventory.matches(event)) {
            return true; // E does nothing here; this screen is on I.
        }
        return super.keyPressed(event);
    }

    private int skillKeyIndex(KeyEvent event) {
        Minecraft client = Minecraft.getInstance();
        for (int i = 0; i < client.options.keyHotbarSlots.length && i < 9; i++) {
            if (client.options.keyHotbarSlots[i].matches(event)) {
                return i;
            }
        }
        if (event.key() == GLFW.GLFW_KEY_0) {
            return 9;
        }
        if (event.key() == GLFW.GLFW_KEY_MINUS) {
            return 10;
        }
        return -1;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return mouseX < left - 8 || mouseY < top - TOP_ROOM || mouseX >= left + imageWidth || mouseY >= top + imageHeight + 4;
    }

    // ------------------------------------------------------------------
    // Small drawing helpers
    // ------------------------------------------------------------------

    private static void slotFrame(GuiGraphics g, int sx, int sy, int border, int fill) {
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, border);
        g.fill(sx, sy, sx + 16, sy + 16, fill);
        g.fill(sx, sy, sx + 16, sy + 1, withAlpha(INK, 0x40));
        g.fill(sx, sy, sx + 1, sy + 16, withAlpha(INK, 0x40));
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private void rightText(GuiGraphics g, String s, float right, float y, float scale, int color) {
        text(g, font, s, right - font.width(s) * scale, y, scale, color, false);
    }

    /** Flat paper button with a red hanko bar on hover. */
    private void button(GuiGraphics g, int bx, int by, int bw, int bh, String label, boolean enabled, boolean hover) {
        int bg = !enabled ? PAPER_DARK : (hover ? PAPER : PAPER_SHADE);
        g.fill(bx, by, bx + bw, by + bh, bg);
        outline(g, bx, by, bw, bh, enabled ? INK : INK_FADE);
        if (enabled && hover) {
            g.fill(bx + 1, by + bh - 3, bx + bw - 1, by + bh - 1, HANKO);
        }
        text(g, font, label, bx + bw / 2.0F, by + (bh - 8) / 2.0F + 1, 1.0F, enabled ? INK : INK_FADE, true);
    }

    private void smallButton(GuiGraphics g, int bx, int by, String label, boolean enabled, boolean hover) {
        g.fill(bx, by, bx + 12, by + 12, enabled ? (hover ? HANKO_LIGHT : HANKO) : PAPER_DARK);
        g.fill(bx, by + 11, bx + 12, by + 12, enabled ? HANKO_DARK : INK_FADE);
        text(g, font, label, bx + 6.5F, by + 2, 1.0F, enabled ? PAPER : INK_FADE, true);
    }

    private static void scrollBar(GuiGraphics g, int sx, int top, int bottom, double scroll, int contentH) {
        int viewH = bottom - top;
        if (contentH <= viewH) {
            return;
        }
        g.fill(sx, top, sx + 2, bottom, withAlpha(INK, 0x30));
        int thumbH = Math.max(12, viewH * viewH / contentH);
        int thumbY = top + (int) ((viewH - thumbH) * scroll / (contentH - viewH));
        g.fill(sx, thumbY, sx + 2, thumbY + thumbH, INK_SOFT);
    }

    private double clampScroll(double scroll, int contentH) {
        int viewH = tab == Tab.SKILLS ? VIEW_BOTTOM - SKILL_VIEW_TOP : VIEW_BOTTOM - VIEW_TOP;
        return Math.max(0, Math.min(scroll, Math.max(0, contentH - viewH)));
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static boolean isDemon() {
        return ClientSkillMode.isDemon();
    }

    private static String fmt1(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String fmt2(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String raceKanji(String faction) {
        return Faction.DEMON.name().equals(faction) ? "鬼" : "人";
    }

    private static String raceName(String faction) {
        return Faction.DEMON.name().equals(faction) ? "Demon" : "Human";
    }

    private static String factionName(String faction) {
        try {
            return Faction.valueOf(faction).getDisplayName();
        } catch (IllegalArgumentException | NullPointerException exception) {
            return "-";
        }
    }

    private static String titleCase(String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        return value.charAt(0) + value.substring(1).toLowerCase(Locale.ROOT);
    }
}
