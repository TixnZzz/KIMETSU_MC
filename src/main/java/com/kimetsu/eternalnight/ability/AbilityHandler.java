package com.kimetsu.eternalnight.ability;

import com.kimetsu.eternalnight.sound.KimetsuSounds;
import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.ability.flame.FlameForms;
import com.kimetsu.eternalnight.ability.thread.ThreadArts;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.character.CharacterProfile;
import com.kimetsu.eternalnight.character.CharacterStorage;
import com.kimetsu.eternalnight.character.Faction;
import com.kimetsu.eternalnight.item.KIMETSUItems;
import com.kimetsu.eternalnight.network.FormCooldownPayload;
import com.kimetsu.eternalnight.player.FormCooldowns;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.util.Optional;

/**
 * Server-side entry point for every breathing form.
 *
 * <p>The client only sends a form id. Sword, faction, cooldown and cast order are
 * all decided here.</p>
 */
public final class AbilityHandler {

    public static final TagKey<Item> SWORDS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("kimetsu", "swords"));

    private AbilityHandler() {
    }

    public static void use(ServerPlayer player, int formId) {
        BreathForm form = formOf(formId);

        if (form == null) {
            return;
        }

        ServerLevel level = (ServerLevel) player.level();

        // Breathing forms need a Nichirin blade in hand (any of the six). Blood Demon
        // Arts are not breathing: they keep their own (bare-hand) rules.
        if (SkillIds.isThread(formId) || SkillIds.isDemonArt(formId)) {
            // Demon Blood Demon Art (Thread or one of the data-driven nine): demons only, bare hands allowed.
            if (!isDemon(player)) {
                player.displayClientMessage(Component.translatable("kimetsu.form.thread.demon_only"), true);
                return;
            }
            if (!SkillArts.knows(player, SkillIds.isThread(formId) ? SkillArts.THREAD : SkillIds.style(formId))) {
                player.displayClientMessage(Component.translatable("kimetsu.art.not_learned"), true);
                return;
            }
        } else {
            if (!isAllowedFaction(player)) {
                player.displayClientMessage(Component.translatable("kimetsu.form.demon_cannot_breathe"), true);
                return;
            }

            if (!SkillArts.knows(player, artOf(formId))) {
                player.displayClientMessage(Component.translatable("kimetsu.art.not_learned"), true);
                return;
            }

            if (!holdsNichirin(player)) {
                player.displayClientMessage(Component.translatable("kimetsu.form.requires_sword"), true);
                return;
            }
        }

        long now = level.getGameTime();

        if (!FormCooldowns.isReady(player.getUUID(), formId, now)) {
            return;
        }

        FormCooldowns.set(player.getUUID(), formId, form.cooldownTicks(), now);
        KimetsuSounds.formCast(level, player, formId);
        form.cast(level, player);
        sync(player);
    }

    public static boolean isHoldingSword(ServerPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.isEmpty() && mainHand.is(SWORDS)) {
            return true;
        }

        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(SWORDS)) {
                return true;
            }
        }

        return false;
    }

    /** Same checks as {@link #use} before the cooldown (hold-and-release start uses it). */
    public static boolean canUseForm(ServerPlayer player, int formId) {
        if (SkillIds.isThread(formId)) {
            return ThreadArts.get(formId) != null && isDemon(player)
                    && SkillArts.knows(player, SkillArts.THREAD);
        }
        if (SkillIds.isDemonArt(formId)) {
            return formOf(formId) != null && isDemon(player) && SkillArts.knows(player, SkillIds.style(formId));
        }
        return formOf(formId) != null && isAllowedFaction(player)
                && SkillArts.knows(player, artOf(formId))
                && holdsNichirin(player);
    }

    /**
     * A Nichirin blade (any of {@link KIMETSUItems#NICHIRIN_SWORDS}, any color) in the
     * main hand. Breathing forms need it. Vanilla swords do not count. Shared by
     * server and client so both sides agree.
     */
    public static boolean holdsNichirin(net.minecraft.world.entity.player.Player player) {
        ItemStack mainHand = player.getMainHandItem();
        return !mainHand.isEmpty() && KIMETSUItems.NICHIRIN_SWORDS.contains(mainHand.getItem());
    }

    /** Form behind any skill id (Water 1..11, Thread 101..111, Flame 301..311), or null. */
    public static BreathForm formOf(int formId) {
        if (SkillIds.isThread(formId)) {
            return ThreadArts.get(formId);
        }
        if (SkillIds.isFlame(formId)) {
            return FlameForms.get(formId);
        }
        if (SkillIds.isBreath(formId)) {
            return com.kimetsu.eternalnight.ability.breath.BreathForms.get(formId);
        }
        return WaterForms.get(formId);
    }

    /** Art a breathing form belongs to (water / flame / one of the twelve breaths). */
    public static String artOf(int formId) {
        if (SkillIds.isFlame(formId)) {
            return SkillArts.FLAME;
        }
        if (SkillIds.isBreath(formId)) {
            return SkillIds.style(formId);
        }
        return SkillArts.WATER;
    }

    /** Empty main hand: demon arts are cast bare-handed. */
    public static boolean isBareHanded(net.minecraft.world.entity.player.Player player) {
        return player.getMainHandItem().isEmpty();
    }

    /** True only for a saved DEMON character (fail closed). */
    public static boolean isDemon(ServerPlayer player) {
        try {
            Optional<CharacterProfile> profile = CharacterStorage.find(player.level().getServer(), player.getUUID());
            return profile.isPresent() && Faction.DEMON.name().equals(profile.get().faction);
        } catch (IOException exception) {
            KIMETSUETERNALNIGHT.LOGGER.warn("Unable to read KIMETSU character for thread check", exception);
            return false;
        }
    }

    public static boolean isAllowedFaction(ServerPlayer player) {
        try {
            Optional<CharacterProfile> profile = CharacterStorage.find(
                    player.level().getServer(),
                    player.getUUID()
            );

            if (profile.isEmpty()) {
                return true;
            }

            return !Faction.DEMON.name().equals(profile.get().faction);
        } catch (IOException exception) {
            // Fail closed: if the save cannot be read, nobody gets to use a form.
            KIMETSUETERNALNIGHT.LOGGER.warn("Unable to read KIMETSU character for form check", exception);
            return false;
        }
    }

    public static void sync(ServerPlayer player) {
        long now = player.level().getGameTime();
        ServerPlayNetworking.send(
                player,
                new FormCooldownPayload(FormCooldowns.remaining(player.getUUID(), now))
        );
    }
}
