package com.example.elkmod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

// Click the top of a block to stand it on the floor, or the side of a block to hang it on a wall.
public class ElkTrophyBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty WALL = BooleanProperty.create("wall");

    public ElkTrophyBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WALL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WALL);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ElkTrophyBlockEntity(pos, state); }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isHorizontal()) {
            return defaultBlockState().setValue(WALL, true).setValue(FACING, face);
        }
        if (face == Direction.UP) {
            return defaultBlockState().setValue(WALL, false).setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        return null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(WALL)) {
            Direction f = state.getValue(FACING);
            BlockPos behind = pos.relative(f.getOpposite());
            return level.getBlockState(behind).isFaceSturdy(level, behind, f);
        }
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    // What you can click on: the whole mount, including the head and the lower part of the rack.
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!state.getValue(WALL)) return Block.box(2, 0, 2, 14, 16, 14);
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(2, 0, 5, 14, 16, 16);   // the wall is behind the block (south)
            case SOUTH -> Block.box(2, 0, 0, 14, 16, 11);
            case EAST -> Block.box(0, 0, 2, 11, 16, 14);
            default -> Block.box(5, 0, 2, 16, 16, 14);
        };
    }

    // What you bump into: only the plinth (floor mount) or the backing plaque (wall mount), so you
    // can walk past the head and antlers without getting stuck on them.
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!state.getValue(WALL)) return Block.box(2, 0, 2, 14, 3, 14);
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(3, 1, 14, 13, 15, 16);
            case SOUTH -> Block.box(3, 1, 0, 13, 15, 2);
            case EAST -> Block.box(0, 1, 3, 2, 15, 13);
            default -> Block.box(14, 1, 3, 16, 15, 13);
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        level.sendBlockUpdated(pos, state, state, 3);   // sync the antlers to the client
    }
}
