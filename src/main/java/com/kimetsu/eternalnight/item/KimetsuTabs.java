package com.kimetsu.eternalnight.item;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.dummy.KimetsuDummy;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * The mod's own creative tabs, so KIMETSU items sit apart from vanilla:
 * Nichirin swords, breathing scrolls (human), demon scrolls (Blood Demon Arts),
 * and utility items (blank / reset scrolls, talisman, training dummy).
 */
public final class KimetsuTabs {

    private KimetsuTabs() {
    }

    static void register() {
        tab("swords", new ItemStack(KIMETSUItems.NICHIRIN_SWORD), (params, out) -> KIMETSUItems.NICHIRIN_SWORDS.forEach(out::accept));
        tab("breath_scrolls", new ItemStack(KIMETSUItems.ART_SCROLL_WATER),
                (params, out) -> KIMETSUItems.HUMAN_SCROLLS.forEach(out::accept));
        tab("demon_scrolls", new ItemStack(KIMETSUItems.DEMON_SCROLLS.get(1)),
                (params, out) -> KIMETSUItems.DEMON_SCROLLS.forEach(out::accept));
        tab("utility", new ItemStack(KimetsuDummy.ITEM), (params, out) -> {
            out.accept(KIMETSUItems.ART_SCROLL_BLANK);
            out.accept(KIMETSUItems.FACTION_RESET_SCROLL);
            out.accept(KIMETSUItems.WATER_BREATHING_TALISMAN);
            out.accept(KimetsuDummy.ITEM);
        });
    }

    private static void tab(String name, ItemStack icon, CreativeModeTab.DisplayItemsGenerator items) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KIMETSUETERNALNIGHT.id(name), FabricItemGroup.builder()
                .icon(() -> icon)
                .title(Component.translatable("itemGroup.kimetsu-eternal-night." + name))
                .displayItems(items)
                .build());
    }
}
