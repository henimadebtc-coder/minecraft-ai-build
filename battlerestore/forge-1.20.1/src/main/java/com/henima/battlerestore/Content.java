package com.henima.battlerestore;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The block, the items and the creative tab. */
final class Content {
	static final String MOD_ID = "battlerestore";

	private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
	private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

	private static final RegistryObject<Block> CORE = BLOCKS.register("restore_core", () -> new RestoreCoreBlock(RestoreCoreBlock.coreProperties(), RestoreCoreBlock.CORE));
	private static final RegistryObject<Block> STATION = BLOCKS.register("weather_station", () -> new RestoreCoreBlock(RestoreCoreBlock.coreProperties(), RestoreCoreBlock.STATION));
	private static final RegistryObject<Item> STATION_ITEM = ITEMS.register("weather_station", () -> new BlockItem(STATION.get(), new Item.Properties()));
	private static final RegistryObject<Block> GUARD = BLOCKS.register("spawn_guard", () -> new RestoreCoreBlock(RestoreCoreBlock.coreProperties(), RestoreCoreBlock.GUARD));
	private static final RegistryObject<Item> GUARD_ITEM = ITEMS.register("spawn_guard", () -> new BlockItem(GUARD.get(), new Item.Properties()));
	private static final RegistryObject<Item> CORE_ITEM = ITEMS.register("restore_core", () -> new BlockItem(CORE.get(), new Item.Properties()));
	private static final RegistryObject<Item> MARKER = ITEMS.register("zone_marker", () -> new MarkerItem(new Item.Properties().stacksTo(1)));

	/** Keeps a chunk loaded for ten seconds, without saving that to the world. */
	static final TicketType<ChunkPos> TICKET = TicketType.create("battlerestore:repair", (a, b) -> Long.compare(a.toLong(), b.toLong()), 200);

	private Content() {
	}

	static Block core() {
		return CORE.get();
	}

	static Block station() {
		return STATION.get();
	}

	static Block guard() {
		return GUARD.get();
	}

	/** Carries the weather zones to the clients. */
	static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(MOD_ID, "main"), () -> "1", "1"::equals, "1"::equals);

	record WeatherMessage(byte[] data) {
		static WeatherMessage read(FriendlyByteBuf buf) {
			return new WeatherMessage(buf.readByteArray());
		}

		void write(FriendlyByteBuf buf) {
			buf.writeByteArray(data);
		}

		void handle(Supplier<NetworkEvent.Context> context) {
			context.get().enqueueWork(() -> WeatherView.receive(data));
			context.get().setPacketHandled(true);
		}
	}

	static Item marker() {
		return MARKER.get();
	}

	static void init(IEventBus bus) {
		TABS.register("main", () -> CreativeModeTab.builder()
				.title(Component.translatable("itemGroup.battlerestore.main"))
				.icon(() -> new ItemStack(CORE_ITEM.get()))
				.displayItems((params, output) -> {
					output.accept(CORE_ITEM.get());
					output.accept(STATION_ITEM.get());
					output.accept(GUARD_ITEM.get());
					output.accept(MARKER.get());
				})
				.build());
		CHANNEL.registerMessage(0, WeatherMessage.class, WeatherMessage::write, WeatherMessage::read, WeatherMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
		BLOCKS.register(bus);
		ITEMS.register(bus);
		TABS.register(bus);
	}
}
