package com.henima.amancity.forge.client;

import com.henima.amancity.forge.AmanCity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sky of the megacity: clouds between the sky streets and the cloud district, haze that starts early. How far one sees up
 *  and down is set in assets/minecraft/shaders/include/fog.glsl. */
@Mod.EventBusSubscriber(modid = AmanCity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MegaSky extends DimensionSpecialEffects {
    static final ResourceLocation ID = new ResourceLocation(AmanCity.MOD_ID, "megacity");
    private MegaSky() { super(960f, true, SkyType.NORMAL, false, false); }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 c, float b) { return c.multiply(b * .94f + .06f, b * .94f + .06f, b * .91f + .09f); }
    @Override public boolean isFoggyAt(int x, int z) { return false; }
    @SubscribeEvent public static void register(RegisterDimensionSpecialEffectsEvent e) { e.register(ID, new MegaSky()); }

    @Mod.EventBusSubscriber(modid = AmanCity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Fog {
        private Fog() {}
        @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
            Minecraft m = Minecraft.getInstance(); if (m.level == null || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !(m.level.effects() instanceof MegaSky)) return;
            if (m.gameRenderer.getMainCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
            e.setNearPlaneDistance(e.getFarPlaneDistance() * .45f); e.setCanceled(true);
        }
    }
}
