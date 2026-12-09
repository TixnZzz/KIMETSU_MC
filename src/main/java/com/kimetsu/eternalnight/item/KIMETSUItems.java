package com.kimetsu.eternalnight.item;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.progression.StatBalance;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class KIMETSUItems {
    private static final ResourceKey<Item> WATER_BREATHING_TALISMAN_KEY = ResourceKey.create(
            Registries.ITEM,
            KIMETSUETERNALNIGHT.id("water_breathing_talisman")
    );

    /** Standard Nichirin blade (black steel). */
    public static final Item NICHIRIN_SWORD = sword("nichirin_sword");
    /** Colored Nichirin blades. Same stats on purpose (StatBalance): only the look differs. */
    public static final Item NICHIRIN_SWORD_WATER = sword("nichirin_sword_water");
    public static final Item NICHIRIN_SWORD_FLAME = sword("nichirin_sword_flame");
    public static final Item NICHIRIN_SWORD_THUNDER = sword("nichirin_sword_thunder");
    public static final Item NICHIRIN_SWORD_WIND = sword("nichirin_sword_wind");
    public static final Item NICHIRIN_SWORD_STONE = sword("nichirin_sword_stone");

    /** Every Nichirin blade, in creative-tab order. Keep data/kimetsu/tags/item/swords.json in sync. */
    public static final List<Item> NICHIRIN_SWORDS = List.of(
            NICHIRIN_SWORD,
            NICHIRIN_SWORD_WATER,
            NICHIRIN_SWORD_FLAME,
            NICHIRIN_SWORD_THUNDER,
            NICHIRIN_SWORD_WIND,
            NICHIRIN_SWORD_STONE
    );

    public static final Item WATER_BREATHING_TALISMAN = Registry.register(
            BuiltInRegistries.ITEM,
            WATER_BREATHING_TALISMAN_KEY,
            new WaterBreathingTalismanItem(new Item.Properties()
                    .stacksTo(1)
                    .setId(WATER_BREATHING_TALISMAN_KEY))
    );

    /** Art scrolls: learn (swap to) an art, or forget it (blank). See ArtScrollItem. */
    public static final Item ART_SCROLL_WATER = scroll("art_scroll_water", "water");
    public static final Item ART_SCROLL_FLAME = scroll("art_scroll_flame", "flame");
    public static final Item ART_SCROLL_THREAD = scroll("art_scroll_thread", "thread");
    public static final Item ART_SCROLL_BLANK = scroll("art_scroll_blank", "none");

    /** One scroll per data-driven human breathing (Thunder .. Moon), {@code art_scroll_<art>}. */
    public static final List<Item> BREATH_SCROLLS = java.util.Arrays.stream(
            com.kimetsu.eternalnight.ability.SkillIds.BREATHS).filter(com.kimetsu.eternalnight.ability.SkillIds::isHumanBreathArt)
            .map(art -> scroll("art_scroll_" + art, art)).toList();

    /** Demon scrolls: Thread, then one per Blood Demon Art (Destructive Death .. Dream). Demons only. */
    public static final List<Item> DEMON_SCROLLS = java.util.stream.Stream.concat(
            java.util.stream.Stream.of(ART_SCROLL_THREAD),
            java.util.Arrays.stream(com.kimetsu.eternalnight.ability.SkillIds.BREATHS)
                    .filter(com.kimetsu.eternalnight.ability.SkillIds::isDemonArtName)
                    .map(art -> scroll("art_scroll_" + art, art))).toList();

    /** Human breathing scrolls (Water, Flame, Thunder .. Moon). */
    public static final List<Item> HUMAN_SCROLLS = java.util.stream.Stream.concat(
            java.util.stream.Stream.of(ART_SCROLL_WATER, ART_SCROLL_FLAME), BREATH_SCROLLS.stream()).toList();

    public static final List<Item> ART_SCROLLS = java.util.stream.Stream.of(
                    HUMAN_SCROLLS.stream(), DEMON_SCROLLS.stream(), java.util.stream.Stream.of(ART_SCROLL_BLANK))
            .flatMap(x -> x).toList();

    /**
     * Faction reset scroll: same right click as an art scroll, but drops the whole
     * character and reopens the faction pick. No recipe: admins hand it out
     * (/give or creative tab), so holding one is the permission.
     */
    public static final Item FACTION_RESET_SCROLL = scroll("faction_reset_scroll",
            com.kimetsu.eternalnight.ability.ArtScrolls.RESET);

    private KIMETSUItems() {
    }

    private static Item scroll(String name, String art) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, KIMETSUETERNALNIGHT.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                new ArtScrollItem(art, new Item.Properties().stacksTo(16).setId(key)));
    }

    private static Item sword(String name) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, KIMETSUETERNALNIGHT.id(name));
        return Registry.register(
                BuiltInRegistries.ITEM,
                key,
                new Item(new Item.Properties()
                        // 1 (hand) + 2 (iron) - 1 = SWORD_BASE_DAMAGE (2). Stats do the rest.
                        .sword(ToolMaterial.IRON, StatBalance.SWORD_BASE_DAMAGE - 3.0F, -2.4F)
                        .setId(key))
        );
    }

    public static void register() {
        // Mod items live in their own creative tabs (KimetsuTabs), not in vanilla Combat.
        KimetsuTabs.register();

        KIMETSUETERNALNIGHT.LOGGER.info("Registered {} KIMETSU Nichirin swords", NICHIRIN_SWORDS.size());
        KIMETSUETERNALNIGHT.LOGGER.info("Registered KIMETSU Water Breathing talisman");
    }
}
