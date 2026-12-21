package com.henima.battlerestore;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The block, the items and the creative tab. */
final class Content {
	static final String MOD_ID = "battlerestore";

	private static final ResourceKey<Block> CORE_KEY = ResourceKey.create(Registries.BLOCK, id("restore_core"));
	private static final ResourceKey<Item> CORE_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("restore_core"));
	private static final ResourceKey<Item> MARKER_KEY = ResourceKey.create(Registries.ITEM, id("zone_marker"));

	private static final Block CORE = Registry.register(BuiltInRegistries.BLOCK, CORE_KEY, new RestoreCoreBlock(RestoreCoreBlock.coreProperties().setId(CORE_KEY), RestoreCoreBlock.CORE));
	private static final Item CORE_ITEM = Registry.register(BuiltInRegistries.ITEM, CORE_ITEM_KEY, new BlockItem(CORE, new Item.Properties().setId(CORE_ITEM_KEY).useBlockDescriptionPrefix()));
	private static final ResourceKey<Block> STATION_KEY = ResourceKey.create(Registries.BLOCK, id("weather_station"));
	private static final ResourceKey<Item> STATION_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("weather_station"));
	private static final Block STATION = Registry.register(BuiltInRegistries.BLOCK, STATION_KEY, new RestoreCoreBlock(RestoreCoreBlock.coreProperties().setId(STATION_KEY), RestoreCoreBlock.STATION));
	private static final Item STATION_ITEM = Registry.register(BuiltInRegistries.ITEM, STATION_ITEM_KEY, new BlockItem(STATION, new Item.Properties().setId(STATION_ITEM_KEY).useBlockDescriptionPrefix()));
	private static final ResourceKey<Block> GUARD_KEY = ResourceKey.create(Registries.BLOCK, id("spawn_guard"));
	private static final ResourceKey<Item> GUARD_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("spawn_guard"));
	private static final Block GUARD = Registry.register(BuiltInRegistries.BLOCK, GUARD_KEY, new RestoreCoreBlock(RestoreCoreBlock.coreProperties().setId(GUARD_KEY), RestoreCoreBlock.GUARD));
	private static final Item GUARD_ITEM = Registry.register(BuiltInRegistries.ITEM, GUARD_ITEM_KEY, new BlockItem(GUARD, new Item.Properties().setId(GUARD_ITEM_KEY).useBlockDescriptionPrefix()));
	private static final Item MARKER = Registry.register(BuiltInRegistries.ITEM, MARKER_KEY, new MarkerItem(new Item.Properties().setId(MARKER_KEY).stacksTo(1)));

	/** Keeps a chunk loaded for ten seconds, without saving that to the world. */
	static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, id("repair"), new TicketType(200L, TicketType.FLAG_LOADING));

	private Content() {
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	static Block core() {
		return CORE;
	}

	static Block station() {
		return STATION;
	}

	static Block guard() {
		return GUARD;
	}

	static Item marker() {
		return MARKER;
	}

	static void init() {
		PayloadTypeRegistry.clientboundPlay().register(WeatherPayload.TYPE, WeatherPayload.CODEC);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
				.title(Component.translatable("itemGroup.battlerestore.main"))
				.icon(() -> new ItemStack(CORE_ITEM))
				.displayItems((params, output) -> {
					output.accept(CORE_ITEM);
					output.accept(STATION_ITEM);
					output.accept(GUARD_ITEM);
					output.accept(MARKER);
				})
				.build());
	}
}
