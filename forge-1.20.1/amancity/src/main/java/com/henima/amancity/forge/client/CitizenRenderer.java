package com.henima.amancity.forge.client;

import com.henima.amancity.forge.AmanCity;
import com.henima.amancity.forge.Citizen;
import com.henima.amancity.forge.Role;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Citizens use the player model; one skin per job and variant. Soldiers draw their bows when fighting.
 *  With a gun in hand TaCZ poses the arms itself (it hooks HumanoidModel.setupAnim), so nothing here may move them afterwards. */
public class CitizenRenderer extends HumanoidMobRenderer<Citizen, PlayerModel<Citizen>> {
    private static final ResourceLocation[][] TEX = new ResourceLocation[Role.values().length][];
    static {
        for (Role r : Role.values()) {
            TEX[r.ordinal()] = new ResourceLocation[r.variants];
            for (int i = 0; i < r.variants; i++) TEX[r.ordinal()][i] = new ResourceLocation(AmanCity.MOD_ID, "textures/entity/citizen/" + r.id + "_" + i + ".png");
        }
    }
    public CitizenRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }
    @Override public ResourceLocation getTextureLocation(Citizen c) {
        ResourceLocation[] t = TEX[c.role().ordinal()];
        return t[Math.floorMod(c.variant(), t.length)];
    }
    @Override public void render(Citizen c, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean bow = c.getMainHandItem().is(Items.BOW) && c.isAggressive();
        getModel().rightArmPose = bow ? HumanoidModel.ArmPose.BOW_AND_ARROW : c.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        getModel().leftArmPose = HumanoidModel.ArmPose.EMPTY;
        super.render(c, yaw, partial, pose, buffers, light);
    }
}
