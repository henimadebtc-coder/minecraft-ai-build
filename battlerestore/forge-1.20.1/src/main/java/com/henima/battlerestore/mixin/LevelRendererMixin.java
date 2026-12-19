package com.henima.battlerestore.mixin;

import com.henima.battlerestore.WeatherHooks;
import com.henima.battlerestore.WeatherView;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Which columns around the camera get rain or snow drawn, and the sound of rain. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Redirect(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;hasPrecipitation()Z"))
	private boolean battlerestore$hasPrecipitation(Biome biome) {
		return biome.hasPrecipitation() || WeatherView.any();
	}

	@Redirect(method = {"renderSnowAndRain", "tickRain"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
	private Biome.Precipitation battlerestore$precipitation(Biome biome, BlockPos pos) {
		Biome.Precipitation vanilla = biome.getPrecipitationAt(pos);
		if (!WeatherView.any()) return vanilla;
		int code = WeatherView.column(pos.getX(), pos.getZ());
		if (code == WeatherHooks.VANILLA) return WeatherView.worldRain() > 0 ? vanilla : Biome.Precipitation.NONE;
		if (code == WeatherHooks.NONE) return Biome.Precipitation.NONE;
		return code == WeatherHooks.SNOW || biome.coldEnoughToSnow(pos) ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
	}
}
