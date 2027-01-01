package za.co.neroland.nerotrophies.registry;

import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;
import za.co.neroland.nerotrophies.block.DisplayPedestalBlock;
import za.co.neroland.nerotrophies.block.DisplayProps;
import za.co.neroland.nerotrophies.block.RecordWallBlock;
import za.co.neroland.nerotrophies.block.SeasonBoardBlock;
import za.co.neroland.nerotrophies.block.TrophyBlock;
import za.co.neroland.nerotrophies.block.TrophyCabinetBlock;
import za.co.neroland.nerotrophies.block.TrophyPlaqueBlock;
import za.co.neroland.nerotrophies.block.TrophySpotlightBlock;
import za.co.neroland.nerotrophies.block.WallCabinetBlock;

/**
 * NeroTrophies' blocks: the trophy, the Display Pedestal, the Trophy and
 * Wall Cabinets, the Trophy Plaque, the Trophy Spotlight, and for Trophy Seasons the Season Board and the Record Wall. The four tintable ones emit their finish's light
 * ({@link DisplayProps#GLOW}); the spotlight emits 14.
 */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroTrophiesCommon.MOD_ID);

    public static final RegistryEntry<Block> TROPHY = BLOCKS.register(TrophyIds.TROPHY,
            //? if >=26.4 {
            key -> new TrophyBlock(PropertiesCompat.block(key).strength(0.8F).sound(BlockSoundSets.METAL).noOcclusion()));
            //?} else {
            /*key -> new TrophyBlock(PropertiesCompat.block(key).strength(0.8F).sound(SoundType.METAL).noOcclusion()));
            *///?}
    public static final RegistryEntry<Block> DISPLAY_PEDESTAL = display(TrophyIds.DISPLAY_PEDESTAL,
            DisplayPedestalBlock::new);
    public static final RegistryEntry<Block> TROPHY_CABINET = display(TrophyIds.TROPHY_CABINET,
            TrophyCabinetBlock::new);
    public static final RegistryEntry<Block> WALL_CABINET = display(TrophyIds.WALL_CABINET, WallCabinetBlock::new);
    public static final RegistryEntry<Block> TROPHY_PLAQUE = display(TrophyIds.TROPHY_PLAQUE, TrophyPlaqueBlock::new);
    public static final RegistryEntry<Block> TROPHY_SPOTLIGHT = BLOCKS.register(TrophyIds.TROPHY_SPOTLIGHT,
            //? if >=26.4 {
            key -> new TrophySpotlightBlock(PropertiesCompat.block(key).strength(0.8F).sound(BlockSoundSets.METAL)
            //?} else {
            /*key -> new TrophySpotlightBlock(PropertiesCompat.block(key).strength(0.8F).sound(SoundType.METAL)
            *///?}
                    .noOcclusion().lightLevel(state -> 14)));

    public static final RegistryEntry<Block> SEASON_BOARD = display(TrophyIds.SEASON_BOARD, SeasonBoardBlock::new);
    public static final RegistryEntry<Block> RECORD_WALL = display(TrophyIds.RECORD_WALL, RecordWallBlock::new);

    private ModBlocks() {
    }

    private static RegistryEntry<Block> display(String id, Function<BlockBehaviour.Properties, Block> factory) {
        return BLOCKS.register(id, key -> factory.apply(PropertiesCompat.block(key).strength(1.5F)
                //? if >=26.4 {
                .sound(BlockSoundSets.METAL).noOcclusion().lightLevel(ModBlocks::glow)));
                //?} else {
                /*.sound(SoundType.METAL).noOcclusion().lightLevel(ModBlocks::glow)));
                *///?}
    }

    private static int glow(BlockState state) {
        return state.hasProperty(DisplayProps.GLOW) ? state.getValue(DisplayProps.GLOW) : 0;
    }

    /** Classload-forcing no-op (common init step 3). */
    public static void init() {
    }
}
