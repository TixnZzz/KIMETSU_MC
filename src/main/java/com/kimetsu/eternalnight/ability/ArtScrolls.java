package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.ability.breath.BreathElement;
import com.kimetsu.eternalnight.combat.ElementVfx;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.anim.PlayerAnimSync;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.network.OpenFactionScreenPayload;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.ServerVfxSink;
import com.kimetsu.eternalnight.combat.ThreadVfx;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.item.ArtScrollItem;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.kimetsu.eternalnight.progression.Progression;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server side of reading an art scroll ({@link ArtScrollItem}).
 *
 * <p>Timeline (ticks after the click, matches clip {@code misc.scroll_use}):
 * t0 unroll + page sound, t10 element motes gather at the hands, t{@value #APPLY}
 * arms thrown up: art changes, element burst, one scroll used up. The ritual stops
 * if the player dies, leaves, or the scroll leaves their inventory.</p>
 */
public final class ArtScrolls {

    /** Server tick of the art change (= clip time 1.1 s). */
    public static final int APPLY = 22;
    public static final String CLIP = "misc.scroll_use";
    /** Scroll "art" of the faction reset scroll: drops the character, back to faction pick. */
    public static final String RESET = "reset_faction";

    private static final Map<UUID, Ritual> ACTIVE = new HashMap<>();

    private ArtScrolls() {
    }

    private static final class Ritual {
        final ItemStack stack;
        final String art;
        final String before;
        int age;

        Ritual(ItemStack stack, String art, String before) {
            this.stack = stack;
            this.art = art;
            this.before = before;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ArtScrollPayload.TYPE, ArtScrollPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ArtScrollPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    Inventory inventory = player.getInventory();
                    if (payload.slot() >= 0 && payload.slot() < inventory.getContainerSize()) {
                        begin(player, inventory.getItem(payload.slot()));
                    }
                }));
        ServerTickEvents.END_SERVER_TICK.register(ArtScrolls::tick);
        // Op/test: read the scroll in the main hand (same as right click).
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("kimetsu").then(Commands.literal("art")
                        .then(Commands.literal("read").requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    begin(player, player.getMainHandItem());
                                    return 1;
                                })))));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUUID()));
    }

    /** Starts reading {@code stack} if it is an art scroll that would change something. */
    public static void begin(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArtScrollItem scroll) || ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        Optional<CharacterProfile> found = Progression.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
            return;
        }
        String current = found.get().art();
        String art = scroll.art();
        if (RESET.equals(art)) {
            // Faction reset scroll: having the item is the permission (no recipe,
            // only /give or creative). Server checks the real stack; any faction may use it.
        } else if (SkillArts.NONE.equals(art)) {
            if (SkillArts.NONE.equals(current)) {
                player.displayClientMessage(Component.translatable("kimetsu.art.nothing"), true);
                return;
            }
        } else if (!SkillArts.allowed(found.get().faction, art)) {
            player.displayClientMessage(Component.translatable("kimetsu.art.wrong_faction"), true);
            return;
        } else if (art.equals(current)) {
            player.displayClientMessage(Component.translatable("kimetsu.scroll.already",
                    Component.translatable("kimetsu.art." + art)), true);
            return;
        }
        ACTIVE.put(player.getUUID(), new Ritual(stack, art, current));
        PlayerAnimSync.playOnce(player, CLIP);
        ServerLevel level = player.level();
        KimetsuSounds.play(level, player, KimetsuSounds.SCROLL_OPEN, 1.0F, 1.0F);
    }

    private static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Ritual>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Ritual> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Ritual ritual = entry.getValue();
            if (player == null || !player.isAlive() || !holds(player, ritual.stack)) {
                it.remove();
                continue;
            }
            ritual.age++;
            ServerLevel level = player.level();
            VfxSink sink = new ServerVfxSink(level);
            Vec3 hands = hands(player);
            boolean reset = RESET.equals(ritual.art);
            boolean forget = reset || SkillArts.NONE.equals(ritual.art);
            if (ritual.age == 10) {
                gather(level, sink, hands, forget ? ritual.before : ritual.art);
            }
            if (ritual.age < APPLY) {
                continue;
            }
            it.remove();
            boolean done = reset ? resetFaction(player)
                    : forget ? SkillArts.forget(player) : SkillArts.swap(player, ritual.art);
            if (!done) {
                continue;
            }
            if (!player.hasInfiniteMaterials()) {
                ritual.stack.shrink(1);
            }
            if (forget) {
                fade(level, sink, player.position(), ritual.before);
            } else {
                burst(level, sink, player.position(), hands, ritual.art);
            }
            if (reset) {
                // Back to the faction pick (same screen as a new player).
                ServerPlayNetworking.send(player, OpenFactionScreenPayload.INSTANCE);
            }
        }
    }

    /** Drops the player's character. The new pick starts at level 1 with fresh stats, rank, lives, no art. */
    private static boolean resetFaction(ServerPlayer player) {
        try {
            if (!CharacterStorage.delete(player.level().getServer(), player.getUUID())) {
                player.displayClientMessage(Component.translatable("kimetsu.art.no_character"), true);
                return false;
            }
        } catch (java.io.IOException exception) {
            com.kimetsu.eternalnight.KIMETSUETERNALNIGHT.LOGGER.error("Unable to reset KIMETSU faction", exception);
            player.displayClientMessage(Component.translatable("kimetsu.faction_reset.failed"), true);
            return false;
        }
        com.kimetsu.eternalnight.KIMETSUETERNALNIGHT.LOGGER.info("KIMETSU faction reset by scroll: {}",
                player.getName().getString());
        player.displayClientMessage(Component.translatable("kimetsu.faction_reset.done"), false);
        return true;
    }

    /** The scroll is still somewhere in the player's inventory (same stack object). */
    private static boolean holds(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == stack) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 hands(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        return player.position().add(flat.scale(0.45D)).add(0.0D, 1.15D, 0.0D);
    }

    /** t10: small motes of the element at the open scroll. */
    private static void gather(ServerLevel level, VfxSink sink, Vec3 at, String art) {
        BreathElement el = BreathElement.ofArt(art);
        if (el != null) {
            ElementVfx.sparks(sink, el, at, 8, 0.25D);
            ElementVfx.motifs(sink, el, at, 5, 0.35D);
            KimetsuSounds.at(level, at, KimetsuSounds.SCROLL_GATHER, 0.8F, 1.0F);
            return;
        }
        switch (art) {
            case SkillArts.FLAME -> {
                FlameVfx.sparks(sink, at, 8, 0.25D);
                FlameVfx.embers(sink, at, 6, 0.35D);
            }
            case SkillArts.THREAD -> level.sendParticles(ModParticles.SILK_FLECK, at.x, at.y, at.z, 10, 0.3D, 0.25D, 0.3D, 0.02D);
            default -> level.sendParticles(ModParticles.WATER_FOAM, at.x, at.y, at.z, 6, 0.25D, 0.2D, 0.25D, 0.02D);
        }
        KimetsuSounds.at(level, at, KimetsuSounds.SCROLL_GATHER, 0.8F, 1.0F);
    }

    /** t22 learn: the new art rises around the player. */
    private static void burst(ServerLevel level, VfxSink sink, Vec3 feet, Vec3 hands, String art) {
        BreathElement el = BreathElement.ofArt(art);
        if (el != null) {
            ElementVfx.stroke(sink, el, FlameVfx.circle(feet.add(0.0D, 0.1D, 0.0D), 1.3D, 0.0D, Math.PI * 3.0D, 1, 2.4D),
                    1.0D, 16, true);
            ElementVfx.blast(sink, el, feet.add(0.0D, 0.2D, 0.0D), 1.6D, 24);
            ElementVfx.impact(sink, el, hands.add(0.0D, 0.6D, 0.0D));
            KimetsuSounds.at(level, feet, el.cast, 1.0F, 1.0F);
            KimetsuSounds.at(level, feet, el.finisher, 0.6F, 1.0F);
            return;
        }
        switch (art) {
            case SkillArts.FLAME -> {
                FlameVfx.stroke(sink, FlameVfx.circle(feet.add(0.0D, 0.1D, 0.0D), 1.3D, 0.0D, Math.PI * 3.0D, 1, 2.4D),
                        1.0D, 16, true);
                FlameVfx.blast(sink, feet.add(0.0D, 0.2D, 0.0D), 1.6D, 24);
                FlameVfx.impact(sink, hands.add(0.0D, 0.6D, 0.0D));
                KimetsuSounds.at(level, feet, KimetsuSounds.ART_LEARN_FLAME, 1.0F, 1.0F);
            }
            case SkillArts.THREAD -> {
                ThreadVfx.cageCut(level, feet);
                KimetsuSounds.at(level, feet, KimetsuSounds.ART_LEARN_THREAD, 0.8F, 1.0F);
                level.sendParticles(ModParticles.SILK_FLECK, feet.x, feet.y + 1.0D, feet.z, 16, 0.7D, 0.8D, 0.7D, 0.04D);
            }
            default -> {
                WaterVfx.whirlpoolStep(sink, feet, 1.5D, 0.0D, true);
                KimetsuSounds.at(level, feet, KimetsuSounds.ART_LEARN_WATER, 1.0F, 1.0F);
            }
        }
    }

    /** t22 forget: the old art scatters low and goes out. */
    private static void fade(ServerLevel level, VfxSink sink, Vec3 feet, String before) {
        BreathElement el = BreathElement.ofArt(before);
        if (el != null) {
            ElementVfx.groundRing(sink, el, feet, 1.4D);
            ElementVfx.bits(sink, el, feet.add(0.0D, 0.8D, 0.0D), 10, 0.5D);
            KimetsuSounds.at(level, feet, KimetsuSounds.ART_FORGET, 1.0F, 1.0F);
            return;
        }
        switch (before) {
            case SkillArts.FLAME -> {
                FlameVfx.groundRing(sink, feet, 1.4D);
                FlameVfx.embers(sink, feet.add(0.0D, 0.8D, 0.0D), 10, 0.5D);
            }
            case SkillArts.THREAD -> level.sendParticles(ModParticles.THREAD_SNIP, feet.x, feet.y + 1.0D, feet.z, 10, 0.5D, 0.6D, 0.5D, 0.25D);
            default -> WaterVfx.ripple(sink, feet, 1.6D);
        }
        KimetsuSounds.at(level, feet, KimetsuSounds.ART_FORGET, 1.0F, 1.0F);
    }
}
