package com.henima.megastructure.client;

import com.henima.megastructure.Megastructure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Atmospheric haze on the planet: vanilla fog only thickens at the edge of the render distance, so it starts
 * much nearer here and the far megastructures sink into a pale-blue veil. (1.20.1 has no fog setting in data.)
 */
@Mod.EventBusSubscriber(modid = Megastructure.MOD_ID, value = Dist.CLIENT)
public final class PlanetFog {
	private PlanetFog() {}

	@SubscribeEvent
	public static void fog(ViewportEvent.RenderFog event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
		if (!mc.level.dimensionTypeId().location().equals(Megastructure.id("planet"))) return;
		float far = event.getFarPlaneDistance();
		event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), Math.max(24f, far * 0.2f)));
		event.setCanceled(true);
	}
}
