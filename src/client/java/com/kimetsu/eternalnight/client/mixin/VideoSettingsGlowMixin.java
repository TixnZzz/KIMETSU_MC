package com.kimetsu.eternalnight.client.mixin;

import com.kimetsu.eternalnight.client.glow.GfxConfig;
import com.mojang.serialization.Codec;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/** Adds "KIMETSU Effects: Low/Mid/High" (GfxConfig) at the end of Video Settings. */
@Mixin(VideoSettingsScreen.class)
public abstract class VideoSettingsGlowMixin extends OptionsSubScreen {

	private VideoSettingsGlowMixin(Screen parent, Options options, Component title) {
		super(parent, options, title);
	}

	@Inject(method = "addOptions", at = @At("TAIL"))
	private void kimetsu$addGfxQuality(CallbackInfo ci) {
		if (this.list == null) return;
		this.list.addBig(new OptionInstance<>("kimetsu.options.graphics", OptionInstance.noTooltip(),
				(caption, q) -> Options.genericValueLabel(caption, Component.translatable("kimetsu.options.graphics." + q.name().toLowerCase(java.util.Locale.ROOT))),
				new OptionInstance.Enum<>(Arrays.asList(GfxConfig.Quality.values()), Codec.STRING.xmap(GfxConfig.Quality::valueOf, Enum::name)),
				GfxConfig.quality(), GfxConfig::setQuality));
	}
}
