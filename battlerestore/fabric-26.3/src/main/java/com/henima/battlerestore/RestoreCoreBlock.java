package com.henima.battlerestore;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 战场复原核心. Explosion-proof; while it runs a zone it cannot be mined either. */
public class RestoreCoreBlock extends Block {
	/** 0 = no zone yet, 1 = guarding a zone, 2 = rebuilding. */
	public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(3, 4, 3, 13, 11, 13), Block.box(5, 11, 5, 11, 16, 11));
	private static final VoxelShape STATION_SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 3, 14), Block.box(7, 3, 7, 9, 12, 9), Block.box(5, 12, 5, 11, 16, 11));
	private static final VoxelShape GUARD_SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 3, 14), Block.box(4, 3, 4, 12, 5, 12), Block.box(6, 5, 6, 10, 11, 10), Block.box(4, 11, 4, 12, 16, 12));
	static final int CORE = 0, STATION = 1, GUARD = 2;
	/** {@link #CORE}: 战场复原核心, {@link #STATION}: 气象站, {@link #GUARD}: 防刷怪装置. */
	private final int kind;

	static BlockBehaviour.Properties coreProperties() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f, 3600000f).sound(SoundType.NETHERITE_BLOCK)
				.lightLevel(s -> 8).noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
	}

	public RestoreCoreBlock(Properties properties, int kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(MODE, 0).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MODE, POWERED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return kind == STATION ? STATION_SHAPE : kind == GUARD ? GUARD_SHAPE : SHAPE;
	}

	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		return state.getValue(MODE) == 0 ? super.getDestroyProgress(state, player, level, pos) : 0;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer p && level instanceof ServerLevel s) {
			if (kind == STATION) Actions.useStation(p, s, pos);
			else if (kind == GUARD) Actions.useGuard(p, s, pos);
			else Actions.useCore(p, s, pos);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean moved) {
		if (kind != CORE || !(level instanceof ServerLevel s)) return;
		boolean on = level.hasNeighborSignal(pos);
		if (on == state.getValue(POWERED)) return;
		level.setBlock(pos, state.setValue(POWERED, on), 2);
		if (on) Actions.coreSignal(s, pos);
	}
}
