package com.kimetsu.eternalnight.client.appearance;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.Appearance;
import com.kimetsu.eternalnight.character.AppearanceSync;
import com.kimetsu.eternalnight.client.screen.CharacterCreationScreen;
import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Client side of character looks: every player's character name and look
 * (from the server), and one painted skin texture per distinct look.
 */
public final class ClientAppearance implements ClientModInitializer {

    private record Entry(String name, Appearance look) {
    }

    private static final Map<UUID, Entry> ENTRIES = new HashMap<>();
    private static final Map<String, PlayerSkin> SKINS = new HashMap<>();
    /** Which look a painted skin texture belongs to (the hair layer reads it). */
    private static final Map<ResourceLocation, Appearance> LOOKS = new HashMap<>();

    @Override
    public void onInitializeClient() {
        AppearanceSync.clientNames = uuid -> {
            Entry entry = ENTRIES.get(uuid);
            return entry == null || entry.name().isEmpty() ? null : entry.name();
        };

        ClientPlayNetworking.registerGlobalReceiver(AppearanceSync.LookPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    Appearance look = payload.look().length == 0 ? null
                            : Appearance.fromArray(payload.look()).clamp(true);
                    if (payload.name().isEmpty() && look == null) {
                        ENTRIES.remove(payload.player());
                    } else {
                        ENTRIES.put(payload.player(), new Entry(payload.name(), look));
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(AppearanceSync.ResultPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().screen instanceof CharacterCreationScreen screen) {
                        screen.onResult(payload.ok(), payload.message());
                    }
                }));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                @SuppressWarnings("unchecked")
                var parent = (RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer;
                helper.register(new HairLayer(parent));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientAppearance::clear));
    }

    /** Painted skin for a player's character, or null to keep their own skin. */
    public static PlayerSkin skinOf(UUID player) {
        Entry entry = ENTRIES.get(player);
        return entry == null || entry.look() == null ? null : skinFor(entry.look());
    }

    /** Cached skin for a look (one texture per distinct look). */
    public static PlayerSkin skinFor(Appearance look) {
        return SKINS.computeIfAbsent(look.key(), key -> {
            ResourceLocation id = KIMETSUETERNALNIGHT.id("character_skin/" + key);
            NativeImage image = new NativeImage(64, 64, true);
            SkinPainter.paint(image, look);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            LOOKS.put(id, look.copy());
            return skin(id, look);
        });
    }

    /** The look painted onto this skin texture, or null for any other skin. */
    public static Appearance lookOf(ResourceLocation texture) {
        return LOOKS.get(texture);
    }

    /** Lets the creation screen's preview skin show its 3D hair too. */
    public static void mapLook(ResourceLocation texture, Appearance look) {
        LOOKS.put(texture, look.copy());
    }

    public static void unmapLook(ResourceLocation texture) {
        LOOKS.remove(texture);
    }

    static PlayerSkin skin(ResourceLocation id, Appearance look) {
        ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(id, id);
        return PlayerSkin.insecure(asset, null, null, look.female() ? PlayerModelType.SLIM : PlayerModelType.WIDE);
    }

    private static void clear() {
        ENTRIES.clear();
        var textures = Minecraft.getInstance().getTextureManager();
        for (PlayerSkin skin : SKINS.values()) {
            if (skin.body() instanceof ClientAsset.ResourceTexture texture) {
                textures.release(texture.texturePath());
            }
        }
        SKINS.clear();
        LOOKS.clear();
        HairLayer.clear();
    }
}
