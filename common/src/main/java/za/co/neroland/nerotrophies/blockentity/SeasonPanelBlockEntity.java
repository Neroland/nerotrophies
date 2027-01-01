package za.co.neroland.nerotrophies.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrophies.registry.ModBlockEntities;

/** The Season Board's and the Record Wall's block entity: nothing but a place to draw at. It saves nothing. */
public class SeasonPanelBlockEntity extends BlockEntity {

    public SeasonPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEASON_PANEL.get(), pos, state);
    }
}
