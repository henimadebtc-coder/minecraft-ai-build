package com.henima.amancity.forge.client;

import com.henima.amancity.forge.AmanCity;
import com.henima.amancity.forge.LiftCar;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AmanCity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(AmanCity.CITIZEN.get(), CitizenRenderer::new);
        e.registerEntityRenderer(AmanCity.LIFT_CAR.get(), LiftRenderer::new);
    }
    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional e) { e.register(LiftRenderer.CABIN); e.register(LiftRenderer.LEFT); e.register(LiftRenderer.RIGHT); }

    /** inside a moving car there is nothing to click on, so any right click brings the floor buttons back */
    @Mod.EventBusSubscriber(modid = AmanCity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Clicks {
        private Clicks() {}
        @SubscribeEvent
        public static void click(InputEvent.InteractionKeyMappingTriggered e) {
            Minecraft m = Minecraft.getInstance();
            if (e.isUseItem() && m.player != null && m.player.getVehicle() instanceof LiftCar c) { LiftScreen.open(c.getId()); e.setCanceled(true); e.setSwingHand(false); }
        }
    }
}
