package com.henima.battlerestore.mixin;

import com.henima.battlerestore.WeatherHooks;
import com.henima.battlerestore.WeatherView;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rain per weather zone, on the server (wet or dry) and the client (sky and sounds). */
@Mixin(Level.class)
public abstract class LevelMixin implements WeatherHooks.RawWeather {
	@Shadow
	protected float oRainLevel;
	@Shadow
	protected float rainLevel;
	@Shadow
	protected float oThunderLevel;
	@Shadow
	protected float thunderLevel;

	@Override
	public float battlerestore$rawRain(float partial) {
		return Mth.lerp(partial, oRainLevel, rainLevel);
	}

	@Override
	public float battlerestore$rawThunder(float partial) {
		return Mth.lerp(partial, oThunderLevel, thunderLevel);
	}

	@Inject(method = "isRainingAt", at = @At("HEAD"), cancellable = true)
	private void battlerestore$rainingAt(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		Level self = (Level) (Object) this;
		int code = WeatherHooks.precipitation(self, pos.getX(), pos.getZ(), battlerestore$rawRain(1) > 0.2f);
		if (code == WeatherHooks.VANILLA) return;
		cir.setReturnValue(code == WeatherHooks.NATURAL && self.canSeeSky(pos) && self.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() <= pos.getY()
				&& !self.getBiome(pos).value().coldEnoughToSnow(pos));
	}

	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void battlerestore$rain(float partial, CallbackInfoReturnable<Float> cir) {
		if (((Level) (Object) this).isClientSide()) cir.setReturnValue(WeatherView.rain(battlerestore$rawRain(partial), partial));
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void battlerestore$thunder(float partial, CallbackInfoReturnable<Float> cir) {
		Level self = (Level) (Object) this;
		if (self.isClientSide()) cir.setReturnValue(WeatherView.thunder(battlerestore$rawThunder(partial), partial) * self.getRainLevel(partial));
	}
}
