package za.co.neroland.nerotrophies.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

/**
 * The Record Wall: one tile shows one record of the hall of records. Tiles that touch and face the same way join into
 * one wall and share the records out among themselves, from the top left.
 */
public class RecordWallBlock extends WallPanelBlock {

    /** The most tiles looked at to each side of a tile: a wall of up to 17 by 17 counts as one. */
    public static final int REACH = 8;

    public static final MapCodec<RecordWallBlock> CODEC = BlockCodecs.simple(RecordWallBlock::new);

    public RecordWallBlock(Properties properties) {
        super(properties);
    }

    // No @Override: 26.3 removed Block.codec().
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return super.defaults(state).setValue(DisplayProps.LEFT, false).setValue(DisplayProps.RIGHT, false)
                .setValue(DisplayProps.UP, false).setValue(DisplayProps.DOWN, false)
                .setValue(DisplayProps.SAMPLE, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DisplayProps.LEFT, DisplayProps.RIGHT, DisplayProps.UP, DisplayProps.DOWN,
                DisplayProps.SAMPLE);
    }

    @Override
    protected void changed(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(DisplayProps.FACING);
        join(level, pos, facing);
        join(level, pos.above(), facing);
        join(level, pos.below(), facing);
        join(level, pos.relative(left(facing)), facing);
        join(level, pos.relative(left(facing).getOpposite()), facing);
    }

    private static void join(ServerLevel level, BlockPos pos, Direction facing) {
        if (!level.isLoaded(pos) || !tile(level, pos, facing)) {
            return;
        }
        BlockState now = level.getBlockState(pos);
        BlockState next = joined(level, pos, now);
        if (next != now) {
            level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        }
    }

    /** {@code state} with its four joins as its neighbours stand. */
    public static BlockState joined(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(DisplayProps.FACING);
        Direction left = left(facing);
        return state.setValue(DisplayProps.UP, tile(level, pos.above(), facing))
                .setValue(DisplayProps.DOWN, tile(level, pos.below(), facing))
                .setValue(DisplayProps.LEFT, tile(level, pos.relative(left), facing))
                .setValue(DisplayProps.RIGHT, tile(level, pos.relative(left.getOpposite()), facing));
    }

    /** The side on the left of somebody who looks at a tile that faces {@code facing}. */
    private static Direction left(Direction facing) {
        return facing.getClockWise();
    }

    private static boolean tile(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof RecordWallBlock && state.getValue(DisplayProps.FACING) == facing;
    }

    /** Which record a tile shows: its place in its wall, counted in rows from the top left. */
    public static int place(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(DisplayProps.FACING);
        Direction left = left(facing);
        int toLeft = run(level, pos, facing, left);
        int toRight = run(level, pos, facing, left.getOpposite());
        int up = run(level, pos, facing, Direction.UP);
        return up * (toLeft + 1 + toRight) + toLeft;
    }

    private static int run(BlockGetter level, BlockPos pos, Direction facing, Direction to) {
        int n = 0;
        while (n < REACH && tile(level, pos.relative(to, n + 1), facing)) {
            n++;
        }
        return n;
    }
}
