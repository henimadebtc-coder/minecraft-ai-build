package com.henima.battlerestore.mixin;

import com.henima.battlerestore.WeatherView;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Thick fog and sandstorms inside their zones. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void battlerestore$fog(Camera camera, int renderDistance, DeltaTracker delta, float darkness, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		float a = WeatherView.fog(delta.getGameTimeDeltaPartialTick(false));
		if (a <= 0.001f || camera.getFluidInCamera() != FogType.ATMOSPHERIC) return;
		FogData d = cir.getReturnValue();
		float end = WeatherView.fogEnd();
		d.environmentalStart = Mth.lerp(a, d.environmentalStart, 0);
		d.environmentalEnd = Mth.lerp(a, d.environmentalEnd, end);
		d.skyEnd = Mth.lerp(a, d.skyEnd, end);
		d.cloudEnd = Mth.lerp(a, d.cloudEnd, end);
		int c = WeatherView.fogColor();
		// Darker at night, in step with the game's own fog colour.
		float light = Math.max(d.color.x, Math.max(d.color.y, d.color.z));
		float k = Math.max(0.12f, Math.min(1, light / 0.75f)), t = a * 0.9f;
		d.color.set(Mth.lerp(t, d.color.x, (c >> 16 & 255) / 255f * k), Mth.lerp(t, d.color.y, (c >> 8 & 255) / 255f * k), Mth.lerp(t, d.color.z, (c & 255) / 255f * k), d.color.w);
	}
}
