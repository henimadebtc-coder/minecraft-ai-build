package com.henima.amanbuild;

import com.henima.amanbuild.block.ScrollBlock;
import com.henima.amanbuild.block.SlatGlazingBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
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

/**
 * All blocks of the mod. To add a material: register it here, then add its entry to
 * tools/gen_assets.py (models, textures, names) and run the script.
 */
public final class ModBlocks {
	private static final List<Item> TAB_ITEMS = new ArrayList<>();

	private static BlockBehaviour.Properties concrete() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.8f).sound(SoundType.STONE).requiresCorrectToolForDrops();
	}

	private static BlockBehaviour.Properties hinoki() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD);
	}

	private static BlockBehaviour.Properties glazed(BlockBehaviour.Properties p) {
		return p.noOcclusion();
	}

	// 竖纹黑混凝土 — solid exterior cladding
	public static final Block FLUTED_BLACK_CONCRETE = register("fluted_black_concrete", Block::new, concrete());
	// 竖格栅玻璃·黑混凝土 — vertical fins with tinted glass behind
	public static final Block BLACK_CONCRETE_SLATS = register("black_concrete_slats", SlatGlazingBlock::new, glazed(concrete()));
	// 竖纹桧木墙板 — interior panelling
	public static final Block FLUTED_HINOKI = register("fluted_hinoki", Block::new, hinoki());
	// 竖格栅桧木墙 — solid hinoki backing with deep fins on the facing side
	public static final Block HINOKI_SLATS = register("hinoki_slats", SlatGlazingBlock::new, hinoki());
	// 纯黑木门 / 桧木门 — two blocks tall, behave like vanilla doors
	public static final Block BLACK_DOOR = register("black_door", p -> new DoorBlock(BlockSetType.DARK_OAK, p), hinoki().mapColor(MapColor.COLOR_BLACK).noOcclusion());
	public static final Block HINOKI_DOOR = register("hinoki_door", p -> new DoorBlock(BlockSetType.OAK, p), hinoki().noOcclusion());
	// 梅花挂轴 — hanging scroll
	public static final Block SCROLL_PLUM = register("scroll_plum", ScrollBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.3f).sound(SoundType.WOOL).noCollision().noOcclusion());

	// 茶色格栅木墙 — solid wall with shallow tea-brown slats on the facing side
	public static final Block TEA_SLAT_WALL = register("tea_slat_wall", SlatGlazingBlock::new, hinoki().mapColor(MapColor.COLOR_BROWN));
	// 嵌入式灯龛·桧木 — hinoki wall block with a glowing recessed lamp on its facing side
	public static final Block HINOKI_LAMP_NICHE = register("hinoki_lamp_niche", SlatGlazingBlock::new, hinoki().lightLevel(s -> 13));

	// 米色石材墙砖 — bright stone for showers and bathrooms
	public static final Block BEIGE_STONE_TILE = register("beige_stone_tile", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5f).sound(SoundType.STONE).requiresCorrectToolForDrops());
	// 桧木格栅天花
	public static final Block HINOKI_SLAT_CEILING = register("hinoki_slat_ceiling", Block::new, hinoki());
	// 桧木灯槽天花 — slatted hinoki ceiling with a glowing cove strip along its facing edge
	public static final Block COVE_LIGHT = register("cove_light", SlatGlazingBlock::new, hinoki().lightLevel(s -> 15));

	// ---- 后室 Level 0 (Backrooms) ----
	// 后室黄墙纸
	public static final Block BACKROOMS_WALLPAPER = register("backrooms_wallpaper", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.0f).sound(SoundType.WOOL));
	// 后室潮湿地毯
	public static final Block BACKROOMS_CARPET = register("backrooms_carpet", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).strength(0.8f).sound(SoundType.WOOL));
	// 吸音天花板
	public static final Block CEILING_TILE = register("ceiling_tile", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.STONE));
	// 整块顶灯
	public static final Block CEILING_LIGHT_PANEL = register("ceiling_light_panel", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.6f).sound(SoundType.GLASS).lightLevel(s -> 15));

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, AmanBuild.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, AmanBuild.id(name));
		Item.Properties itemProps = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
		Item item = block instanceof DoorBlock ? new DoubleHighBlockItem(block, itemProps) : new BlockItem(block, itemProps);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		TAB_ITEMS.add(item);
		return block;
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, AmanBuild.id("main"),
				CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
						.title(Component.translatable("itemGroup.amanbuild.main"))
						.icon(() -> new ItemStack(BLACK_CONCRETE_SLATS))
						.displayItems((params, output) -> TAB_ITEMS.forEach(output::accept))
						.build());
	}

	private ModBlocks() {
	}
}
