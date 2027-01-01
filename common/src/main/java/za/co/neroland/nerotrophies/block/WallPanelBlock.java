package za.co.neroland.nerotrophies.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerotrophies.blockentity.SeasonPanelBlockEntity;

/**
 * A flat wall screen for Trophy Seasons (the Season Board and the Record Wall). It stores nothing: its block entity
 * exists only so that the client can draw on it, and what it shows is what the server sends to everybody.
 */
public abstract class WallPanelBlock extends BaseEntityBlock {

    private static final Map<Direction, VoxelShape> SHAPES = Shapes.horizontal(0, 0, 14, 16, 16, 16);

    @SuppressWarnings("this-escape")
    protected WallPanelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaults(this.stateDefinition.any()));
    }

    protected BlockState defaults(BlockState state) {
        return state.setValue(DisplayProps.FACING, Direction.NORTH);
    }

    /** What using the panel does on the server. */
    protected void used(ServerPlayer player, BlockPos pos) {
    }

    /** Server: the panel stands or is gone, so its neighbours may look different. */
    protected void changed(ServerLevel level, BlockPos pos, BlockState state) {
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DisplayProps.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
        return this.defaultBlockState().setValue(DisplayProps.FACING, facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(DisplayProps.FACING, rotation.rotate(state.getValue(DisplayProps.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(DisplayProps.FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(DisplayProps.FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SeasonPanelBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!oldState.is(this) && level instanceof ServerLevel server) {
            this.changed(server, pos, state);
        }
    }

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        this.changed(level, pos, state);
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            this.changed(server, pos, state);
        }
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            this.used(server, pos);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            this.used(server, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}
}
