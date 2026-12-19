package com.henima.battlerestore;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.SnowLayerBlock;

/** Everything the shared code needs that differs between Minecraft versions. This is the 1.20.1 Forge side. */
final class Compat {
	/** Tell clients, but leave the neighbours alone: no popping torches, no drops. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	private Compat() {
	}

	// ---- worlds and chunks ----

	static String dimensionId(ServerLevel level) {
		return level.dimension().location().toString();
	}

	static ResourceKey<Level> dimensionKey(String id) {
		return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(id));
	}

	static int minY(ServerLevel level) {
		return level.getMinBuildHeight();
	}

	static int maxY(ServerLevel level) {
		return level.getMaxBuildHeight() - 1;
	}

	static void keepLoaded(ServerLevel level, int cx, int cz) {
		ChunkPos pos = new ChunkPos(cx, cz);
		level.getChunkSource().addRegionTicket(Content.TICKET, pos, 0, pos);
	}

	static boolean entitiesLoaded(ServerLevel level, int cx, int cz) {
		return level.areEntitiesLoaded(ChunkPos.asLong(cx, cz));
	}

	// ---- blocks ----

	static String stateToString(BlockState state) {
		return BlockStateParser.serialize(state);
	}

	/** Null when the block no longer exists. */
	static BlockState parseState(MinecraftServer server, String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
		} catch (CommandSyntaxException e) {
			ZoneManager.LOG.warn("remembered block '{}' does not exist any more; those places are left alone", text);
			return null;
		}
	}

	static void place(ServerLevel level, LevelChunk chunk, BlockPos pos, BlockState state) {
		// While Forge is "capturing", a chunk changes blocks without running their placement logic, so sand does
		// not start to fall and water does not start to spread before the wall next to it is back.
		boolean before = level.captureBlockSnapshots;
		int captured = level.capturedBlockSnapshots.size();
		level.captureBlockSnapshots = true;
		BlockState old;
		try {
			old = chunk.setBlockState(pos, state, false);
		} finally {
			level.captureBlockSnapshots = before;
		}
		// Removing redstone can change blocks around it; those changes were captured too and still have to be announced.
		List<BlockSnapshot> others = level.capturedBlockSnapshots.subList(captured, level.capturedBlockSnapshots.size());
		List<BlockSnapshot> sideEffects = List.copyOf(others);
		others.clear();
		if (old != null) level.markAndNotifyBlock(pos, chunk, old, state, QUIET, 0);
		for (BlockSnapshot s : sideEffects)
			level.markAndNotifyBlock(s.getPos(), level.getChunkAt(s.getPos()), s.getReplacedBlock(), level.getBlockState(s.getPos()), QUIET, 0);
	}

	static CompoundTag saveBlockEntity(ServerLevel level, BlockEntity be) {
		return be.saveWithoutMetadata();
	}

	static void loadBlockEntity(ServerLevel level, BlockEntity be, CompoundTag data, boolean contents) {
		if (!contents) {
			data = data.copy();
			data.remove("LootTable");
		}
		be.load(data);
		if (!contents && be instanceof Clearable c) c.clearContent();
	}

	// ---- weather ----

	static final boolean LEAF_LITTER = false;

	static boolean isSeasonalCover(BlockState s) {
		return s.getBlock() instanceof SnowLayerBlock;
	}

	static boolean isWarm(ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).value().warmEnoughToRain(pos);
	}

	/** 1.20.1 has no fallen-leaves block; leaves only fall as particles. */
	static void leafLitter(ServerLevel level, BlockPos pos, int delta, RandomSource random) {
	}

	static void lightning(ServerLevel level, double x, double y, double z) {
		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
		if (bolt == null) return;
		bolt.moveTo(x, y, z);
		bolt.setVisualOnly(true);
		level.addFreshEntity(bolt);
	}

	static void sendWeather(ServerPlayer p, byte[] data) {
		Content.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Content.WeatherMessage(data));
	}

	// ---- entities ----

	static boolean isDecoration(Entity e) {
		return e instanceof HangingEntity && !(e instanceof LeashFenceKnotEntity) || e instanceof ArmorStand || e instanceof Display;
	}

	static boolean isInTheWay(Entity e) {
		return e.isAlive() && !e.isSpectator() && !isDecoration(e) && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb)
				&& !(e instanceof Projectile) && !(e instanceof FallingBlockEntity);
	}

	static Entity entity(ServerLevel level, UUID id) {
		return level.getEntity(id);
	}

	static CompoundTag saveEntity(Entity e) {
		CompoundTag out = new CompoundTag();
		return e.save(out) ? out : null;
	}

	static void spawnEntity(ServerLevel level, CompoundTag data, UUID id, boolean contents) {
		if (!contents) {
			data = data.copy();
			data.remove("Item");
			data.remove("ArmorItems");
			data.remove("HandItems");
		}
		Entity e = EntityType.loadEntityRecursive(data, level, x -> x);
		if (e == null) return;
		e.setUUID(id);
		level.addFreshEntity(e);
	}

	// ---- players ----

	static ServerLevel levelOf(ServerPlayer p) {
		return p.serverLevel();
	}

	static boolean isOperator(ServerPlayer p) {
		return p.hasPermissions(2);
	}

	static void overlay(ServerPlayer p, Component text) {
		p.displayClientMessage(text, true);
	}

	static void particle(ServerPlayer p, SimpleParticleType type, double x, double y, double z) {
		p.serverLevel().sendParticles(p, type, true, x, y, z, 1, 0, 0, 0, 0);
	}

	static MutableComponent runCommand(MutableComponent text, String command) {
		return text.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
	}

	// ---- the menu ----

	static Item item(String name) {
		return BuiltInRegistries.ITEM.get(new ResourceLocation(name));
	}

	static void openMenu(ServerPlayer p, ButtonMenu menu) {
		p.openMenu(new SimpleMenuProvider((id, inventory, player) -> new Screen(id, inventory, menu), menu.menuTitle()));
	}

	private static final class Screen extends ChestMenu {
		private final ButtonMenu menu;
		private int age;

		Screen(int id, Inventory inventory, ButtonMenu menu) {
			super(MenuType.GENERIC_9x3, id, inventory, new SimpleContainer(ButtonMenu.SIZE), 3);
			this.menu = menu;
			refresh();
		}

		private void refresh() {
			ButtonMenu.Button[] buttons = menu.buttons();
			for (int i = 0; i < ButtonMenu.SIZE; i++) {
				ItemStack stack = new ItemStack(buttons[i].icon());
				stack.setHoverName(buttons[i].name());
				ListTag lore = new ListTag();
				for (Component line : buttons[i].lines()) lore.add(StringTag.valueOf(Component.Serializer.toJson(line)));
				stack.getOrCreateTagElement("display").put("Lore", lore);
				stack.getOrCreateTag().putInt("HideFlags", 127);
				if (buttons[i].glowing()) {
					ListTag glint = new ListTag(); // one empty entry: shimmers, but has no text
					glint.add(new CompoundTag());
					stack.getOrCreateTag().put("Enchantments", glint);
				}
				getContainer().setItem(i, stack);
			}
		}

		@Override
		public void clicked(int slot, int button, ClickType input, Player player) {
			if (input == ClickType.PICKUP && menu.isValid()) {
				menu.click(slot, button == 1);
				refresh();
			}
			sendAllDataToRemote();
		}

		@Override
		public void broadcastChanges() {
			if (++age % 20 == 0 && menu.isValid()) refresh();
			super.broadcastChanges();
		}

		@Override
		public ItemStack quickMoveStack(Player player, int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public boolean stillValid(Player player) {
			return menu.isValid();
		}
	}
}
