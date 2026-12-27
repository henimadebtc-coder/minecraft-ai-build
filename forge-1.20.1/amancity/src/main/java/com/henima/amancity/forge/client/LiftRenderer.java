package com.henima.amancity.forge.client;

import com.henima.amancity.forge.AmanCity;
import com.henima.amancity.forge.LiftCar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Cabin with floor, three walls, lit ceiling and handrail, and two door leaves that slide apart. */
public class LiftRenderer extends EntityRenderer<LiftCar> {
    static final ResourceLocation CABIN = new ResourceLocation(AmanCity.MOD_ID, "block/lift_cabin"), LEFT = new ResourceLocation(AmanCity.MOD_ID, "block/lift_cabin_left"), RIGHT = new ResourceLocation(AmanCity.MOD_ID, "block/lift_cabin_right");
    public LiftRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public ResourceLocation getTextureLocation(LiftCar c) { return TextureAtlas.LOCATION_BLOCKS; }
    @Override public void render(LiftCar c, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        int l = LightTexture.pack(Math.max(13, LightTexture.block(light)), LightTexture.sky(light)); float open = Mth.lerp(partial, c.doorO, c.door);
        pose.pushPose(); pose.translate(0, .0625, 0); pose.mulPose(Axis.YP.rotationDegrees(180 - c.facing().toYRot())); pose.translate(-.5, 0, -.5);
        VertexConsumer v = buf.getBuffer(Sheets.cutoutBlockSheet()); draw(CABIN, pose, v, l, 0, 15 / 16f); draw(LEFT, pose, v, l, open * .95f, 0); draw(RIGHT, pose, v, l, -open * .95f, 0); pose.popPose();
    }
    private static void draw(ResourceLocation id, PoseStack pose, VertexConsumer v, int light, float dx, float dy) {
        Minecraft m = Minecraft.getInstance(); BakedModel b = m.getModelManager().getModel(id); pose.pushPose(); pose.translate(dx, dy, 0);
        m.getBlockRenderer().getModelRenderer().renderModel(pose.last(), v, null, b, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY); pose.popPose();
    }
}
