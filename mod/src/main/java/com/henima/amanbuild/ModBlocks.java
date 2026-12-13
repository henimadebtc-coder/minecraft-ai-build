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
		return p.noOcclusion().isViewBlocking((s, l, pos) -> false).isSuffocating((s, l, pos) -> false);
	}

	// 竖纹黑混凝土 — solid exterior cladding
	public static final Block FLUTED_BLACK_CONCRETE = register("fluted_black_concrete", Block::new, concrete());
	// 竖格栅玻璃·黑混凝土 — vertical fins with tinted glass behind
	public static final Block BLACK_CONCRETE_SLATS = register("black_concrete_slats", SlatGlazingBlock::new, glazed(concrete()));
	// 竖纹桧木墙板 — interior panelling
	public static final Block FLUTED_HINOKI = register("fluted_hinoki", Block::new, hinoki());
	// 竖格栅玻璃·桧木
	public static final Block HINOKI_SLATS = register("hinoki_slats", SlatGlazingBlock::new, glazed(hinoki()));
	// 纯黑木门 / 桧木门 — two blocks tall, behave like vanilla doors
	public static final Block BLACK_DOOR = register("black_door", p -> new DoorBlock(BlockSetType.DARK_OAK, p), hinoki().mapColor(MapColor.COLOR_BLACK).noOcclusion());
	public static final Block HINOKI_DOOR = register("hinoki_door", p -> new DoorBlock(BlockSetType.OAK, p), hinoki().noOcclusion());
	// 梅花挂轴 — hanging scroll
	public static final Block SCROLL_PLUM = register("scroll_plum", ScrollBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.3f).sound(SoundType.WOOL).noCollision().noOcclusion());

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
