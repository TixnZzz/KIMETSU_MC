package com.kimetsu.eternalnight.client.water;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Pulls the biome water colour halfway toward a muted blue-green so water reads natural
 * without shaders. Goes through Fabric's FluidRenderHandler, which Sodium also honours.
 */
public final class WaterTint {
	private static final int TARGET = 0x3A6E78;
	private static final float BLEND = 0.5f;

	private WaterTint() {}

	public static void register() {
		FluidRenderHandler vanilla = FluidRenderHandlerRegistry.INSTANCE.get(Fluids.WATER);
		FluidRenderHandler tinted = new FluidRenderHandler() {
			@Override
			public TextureAtlasSprite[] getFluidSprites(BlockAndTintGetter view, BlockPos pos, FluidState state) {
				return vanilla.getFluidSprites(view, pos, state);
			}

			@Override
			public int getFluidColor(BlockAndTintGetter view, BlockPos pos, FluidState state) {
				int c = vanilla.getFluidColor(view, pos, state);
				return ARGB.lerp(BLEND, c, (c & 0xFF000000) | TARGET);
			}

			@Override
			public void reloadTextures(TextureAtlas atlas) {
				vanilla.reloadTextures(atlas);
			}
		};
		FluidRenderHandlerRegistry.INSTANCE.register(Fluids.WATER, Fluids.FLOWING_WATER, tinted);
	}
}
