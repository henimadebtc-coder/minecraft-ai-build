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
    /** below the ground there is no sky: the haze of the level fills the picture */
    @Override public boolean renderSky(net.minecraft.client.multiplayer.ClientLevel l, int ticks, float pt, com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.Camera c, org.joml.Matrix4f m, boolean foggy, Runnable setupFog) { return c.getPosition().y < 40; }
    @Override public boolean renderClouds(net.minecraft.client.multiplayer.ClientLevel l, int ticks, float pt, com.mojang.blaze3d.vertex.PoseStack ps, double x, double y, double z, org.joml.Matrix4f m) { return y < 40; }
    /** height, then the colour of the haze there: neon violet, smoke, artificial daylight, embers */
    private static final float[][] HAZE = {{-1890, .17f, .06f, .035f}, {-1400, .13f, .055f, .04f}, {-1330, .60f, .74f, .84f}, {-930, .62f, .75f, .84f}, {-870, .20f, .185f, .165f}, {-480, .17f, .16f, .155f}, {-410, .15f, .08f, .24f}, {-70, .10f, .07f, .19f}};
    /** own colour of the haze at this height, or null above the ground */
    static float[] haze(double y) {
        if (y >= 40) return null; int i = 0; while (i < HAZE.length && HAZE[i][0] <= y) i++; if (i == 0) return new float[]{HAZE[0][1], HAZE[0][2], HAZE[0][3], 1}; float[] a = HAZE[i - 1]; if (i == HAZE.length) return new float[]{a[1], a[2], a[3], (float) Math.min(1, (40 - y) / 110)};
        float[] b = HAZE[i]; float t = (float) ((y - a[0]) / (b[0] - a[0])); return new float[]{a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t, 1};
    }
    @SubscribeEvent public static void register(RegisterDimensionSpecialEffectsEvent e) { e.register(ID, new MegaSky()); }

    @Mod.EventBusSubscriber(modid = AmanCity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Fog {
        private Fog() {}
        @SubscribeEvent public static void colour(ViewportEvent.ComputeFogColor e) {
            Minecraft m = Minecraft.getInstance(); if (m.level == null || !(m.level.effects() instanceof MegaSky) || e.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
            float[] h = haze(e.getCamera().getPosition().y); if (h == null) return; float k = h[3]; e.setRed(e.getRed() * (1 - k) + h[0] * k); e.setGreen(e.getGreen() * (1 - k) + h[1] * k); e.setBlue(e.getBlue() * (1 - k) + h[2] * k);
        }
        @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
            Minecraft m = Minecraft.getInstance(); if (m.level == null || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !(m.level.effects() instanceof MegaSky)) return;
            if (m.gameRenderer.getMainCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
            e.setNearPlaneDistance(e.getFarPlaneDistance() * .45f); e.setCanceled(true);
        }
    }
}
