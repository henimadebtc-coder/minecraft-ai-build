package com.henima.amancity.forge;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 安缦都市 — cities, villages and their people. The generator is in com.henima.amancity.core; this class hooks it
 *  into Forge: the world-gen feature (added to every overworld biome by data/amancity/forge/biome_modifier/city.json),
 *  the citizen NPC, the ban on monster spawns inside cities and villages, and the /amancity command. */
@Mod(AmanCity.MOD_ID)
public class AmanCity {
    public static final String MOD_ID = "amancity";
    static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, MOD_ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CITY = FEATURES.register("city", () -> new CityFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<EntityType<Citizen>> CITIZEN = ENTITIES.register("citizen",
            () -> EntityType.Builder.<Citizen>of(Citizen::new, MobCategory.CREATURE).sized(0.6f, 1.8f).clientTrackingRange(10).build("amancity:citizen"));

    public AmanCity() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        FEATURES.register(bus);
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CITIZEN.get(), Citizen.attributes().build()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> CityCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener(AmanCity::onFinalizeSpawn);
        if (System.getProperty("amancity.selftest") != null) SelfTest.install();
    }

    /** no monsters spawn on their own inside a city or village */
    static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (!(e.getEntity() instanceof Enemy)) return;
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION && t != MobSpawnType.PATROL && t != MobSpawnType.EVENT && t != MobSpawnType.REINFORCEMENT) return;
        ServerLevel level = e.getLevel().getLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        if (Plans.get(level, level.getChunkSource().getGenerator()).protectedAt((int) Math.floor(e.getX()), (int) Math.floor(e.getZ()))) e.setSpawnCancelled(true);
    }
}
