package za.co.neroland.nerotrophies.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BaseEntityBlock;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

import za.co.neroland.nerotrophies.season.SeasonEngine;

/** The Season Board: shows the running Trophy Season; using it opens the board's screen, where players join. */
public class SeasonBoardBlock extends WallPanelBlock {

    public static final MapCodec<SeasonBoardBlock> CODEC = BlockCodecs.simple(SeasonBoardBlock::new);

    public SeasonBoardBlock(Properties properties) {
        super(properties);
    }

    // No @Override: 26.3 removed Block.codec().
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void used(ServerPlayer player, BlockPos pos) {
        SeasonEngine.open(player, pos);
    }
}
