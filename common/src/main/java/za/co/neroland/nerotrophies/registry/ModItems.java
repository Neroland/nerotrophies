package za.co.neroland.nerotrophies.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;
import za.co.neroland.nerotrophies.block.TrophyBookItem;
import za.co.neroland.nerotrophies.block.TrophyItem;
import za.co.neroland.nerotrophies.season.CrewLook;

/**
 * NeroTrophies' items: one trophy item for every trophy (the {@code nerotrophies:trophy} component says which), the
 * five display-block items and the Trophy Book. Display-block items keep their finish through
 * {@code nerotrophies:finish} (copied by their loot tables).
 */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroTrophiesCommon.MOD_ID);

    /** The one trophy item. Claimed from the Book, never crafted; stacks to one so each copy keeps its token. */
    public static final RegistryEntry<Item> TROPHY = ITEMS.register(TrophyIds.TROPHY,
            key -> new TrophyItem(ModBlocks.TROPHY.get(), PropertiesCompat.item(key).stacksTo(1)
                    .useBlockDescriptionPrefix()));
    public static final RegistryEntry<Item> DISPLAY_PEDESTAL = block(TrophyIds.DISPLAY_PEDESTAL, ModBlocks.DISPLAY_PEDESTAL);
    public static final RegistryEntry<Item> TROPHY_CABINET = block(TrophyIds.TROPHY_CABINET, ModBlocks.TROPHY_CABINET);
    public static final RegistryEntry<Item> WALL_CABINET = block(TrophyIds.WALL_CABINET, ModBlocks.WALL_CABINET);
    public static final RegistryEntry<Item> TROPHY_PLAQUE = block(TrophyIds.TROPHY_PLAQUE, ModBlocks.TROPHY_PLAQUE);
    public static final RegistryEntry<Item> TROPHY_SPOTLIGHT = block(TrophyIds.TROPHY_SPOTLIGHT, ModBlocks.TROPHY_SPOTLIGHT);
    public static final RegistryEntry<Item> TROPHY_BOOK = ITEMS.register(TrophyIds.TROPHY_BOOK,
            key -> new TrophyBookItem(PropertiesCompat.item(key).stacksTo(1)));

    public static final RegistryEntry<Item> SEASON_BOARD = block(TrophyIds.SEASON_BOARD, ModBlocks.SEASON_BOARD);
    public static final RegistryEntry<Item> RECORD_WALL = block(TrophyIds.RECORD_WALL, ModBlocks.RECORD_WALL);

    /**
     * What season awards look like inside a trophy: three medals, and one Crew Cup for each crew colour. They are never
     * handed out or crafted; a player gets the trophy that shows one.
     */
    public static final List<RegistryEntry<Item>> SEASON_MINIATURES = miniatures();

    private ModItems() {
    }

    private static RegistryEntry<Item> block(String id, Supplier<Block> block) {
        return ITEMS.register(id, key -> new BlockItem(block.get(), PropertiesCompat.item(key).useBlockDescriptionPrefix()));
    }

    private static List<RegistryEntry<Item>> miniatures() {
        List<String> ids = new ArrayList<>(List.of(TrophyIds.BRONZE_MEDAL, TrophyIds.SILVER_MEDAL, TrophyIds.GOLD_MEDAL));
        CrewLook.COLOURS.forEach(c -> ids.add(TrophyIds.CREW_CUP + "_" + c.id()));
        List<RegistryEntry<Item>> out = new ArrayList<>();
        for (String id : ids) {
            out.add(ITEMS.register(id, key -> new Item(PropertiesCompat.item(key).stacksTo(1))));
        }
        return List.copyOf(out);
    }

    /** Forces registration and queues the items in NeroTrophies' creative tab (common init step 3). */
    public static void init() {
        // The bare trophy item is not listed: without a stamp it is only a replica.
        ModCreativeTab.add(TROPHY_BOOK::get);
        ModCreativeTab.add(DISPLAY_PEDESTAL::get);
        ModCreativeTab.add(TROPHY_CABINET::get);
        ModCreativeTab.add(WALL_CABINET::get);
        ModCreativeTab.add(TROPHY_PLAQUE::get);
        ModCreativeTab.add(TROPHY_SPOTLIGHT::get);
        ModCreativeTab.add(SEASON_BOARD::get);
        ModCreativeTab.add(RECORD_WALL::get);
    }
}
