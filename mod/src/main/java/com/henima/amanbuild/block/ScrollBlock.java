package com.henima.amanbuild.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A hanging scroll that sits flat against the wall it is placed on (two blocks tall visually). */
public class ScrollBlock extends HorizontalDirectionalBlock {
	public static final MapCodec<ScrollBlock> CODEC = simpleCodec(ScrollBlock::new);
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.NORTH, Block.box(4, 1, 0, 12, 16, 1),
			Direction.SOUTH, Block.box(4, 1, 15, 12, 16, 16),
			Direction.WEST, Block.box(0, 1, 4, 1, 16, 12),
			Direction.EAST, Block.box(15, 1, 4, 16, 16, 12));

	public ScrollBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** FACING = the side of the block the scroll hangs on (the wall the player clicked). */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction face = ctx.getClickedFace();
		Direction wall = face.getAxis().isHorizontal() ? face.getOpposite() : ctx.getHorizontalDirection();
		return defaultBlockState().setValue(FACING, wall);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPES.get(state.getValue(FACING));
	}
}
