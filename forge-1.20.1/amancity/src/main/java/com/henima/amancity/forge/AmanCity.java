package com.henima.amancity.forge;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 安缦都市 — cities and villages in the overworld. The generator is in com.henima.amancity.core;
 *  this class only hooks it into Forge: one world-gen feature (added to every overworld biome by
 *  data/amancity/forge/biome_modifier/city.json) and the /amancity command. */
@Mod(AmanCity.MOD_ID)
public class AmanCity {
    public static final String MOD_ID = "amancity";
    static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, MOD_ID);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CITY = FEATURES.register("city", () -> new CityFeature(NoneFeatureConfiguration.CODEC));

    public AmanCity() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        FEATURES.register(bus);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> CityCommand.register(e.getDispatcher()));
    }
}
