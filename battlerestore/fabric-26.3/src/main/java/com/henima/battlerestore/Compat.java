package com.henima.battlerestore;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.SegmentableBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Clearable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Everything the shared code needs that differs between Minecraft versions. This is the 26.3 side. */
final class Compat {
	/** Tell clients, but leave the neighbours alone: no popping torches, no falling sand, no spreading water, no drops. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

	private Compat() {
	}

	// ---- worlds and chunks ----

	static String dimensionId(ServerLevel level) {
		return level.dimension().identifier().toString();
	}

	static ResourceKey<Level> dimensionKey(String id) {
		return ResourceKey.create(Registries.DIMENSION, Identifier.parse(id));
	}

	static int minY(ServerLevel level) {
		return level.getMinY();
	}

	static int maxY(ServerLevel level) {
		return level.getMaxY();
	}

	static void keepLoaded(ServerLevel level, int cx, int cz) {
		level.getChunkSource().addTicketWithRadius(Content.TICKET, new ChunkPos(cx, cz), 0);
	}

	static boolean entitiesLoaded(ServerLevel level, int cx, int cz) {
		return level.areEntitiesLoaded(ChunkPos.pack(cx, cz));
	}

	// ---- blocks ----

	static String stateToString(BlockState state) {
		return BlockStateParser.serialize(state);
	}

	/** Null when the block no longer exists. */
	static BlockState parseState(MinecraftServer server, String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (CommandSyntaxException e) {
			ZoneManager.LOG.warn("remembered block '{}' does not exist any more; those places are left alone", text);
			return null;
		}
	}

	static void place(ServerLevel level, LevelChunk chunk, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, QUIET);
	}

	static CompoundTag saveBlockEntity(ServerLevel level, BlockEntity be) {
		return be.saveWithoutMetadata(level.registryAccess());
	}

	static void loadBlockEntity(ServerLevel level, BlockEntity be, CompoundTag data, boolean contents) {
		if (!contents) {
			data = data.copy();
			data.remove("LootTable");
		}
		be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
		if (!contents && be instanceof Clearable c) c.clearContent();
	}

	// ---- weather ----

	static final boolean LEAF_LITTER = true;

	static boolean isSeasonalCover(BlockState s) {
		return s.getBlock() instanceof SnowLayerBlock || s.getBlock() instanceof LeafLitterBlock;
	}

	static boolean isWarm(ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).value().warmEnoughToRain(pos, level.getSeaLevel());
	}

	/** Lays (+1) or takes away (-1) one piece of fallen leaves. */
	static void leafLitter(ServerLevel level, BlockPos pos, int delta, RandomSource random) {
		BlockState at = level.getBlockState(pos);
		if (at.getBlock() instanceof LeafLitterBlock) {
			int n = at.getValue(SegmentableBlock.AMOUNT) + delta;
			if (delta > 0 && (n > SegmentableBlock.MAX_SEGMENT || random.nextInt(3) > 0)) return;
			level.setBlock(pos, n < SegmentableBlock.MIN_SEGMENT ? Blocks.AIR.defaultBlockState() : at.setValue(SegmentableBlock.AMOUNT, n), 3);
		} else if (delta > 0 && at.isAir()) {
			BlockState litter = Blocks.LEAF_LITTER.defaultBlockState().setValue(LeafLitterBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
			if (litter.canSurvive(level, pos)) level.setBlock(pos, litter, 3);
		}
	}

	static void lightning(ServerLevel level, double x, double y, double z) {
		if (!(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("lightning_bolt")).create(level, EntitySpawnReason.EVENT) instanceof LightningBolt bolt)) return;
		bolt.snapTo(x, y, z);
		bolt.setVisualOnly(true);
		level.addFreshEntity(bolt);
	}

	static void sendWeather(ServerPlayer p, byte[] data) {
		if (ServerPlayNetworking.canSend(p, WeatherPayload.TYPE)) ServerPlayNetworking.send(p, new WeatherPayload(data));
	}

	// ---- entities ----

	static boolean isDecoration(Entity e) {
		return e instanceof HangingEntity || e instanceof ArmorStand || e instanceof Display;
	}

	static boolean isInTheWay(Entity e) {
		return e.isAlive() && !e.isSpectator() && !isDecoration(e) && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb)
				&& !(e instanceof Projectile) && !(e instanceof FallingBlockEntity);
	}

	static Entity entity(ServerLevel level, UUID id) {
		return level.getEntity(id);
	}

	static CompoundTag saveEntity(Entity e) {
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, e.registryAccess());
		return e.save(out) ? out.buildResult() : null;
	}

	static void spawnEntity(ServerLevel level, CompoundTag data, UUID id, boolean contents) {
		if (!contents) {
			data = data.copy();
			data.remove("Item");
			data.remove("equipment");
		}
		Entity e = EntityType.loadEntityRecursive(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data), level, EntitySpawnReason.LOAD, x -> x);
		if (e == null) return;
		e.setUUID(id);
		level.addFreshEntity(e);
	}

	// ---- players ----

	static ServerLevel levelOf(ServerPlayer p) {
		return p.level();
	}

	static boolean isOperator(ServerPlayer p) {
		return p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	static void overlay(ServerPlayer p, Component text) {
		p.sendOverlayMessage(text);
	}

	static void particle(ServerPlayer p, SimpleParticleType type, double x, double y, double z) {
		p.level().sendParticles(p, type, true, false, x, y, z, 1, 0, 0, 0, 0);
	}

	static MutableComponent runCommand(MutableComponent text, String command) {
		return text.withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand(command)));
	}

	// ---- the menu ----

	static Item item(String name) {
		return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name));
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
				stack.set(DataComponents.CUSTOM_NAME, buttons[i].name());
				if (!buttons[i].lines().isEmpty()) stack.set(DataComponents.LORE, new ItemLore(buttons[i].lines()));
				if (buttons[i].glowing()) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				getContainer().setItem(i, stack);
			}
		}

		@Override
		public void clicked(int slot, int button, ContainerInput input, Player player) {
			if (input == ContainerInput.PICKUP && menu.isValid()) {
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
