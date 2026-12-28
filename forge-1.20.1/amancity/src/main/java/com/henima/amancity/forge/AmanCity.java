package com.henima.amancity.forge;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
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
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<Block> ELEVATOR = BLOCKS.register("elevator",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> 9)));
    public static final RegistryObject<Item> ELEVATOR_ITEM = ITEMS.register("elevator", () -> new BlockItem(ELEVATOR.get(), new Item.Properties()));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CITY = FEATURES.register("city", () -> new CityFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> METROPOLIS = FEATURES.register("metropolis", () -> new MetropolisFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<EntityType<Citizen>> CITIZEN = ENTITIES.register("citizen",
            () -> EntityType.Builder.<Citizen>of(Citizen::new, MobCategory.CREATURE).sized(0.6f, 1.8f).clientTrackingRange(10).build("amancity:citizen"));

    public static final RegistryObject<Block> LIFT_SHAFT = BLOCKS.register("lift_shaft", () -> new LiftBlocks.Shaft(LiftBlocks.metal().noCollission())),
            LIFT_DOOR = BLOCKS.register("lift_door", () -> new LiftBlocks.Door(LiftBlocks.metal())),
            LIFT_CALL = BLOCKS.register("lift_call", () -> new LiftBlocks.Call(LiftBlocks.metal().noCollission().lightLevel(s -> s.getValue(LiftBlocks.LIT) ? 7 : 3)));
    public static final RegistryObject<EntityType<LiftCar>> LIFT_CAR = ENTITIES.register("lift_car",
            () -> EntityType.Builder.<LiftCar>of(LiftCar::new, MobCategory.MISC).sized(1.9f, 0.0625f).clientTrackingRange(8).updateInterval(1).setShouldReceiveVelocityUpdates(false).noSave().noSummon().fireImmune().build("amancity:lift_car"));

    static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS = DeferredRegister.create(net.minecraft.core.registries.Registries.CHUNK_GENERATOR, MOD_ID);
    static { GENERATORS.register("megacity", () -> MegaGenerator.CODEC); }

    public AmanCity() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        FEATURES.register(bus);
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        GENERATORS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(ELEVATOR_ITEM.get()); });
        MinecraftForge.EVENT_BUS.addListener(Elevator::onJump);
        MinecraftForge.EVENT_BUS.addListener(Elevator::onTick);
        MinecraftForge.EVENT_BUS.addListener(LiftCar::onMount);
        MinecraftForge.EVENT_BUS.addListener(LiftCar::onLogin);
        MinecraftForge.EVENT_BUS.addListener(LiftCar::onLogout);
        Net.init();
        CityLife.init();
        Megas.init();
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CITIZEN.get(), Citizen.attributes().build()));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> CityCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener(AmanCity::onFinalizeSpawn);
        Guns.init();
        if (System.getProperty("amancity.selftest") != null) SelfTest.install();
    }

    /** no monsters spawn on their own inside a city or village */
    static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (!(e.getEntity() instanceof Enemy)) return;
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION && t != MobSpawnType.PATROL && t != MobSpawnType.EVENT && t != MobSpawnType.REINFORCEMENT) return;
        ServerLevel level = e.getLevel().getLevel();
        if (Megas.is(level)) { e.setSpawnCancelled(true); return; }
        if (level.dimension() != Level.OVERWORLD) return;
        if (Plans.get(level, level.getChunkSource().getGenerator()).protectedAt((int) Math.floor(e.getX()), (int) Math.floor(e.getZ()))) e.setSpawnCancelled(true);
    }
}
