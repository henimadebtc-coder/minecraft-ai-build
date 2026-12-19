package com.henima.battlerestore.mixin;

import com.henima.battlerestore.WeatherHooks;
import com.henima.battlerestore.WeatherView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Which columns around the camera get rain or snow drawn. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	@Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
	private void battlerestore$precipitation(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
		if (!WeatherView.any()) return;
		int code = WeatherView.column(pos.getX(), pos.getZ());
		if (code == WeatherHooks.VANILLA) {
			// Rain near a rainy zone must not spill over into dry surroundings.
			if (WeatherView.worldRain() <= 0) cir.setReturnValue(Biome.Precipitation.NONE);
			return;
		}
		if (code == WeatherHooks.NONE) {
			cir.setReturnValue(Biome.Precipitation.NONE);
			return;
		}
		ClientLevel self = (ClientLevel) (Object) this;
		boolean snow = code == WeatherHooks.SNOW || self.getBiome(pos).value().coldEnoughToSnow(pos, self.getSeaLevel());
		cir.setReturnValue(snow ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN);
	}
}
