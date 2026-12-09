package com.kimetsu.eternalnight.dummy;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** Registers the training dummy entity, its item and {@code /kimetsu dummy}. */
public final class KimetsuDummy {

    private static final ResourceKey<EntityType<?>> TYPE_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, KIMETSUETERNALNIGHT.id("training_dummy"));
    private static final ResourceKey<Item> ITEM_KEY =
            ResourceKey.create(Registries.ITEM, KIMETSUETERNALNIGHT.id("training_dummy"));

    public static final EntityType<TrainingDummy> TYPE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            TYPE_KEY,
            EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.6F, 2.0F)
                    .clientTrackingRange(10)
                    .noLootTable()
                    .build(TYPE_KEY));

    public static final Item ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            ITEM_KEY,
            new TrainingDummyItem(new Item.Properties().stacksTo(16).setId(ITEM_KEY)));

    private KimetsuDummy() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, TrainingDummy.createAttributes());

        // Creative tab entry: KimetsuTabs (Utility).

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("kimetsu")
                        .then(Commands.literal("dummy")
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    Vec3 look = player.getLookAngle();
                                    Vec3 flat = new Vec3(look.x, 0, look.z);
                                    flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
                                    Vec3 at = player.position().add(flat.scale(2.5));
                                    if (spawn(player.level(), at, player.getYRot() + 180.0F) == null) {
                                        ctx.getSource().sendFailure(Component.literal("Could not place a dummy here."));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Training dummy placed. Sneak-punch it with an empty hand to pick it up."), false);
                                    return 1;
                                }))));

        KIMETSUETERNALNIGHT.LOGGER.info("Registered KIMETSU training dummy");
    }

    /** Spawns a dummy standing at {@code at}, facing {@code yaw}. */
    public static TrainingDummy spawn(ServerLevel level, Vec3 at, float yaw) {
        TrainingDummy dummy = TYPE.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (dummy == null) {
            return null;
        }
        float snapped = Mth.wrapDegrees(Math.round(yaw / 22.5F) * 22.5F);
        dummy.snapTo(at.x, at.y, at.z, snapped, 0.0F);
        dummy.setYBodyRot(snapped);
        dummy.setYHeadRot(snapped);
        if (!level.noCollision(dummy)) {
            return null;
        }
        level.addFreshEntity(dummy);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ARMOR_STAND_PLACE,
                dummy.getSoundSource(), 0.75F, 0.8F);
        return dummy;
    }
}
