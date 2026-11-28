package com.kimetsu.eternalnight.item;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class KIMETSUItems {
    private static final ResourceKey<Item> NICHIRIN_SWORD_KEY = ResourceKey.create(
            Registries.ITEM,
            KIMETSUETERNALNIGHT.id("nichirin_sword")
    );

    public static final Item NICHIRIN_SWORD = Registry.register(
            BuiltInRegistries.ITEM,
            NICHIRIN_SWORD_KEY,
            new Item(new Item.Properties()
                    .sword(ToolMaterial.IRON, 3.0F, -2.4F)
                    .setId(NICHIRIN_SWORD_KEY))
    );

    private KIMETSUItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT)
                .register(entries -> entries.accept(NICHIRIN_SWORD));
        KIMETSUETERNALNIGHT.LOGGER.info("Registered KIMETSU starter Nichirin sword");
    }
}
