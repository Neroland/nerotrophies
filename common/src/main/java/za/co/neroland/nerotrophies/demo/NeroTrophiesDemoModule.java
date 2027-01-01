package za.co.neroland.nerotrophies.demo;

//? if >=26.3 {
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;
import za.co.neroland.nerolandcore.palette.PaletteRegistry;
import za.co.neroland.nerolandcore.trophy.TrophyTier;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;
import za.co.neroland.nerotrophies.block.DisplayProps;
import za.co.neroland.nerotrophies.block.Trims;
import za.co.neroland.nerotrophies.blockentity.CabinetBlockEntity;
import za.co.neroland.nerotrophies.blockentity.DisplayBlockEntity;
import za.co.neroland.nerotrophies.blockentity.DisplayContents;
import za.co.neroland.nerotrophies.component.TrophyStamp;
import za.co.neroland.nerotrophies.registry.ModBlocks;
import za.co.neroland.nerotrophies.registry.ModItems;
import za.co.neroland.nerotrophies.season.Medal;
import za.co.neroland.nerotrophies.season.SeasonAwards;

// NeroTrophies' plot in Neroland Core's demo world: four small displays on both sides of a path. Every trophy here is
// a display copy with a reserved token (the nameless one, or the unstamped replica), so its plate shows the plain
// ornament: no name is stored, looked up or shown, nothing is awarded and no player's record is read or written.
public final class NeroTrophiesDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(47, 25);
    private static final int GUIDE_LINES = 5;
    // The path runs along the middle; both rows face it.
    private static final int NORTH_WALL = 5;
    private static final int SOUTH_WALL = 19;
    private static final int WEST_STOP = 3;
    private static final int EAST_STOP = 18;
    private static final int SEASON_STOP = 33;
    private static final int STOP_WIDTH = 11;
    private static final int SIGN_Y = 6;

    // Trophies that exist with only Neroland Core installed.
    private static final List<String> TROPHIES = List.of("minecraft/hellwalker", "minecraft/withering_heights",
            "minecraft/dragonslayer", "minecraft/beaconator", "minecraft/seen_it_all",
            "minecraft/how_did_we_get_here", "nerolandcore/colonist", "nerolandcore/deep_space_pioneer",
            "nerolandcore/escape_velocity", "nerolandcore/spark_of_industry", "nerolandcore/tidy_engineer",
            "nerotrophies/curator", "nerotrophies/on_display");
    private static final List<Item> KEEPSAKES = List.of(Items.NETHER_STAR, Items.ELYTRA, Items.DRAGON_HEAD,
            Items.TOTEM_OF_UNDYING, Items.TRIDENT, Items.HEART_OF_THE_SEA);

    private NeroTrophiesDemoModule() {
    }

    // Registers the exhibit with Core. Never lets a failure reach the rest of the mod's setup.
    public static void register() {
        try {
            DemoRegistry.register(new NeroTrophiesDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroTrophiesCommon.LOGGER.warn("[NeroTrophies] demo module not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroTrophiesCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerotrophies.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroTrophiesCommon.MOD_ID, "textures/item/trophy_gold.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return java.util.stream.IntStream.rangeClosed(1, GUIDE_LINES)
                .<Component>mapToObj(line -> Component.translatable("demo.nerotrophies.guide." + line)).toList();
    }

    @Override
    public void build(DemoBuildContext ctx) {
        tiers(ctx);
        cabinets(ctx);
        wall(ctx);
        colours(ctx);
        season(ctx);
        awards(ctx);
    }

    // One trophy of each tier, turning on a pedestal under a spotlight.
    private static void tiers(DemoBuildContext ctx) {
        room(ctx, WEST_STOP, NORTH_WALL, Direction.SOUTH);
        String[] trophies = {"minecraft/hellwalker", "minecraft/dragonslayer", "minecraft/beaconator",
            "minecraft/how_did_we_get_here"};
        String[] names = {"bronze", "silver", "gold", "nero"};
        for (int i = 0; i < trophies.length; i++) {
            int x = WEST_STOP + 1 + 3 * i;
            pedestal(ctx, ctx.at(x, 1, NORTH_WALL + 2), Direction.SOUTH, Optional.empty(), nameless(trophies[i]));
            spotlight(ctx, ctx.at(x, 4, NORTH_WALL + 1), Direction.SOUTH);
            ctx.label(ctx.at(x, 3, NORTH_WALL + 2), Component.translatable("nerotrophies.tier." + names[i]));
        }
        sign(ctx, "tiers", WEST_STOP + STOP_WIDTH / 2, NORTH_WALL + 1);
    }

    // Three pairs of joined floor cabinets, each pair with its own trim. The last one holds ordinary items.
    private static void cabinets(DemoBuildContext ctx) {
        room(ctx, EAST_STOP, NORTH_WALL, Direction.SOUTH);
        String[] trims = {"laurel_gold", "orbital_plasma", "prism"};
        int next = 0;
        for (int pair = 0; pair < trims.length; pair++) {
            CabinetBlockEntity last = null;
            for (int i = 0; i < 2; i++) {
                BlockPos pos = ctx.at(EAST_STOP + 4 * pair + i, 1, NORTH_WALL + 1);
                last = cabinet(ctx, ModBlocks.TROPHY_CABINET.get(), pos, Direction.SOUTH, trims[pair]);
                boolean keepsakes = pair == trims.length - 1 && i == 1;
                for (int slot = 0; last != null && slot < last.size(); slot++) {
                    last.setItem(slot, keepsakes ? new ItemStack(KEEPSAKES.get(slot % KEEPSAKES.size()))
                            : nameless(TROPHIES.get(next++ % TROPHIES.size())));
                }
            }
            if (last != null) {
                last.trimPool(trims[pair]);
            }
        }
        for (int x = 1; x < STOP_WIDTH; x += 4) {
            spotlight(ctx, ctx.at(EAST_STOP + x, 4, NORTH_WALL + 1), Direction.SOUTH);
        }
        sign(ctx, "cabinets", EAST_STOP + STOP_WIDTH / 2, NORTH_WALL + 1);
    }

    // A genuine trophy and a replica side by side, as a block and as a plaque, then three joined wall cabinets.
    private static void wall(DemoBuildContext ctx) {
        room(ctx, WEST_STOP, SOUTH_WALL, Direction.NORTH);
        ItemStack genuine = nameless("minecraft/beaconator");
        ItemStack replica = DisplayContents.stack(new TrophyStamp(trophy("minecraft/beaconator"),
                TrophyStamp.UNSTAMPED));
        int x = WEST_STOP + 9;
        compare(ctx, x, genuine, false);
        compare(ctx, x - 3, replica, true);
        for (int i = 0; i < 3; i++) {
            CabinetBlockEntity cabinet = cabinet(ctx, ModBlocks.WALL_CABINET.get(),
                    ctx.at(WEST_STOP + 1 + i, 2, SOUTH_WALL - 1), Direction.NORTH, "wild_teal");
            for (int slot = 0; cabinet != null && slot < cabinet.size(); slot++) {
                cabinet.setItem(slot, nameless(TROPHIES.get(6 + 2 * i + slot)));
            }
            if (cabinet != null && i == 2) {
                cabinet.trimPool("wild_teal");
            }
        }
        spotlight(ctx, ctx.at(WEST_STOP + 2, 4, SOUTH_WALL - 1), Direction.NORTH);
        sign(ctx, "wall", WEST_STOP + STOP_WIDTH / 2, SOUTH_WALL - 1);
    }

    private static void compare(DemoBuildContext ctx, int x, ItemStack stack, boolean replica) {
        BlockPos block = ctx.at(x, 1, SOUTH_WALL - 2);
        ctx.set(block, ModBlocks.TROPHY.get().defaultBlockState().setValue(DisplayProps.FACING, Direction.NORTH)
                .setValue(DisplayProps.TIER, TrophyTier.GOLD).setValue(DisplayProps.REPLICA, replica));
        fill(ctx, block, stack.copy());
        BlockPos plaque = ctx.at(x, 2, SOUTH_WALL - 1);
        ctx.set(plaque, ModBlocks.TROPHY_PLAQUE.get().defaultBlockState()
                .setValue(DisplayProps.FACING, Direction.NORTH));
        fill(ctx, plaque, stack.copy());
        ctx.label(ctx.at(x, 4, SOUTH_WALL - 1), Component.translatable(replica ? "tooltip.nerotrophies.replica"
                : "tooltip.nerotrophies.genuine"));
    }

    // Pedestals in six finishes, each holding an ordinary item: a pedestal takes anything, not only trophies.
    private static void colours(DemoBuildContext ctx) {
        room(ctx, EAST_STOP, SOUTH_WALL, Direction.NORTH);
        String[] finishes = {"accent/red", "accent/blue", "nero_alloy", "starsteel", "void_crystal", "plasma_glass"};
        for (int i = 0; i < finishes.length; i++) {
            Optional<Identifier> finish = Optional.of(Identifier.fromNamespaceAndPath("neroland", finishes[i]))
                    .filter(PaletteRegistry::contains);
            ItemStack item = i == 0 ? new ItemStack(ModItems.TROPHY_BOOK.get())
                    : new ItemStack(KEEPSAKES.get(i % KEEPSAKES.size()));
            // Two staggered rows, so every pedestal is in view from the path.
            pedestal(ctx, ctx.at(EAST_STOP + 2 * i, 1, SOUTH_WALL - 2 - i % 2), Direction.NORTH, finish, item);
        }
        for (int x = 1; x < STOP_WIDTH; x += 4) {
            spotlight(ctx, ctx.at(EAST_STOP + x, 4, SOUTH_WALL - 1), Direction.NORTH);
        }
        sign(ctx, "colours", EAST_STOP + STOP_WIDTH / 2, SOUTH_WALL - 1);
    }

    // The Season Board and a joined Record Wall. In this world both show made-up numbers, never a visitor's.
    private static void season(DemoBuildContext ctx) {
        room(ctx, SEASON_STOP, NORTH_WALL, Direction.SOUTH);
        ctx.set(ctx.at(SEASON_STOP + 2, 2, NORTH_WALL + 1), ModBlocks.SEASON_BOARD.get().defaultBlockState()
                .setValue(DisplayProps.FACING, Direction.SOUTH));
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 2; y++) {
                // Seen from the path, left is west here.
                ctx.set(ctx.at(SEASON_STOP + 5 + x, 2 + y, NORTH_WALL + 1), ModBlocks.RECORD_WALL.get()
                        .defaultBlockState().setValue(DisplayProps.FACING, Direction.SOUTH)
                        .setValue(DisplayProps.SAMPLE, true)
                        .setValue(DisplayProps.LEFT, x > 0).setValue(DisplayProps.RIGHT, x < 3)
                        .setValue(DisplayProps.UP, y == 0).setValue(DisplayProps.DOWN, y == 1));
            }
        }
        spotlight(ctx, ctx.at(SEASON_STOP + 2, 4, NORTH_WALL + 1), Direction.SOUTH);
        sign(ctx, "season", SEASON_STOP + STOP_WIDTH / 2, NORTH_WALL + 1);
    }

    // The three season medals and a Crew Cup, all nameless copies.
    private static void awards(DemoBuildContext ctx) {
        room(ctx, SEASON_STOP, SOUTH_WALL, Direction.NORTH);
        List<Identifier> awards = List.of(SeasonAwards.cupId(3, "teal", "comets"),
                SeasonAwards.medalId(3, Medal.GOLD), SeasonAwards.medalId(3, Medal.SILVER),
                SeasonAwards.medalId(3, Medal.BRONZE));
        for (int i = 0; i < awards.size(); i++) {
            int x = SEASON_STOP + 1 + 3 * i;
            pedestal(ctx, ctx.at(x, 1, SOUTH_WALL - 2), Direction.NORTH, Optional.empty(),
                    DisplayContents.stack(new TrophyStamp(awards.get(i), TrophyStamp.GALLERY_BLANK_TOKEN)));
            spotlight(ctx, ctx.at(x, 4, SOUTH_WALL - 1), Direction.NORTH);
        }
        sign(ctx, "awards", SEASON_STOP + STOP_WIDTH / 2, SOUTH_WALL - 1);
    }

    // A stop's floor and its back wall; the floor runs from the wall towards the path.
    private static void room(DemoBuildContext ctx, int x0, int wallZ, Direction facing) {
        BlockState edge = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int x = -1; x <= STOP_WIDTH; x++) {
            for (int step = 0; step <= 4; step++) {
                boolean border = x == -1 || x == STOP_WIDTH || step == 4;
                ctx.set(ctx.at(x0 + x, 0, wallZ + facing.getStepZ() * step), border ? edge : floor);
            }
            for (int y = 1; y <= 4; y++) {
                ctx.set(ctx.at(x0 + x, y, wallZ), y == 4 || x == -1 || x == STOP_WIDTH ? floor
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            }
        }
    }

    private static Identifier trophy(String path) {
        return Identifier.fromNamespaceAndPath(NeroTrophiesCommon.MOD_ID, path);
    }

    // A genuine-looking display copy whose plate shows the plain ornament: it belongs to nobody.
    private static ItemStack nameless(String path) {
        return DisplayContents.stack(new TrophyStamp(trophy(path), TrophyStamp.GALLERY_BLANK_TOKEN));
    }

    private static void fill(DemoBuildContext ctx, BlockPos pos, ItemStack stack) {
        if (ctx.level().getBlockEntity(pos) instanceof DisplayBlockEntity display) {
            display.setItem(0, stack);
        }
    }

    private static void pedestal(DemoBuildContext ctx, BlockPos pos, Direction facing, Optional<Identifier> finish,
            ItemStack stack) {
        ctx.set(pos, ModBlocks.DISPLAY_PEDESTAL.get().defaultBlockState().setValue(DisplayProps.FACING, facing));
        if (ctx.level().getBlockEntity(pos) instanceof DisplayBlockEntity display) {
            display.setFinish(finish);
        }
        fill(ctx, pos, stack);
    }

    private static CabinetBlockEntity cabinet(DemoBuildContext ctx, Block block, BlockPos pos, Direction facing,
            String trim) {
        ctx.set(pos, block.defaultBlockState().setValue(DisplayProps.FACING, facing)
                .setValue(DisplayProps.TRIM, Trims.byId(trim).style()));
        return ctx.level().getBlockEntity(pos) instanceof CabinetBlockEntity cabinet ? cabinet : null;
    }

    private static void spotlight(DemoBuildContext ctx, BlockPos pos, Direction facing) {
        ctx.set(pos, ModBlocks.TROPHY_SPOTLIGHT.get().defaultBlockState().setValue(DisplayProps.SPOT_FACING, facing));
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int z) {
        ctx.guide(ctx.at(x, SIGN_Y, z), List.of(Component.translatable("demo.nerotrophies." + stop + ".title"),
                Component.translatable("demo.nerotrophies." + stop + ".try")));
    }
}
//?}
