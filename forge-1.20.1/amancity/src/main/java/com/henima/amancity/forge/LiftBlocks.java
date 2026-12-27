package com.henima.amancity.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The fixed parts of a lift: a 2 x 2 shaft with guide rails on its back wall, sliding doors at every landing and a call
 *  panel beside them. `facing` is the side the landings are on. The car itself is {@link LiftCar}. */
final class LiftBlocks {
    private LiftBlocks() {}
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty RAIL = BooleanProperty.create("rail"), OPEN = BlockStateProperties.OPEN, LIT = BlockStateProperties.LIT, GROUND = BooleanProperty.create("ground");
    static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;

    abstract static class Facing extends Block {
        Facing(BlockBehaviour.Properties p) { super(p); }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    }
    private static VoxelShape slab(Direction toward, double a, double b, double lo, double hi, double y0, double y1) {      // between a and b pixels from the side `toward`
        return switch (toward) {
            case NORTH -> Block.box(lo, y0, a, hi, y1, b);
            case SOUTH -> Block.box(lo, y0, 16 - b, hi, y1, 16 - a);
            case WEST -> Block.box(a, y0, lo, b, y1, hi);
            default -> Block.box(16 - b, y0, lo, 16 - a, y1, hi);
        };
    }

    /** the inside of the shaft: nothing to bump into; whoever falls in sinks slowly and unhurt */
    static final class Shaft extends Facing {
        Shaft(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(RAIL, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, RAIL); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override public float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1f; }
        @Override public void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
            if (e instanceof LiftCar || e.isPassenger()) return;
            e.resetFallDistance(); if (e.getDeltaMovement().y < -0.22) e.setDeltaMovement(e.getDeltaMovement().x, -0.22, e.getDeltaMovement().z);
        }
    }

    /** one leaf of a landing door; opens only together with the other three blocks, when the car is there */
    static final class Door extends Facing {
        Door(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(HINGE, DoorHingeSide.LEFT).setValue(OPEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HALF, HINGE, OPEN); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : slab(s.getValue(FACING).getOpposite(), 1, 4, 0, 16, 0, 16); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (l.isClientSide) return InteractionResult.SUCCESS;
            BlockPos left = left(s, p), base = left.relative(s.getValue(FACING).getOpposite());
            LiftCar car = LiftCar.find(l, base);
            if (car != null && car.holds(who)) { car.panel(who); return InteractionResult.CONSUME; }
            if (LiftCar.inShaft(l, who.blockPosition())) set(l, left, s.getValue(FACING), true);          // somebody climbed in without a car: let them out
            else LiftCar.call(l, base, left.getY());
            return InteractionResult.CONSUME;
        }
        /** lower block of the leaf on the left (seen from the landing) */
        static BlockPos left(BlockState s, BlockPos p) {
            if (s.getValue(HALF) == DoubleBlockHalf.UPPER) p = p.below();
            return s.getValue(HINGE) == DoorHingeSide.RIGHT ? p.relative(s.getValue(FACING).getClockWise()) : p;
        }
        static void set(Level l, BlockPos left, Direction f, boolean open) {
            boolean changed = false;
            for (int i = 0; i < 4; i++) {
                BlockPos q = (i % 2 == 0 ? left : left.relative(f.getCounterClockWise())).above(i / 2); BlockState s = l.getBlockState(q);
                if (s.getBlock() instanceof Door && s.getValue(OPEN) != open) { l.setBlock(q, s.setValue(OPEN, open), 3); changed = true; }
            }
            if (changed) l.playSound(null, left, open ? net.minecraft.sounds.SoundEvents.PISTON_EXTEND : net.minecraft.sounds.SoundEvents.PISTON_CONTRACT, net.minecraft.sounds.SoundSource.BLOCKS, 0.18f, 1.7f);
            if (open) l.scheduleTick(left, AmanCity.LIFT_DOOR.get(), 50);
        }
        /** an open door without a car behind it closes again (the car is not saved with the world) */
        @Override public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (!s.getValue(OPEN) || s.getValue(HALF) != DoubleBlockHalf.LOWER) return;
            BlockPos left = left(s, p); Direction f = s.getValue(FACING); LiftCar car = LiftCar.find(l, left.relative(f.getOpposite()));
            if (car != null && car.openAt(left.getY()) || !l.getEntitiesOfClass(LivingEntity.class, new AABB(left, left.relative(f.getCounterClockWise()).offset(1, 2, 1)).minmax(new AABB(left))).isEmpty()) l.scheduleTick(p, this, 40);
            else set(l, left, f, false);
        }
    }

    /** the button beside the doors; ground = the entrance floor, from which floors are counted */
    static final class Call extends Facing {
        Call(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(GROUND, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT, GROUND); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return slab(s.getValue(FACING).getOpposite(), 0, 1, 5, 11, 1, 13); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (l.isClientSide) return InteractionResult.SUCCESS;
            l.playSound(null, p, net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 1.3f);
            LiftCar.call(l, base(s, p), p.getY() - 1);
            return InteractionResult.CONSUME;
        }
        static BlockPos base(BlockState s, BlockPos p) { Direction f = s.getValue(FACING); return p.below().relative(f.getOpposite(), 2).relative(f.getCounterClockWise()); }
        /** position of the panel that belongs to a landing */
        static BlockPos at(BlockPos base, Direction f, int y) { return new BlockPos(base.getX(), y + 1, base.getZ()).relative(f, 2).relative(f.getClockWise()); }
    }
    static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(3f, 6f).sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false); }
}
