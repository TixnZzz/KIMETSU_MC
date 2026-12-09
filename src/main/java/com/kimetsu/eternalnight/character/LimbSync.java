package com.kimetsu.eternalnight.character;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Severed arms on the model (plan 8A {@code limbMask}): the server sends each
 * player's arm mask to everyone who can see them; the client hides those arms
 * and what they hold. Also the one game rule of a lost arm for now: the
 * off-hand slot of a lost arm stays empty (its item goes back to the inventory).
 */
public final class LimbSync {

    /** {@code mask}: bit0 = right arm gone, bit1 = left arm gone. {@code fresh} = just cut (play effects). */
    public record LimbStatePayload(int entityId, int mask, boolean fresh) implements CustomPacketPayload {
        public static final Type<LimbStatePayload> TYPE = new Type<>(KIMETSUETERNALNIGHT.id("limb_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LimbStatePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, LimbStatePayload::entityId,
                ByteBufCodecs.VAR_INT, LimbStatePayload::mask,
                ByteBufCodecs.BOOL, LimbStatePayload::fresh,
                LimbStatePayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.entity.EntityType<?>> LIMB_KEY =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    KIMETSUETERNALNIGHT.id("severed_limb"));

    public static net.minecraft.world.entity.EntityType<SeveredLimb> LIMB_TYPE;

    private LimbSync() {
    }

    static void register() {
        LIMB_TYPE = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
                LIMB_KEY,
                net.minecraft.world.entity.EntityType.Builder.<SeveredLimb>of(SeveredLimb::new,
                                net.minecraft.world.entity.MobCategory.MISC)
                        .sized(0.3F, 0.25F)
                        .noSave()
                        .clientTrackingRange(8)
                        .build(LIMB_KEY));

        PayloadTypeRegistry.playS2C().register(LimbStatePayload.TYPE, LimbStatePayload.CODEC);

        EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
            if (tracked instanceof ServerPlayer target) {
                int mask = maskOf(target);
                if (mask != 0) {
                    ServerPlayNetworking.send(viewer, new LimbStatePayload(target.getId(), mask, false));
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> broadcast(handler.player, false)));

        ServerTickEvents.END_SERVER_TICK.register(LimbSync::tick);
    }

    public static int maskOf(ServerPlayer player) {
        return CharacterCore.get(player).map(profile -> InjuryRules.limbMask(profile.injuries)).orElse(0);
    }

    /** Off-hand arm of a player: the arm that is not the main arm. */
    public static String offArm(ServerPlayer player) {
        return player.getMainArm() == HumanoidArm.RIGHT ? InjuryRules.LEFT_ARM : InjuryRules.RIGHT_ARM;
    }

    /** Sends the player's mask to them and everyone tracking them. */
    public static void broadcast(ServerPlayer player, boolean fresh) {
        LimbStatePayload payload = new LimbStatePayload(player.getId(), maskOf(player), fresh);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
        emptyLostOffHand(player);
    }

    /** World position of a shoulder joint (arm pivot 22 px up, 5 px to the side, player scale). */
    static net.minecraft.world.phys.Vec3 shoulder(ServerPlayer player, boolean right) {
        net.minecraft.world.phys.Vec3 look = net.minecraft.world.phys.Vec3.directionFromRotation(0, player.yBodyRot);
        net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x);
        double scale = 0.9375D;
        return player.position().add(side.scale((right ? 1.0D : -1.0D) * 5.0D / 16.0D * scale))
                .add(0, 22.0D / 16.0D * scale, 0);
    }

    /**
     * After an arm was cut (spike look, plan 8A): the arm flies off as a
     * {@link SeveredLimb}, blood sprays from the shoulder, the model updates
     * for everyone, and the lost hand's off-hand item goes to the inventory.
     */
    static void onSevered(ServerPlayer victim, String arm) {
        var level = (net.minecraft.server.level.ServerLevel) victim.level();
        boolean right = InjuryRules.RIGHT_ARM.equals(arm);
        net.minecraft.world.phys.Vec3 s = shoulder(victim, right);
        net.minecraft.world.phys.Vec3 look = net.minecraft.world.phys.Vec3.directionFromRotation(0, victim.yBodyRot);
        net.minecraft.world.phys.Vec3 out = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x).scale(right ? 1.0 : -1.0);

        SeveredLimb limb = LIMB_TYPE.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (limb != null) {
            limb.setSide(right ? 0 : 1);
            limb.setOwnerId(victim.getId());
            limb.snapTo(s.x, s.y - 0.35, s.z, victim.yBodyRot, 0.0F);
            limb.setDeltaMovement(look.scale(0.2).add(out.scale(0.12)).add(0, 0.3, 0));
            level.addFreshEntity(limb);
        }
        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xB01020, 1.6F),
                s.x, s.y, s.z, 40, 0.15, 0.15, 0.15, 0.05);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                        net.minecraft.core.particles.ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState()),
                s.x, s.y, s.z, 30, 0.2, 0.2, 0.2, 0.15);
        broadcast(victim, true);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            emptyLostOffHand(player);
        }
    }

    /** A lost off-hand arm holds nothing: the item moves into the inventory (never dropped). */
    private static void emptyLostOffHand(ServerPlayer player) {
        ItemStack offHand = player.getOffhandItem();
        if (offHand.isEmpty() || !InjuryRules.isArmGone(maskOf(player), offArm(player))) {
            return;
        }
        ItemStack moved = offHand.copy();
        if (player.getInventory().add(moved)) {
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        } else {
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, moved); // inventory full: keep what is left
        }
    }
}
