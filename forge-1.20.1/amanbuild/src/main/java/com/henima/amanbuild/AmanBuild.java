package com.henima.amanbuild;

import com.henima.amanbuild.block.ScrollBlock;
import com.henima.amanbuild.block.SlatGlazingBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 安缦建材 (Forge 1.20.1) — the same blocks and textures as the 26.3 Fabric version. */
@Mod(AmanBuild.MOD_ID)
public class AmanBuild {
    public static final String MOD_ID = "amanbuild";
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    static final List<RegistryObject<Item>> TAB_ITEMS = new ArrayList<>();

    static BlockBehaviour.Properties concrete() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.8f).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }
    static BlockBehaviour.Properties hinoki() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD);
    }
    static RegistryObject<Block> block(String name, Function<BlockBehaviour.Properties, Block> factory, Supplier<BlockBehaviour.Properties> props) {
        RegistryObject<Block> b = BLOCKS.register(name, () -> factory.apply(props.get()));
        TAB_ITEMS.add(ITEMS.register(name, () -> b.get() instanceof DoorBlock ? new DoubleHighBlockItem(b.get(), new Item.Properties()) : new BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    public static final RegistryObject<Block> FLUTED_BLACK_CONCRETE = block("fluted_black_concrete", Block::new, AmanBuild::concrete);
    public static final RegistryObject<Block> BLACK_CONCRETE_SLATS = block("black_concrete_slats", SlatGlazingBlock::new, () -> concrete().noOcclusion());
    public static final RegistryObject<Block> FLUTED_HINOKI = block("fluted_hinoki", Block::new, AmanBuild::hinoki);
    public static final RegistryObject<Block> HINOKI_SLATS = block("hinoki_slats", SlatGlazingBlock::new, AmanBuild::hinoki);
    public static final RegistryObject<Block> BLACK_DOOR = block("black_door", p -> new DoorBlock(p, BlockSetType.DARK_OAK), () -> hinoki().mapColor(MapColor.COLOR_BLACK).noOcclusion());
    public static final RegistryObject<Block> HINOKI_DOOR = block("hinoki_door", p -> new DoorBlock(p, BlockSetType.OAK), () -> hinoki().noOcclusion());
    public static final RegistryObject<Block> SCROLL_PLUM = block("scroll_plum", ScrollBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.3f).sound(SoundType.WOOL).noCollission().noOcclusion());
    public static final RegistryObject<Block> TEA_SLAT_WALL = block("tea_slat_wall", SlatGlazingBlock::new, () -> hinoki().mapColor(MapColor.COLOR_BROWN));
    public static final RegistryObject<Block> HINOKI_LAMP_NICHE = block("hinoki_lamp_niche", SlatGlazingBlock::new, () -> hinoki().lightLevel(s -> 13));
    public static final RegistryObject<Block> BEIGE_STONE_TILE = block("beige_stone_tile", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5f).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final RegistryObject<Block> HINOKI_SLAT_CEILING = block("hinoki_slat_ceiling", Block::new, AmanBuild::hinoki);
    public static final RegistryObject<Block> COVE_LIGHT = block("cove_light", SlatGlazingBlock::new, () -> hinoki().lightLevel(s -> 15));
    public static final RegistryObject<Block> BACKROOMS_WALLPAPER = block("backrooms_wallpaper", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.0f).sound(SoundType.WOOL));
    public static final RegistryObject<Block> BACKROOMS_CARPET = block("backrooms_carpet", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).strength(0.8f).sound(SoundType.WOOL));
    public static final RegistryObject<Block> CEILING_TILE = block("ceiling_tile", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.STONE));
    public static final RegistryObject<Block> CEILING_LIGHT_PANEL = block("ceiling_light_panel", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.6f).sound(SoundType.GLASS).lightLevel(s -> 15));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.amanbuild.main"))
            .icon(() -> new ItemStack(BLACK_CONCRETE_SLATS.get()))
            .displayItems((params, output) -> TAB_ITEMS.forEach(i -> output.accept(i.get())))
            .build());

    public AmanBuild() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
