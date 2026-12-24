package za.co.neroland.nerotrophies.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;

/**
 * NeroTrophies' own creative tab, registered cross-loader through Neroland Core's {@link RegistrationProvider} over
 * the vanilla {@code CREATIVE_MODE_TAB} registry. Every Nero mod owns its tab; nothing is added to Core's
 * "Neroland" tab, which lists Core's own items only.
 *
 * <p>The icon is the Trophy Book.
 */
public final class ModCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroTrophiesCommon.MOD_ID);

    /** Item suppliers in display order, drained into the tab when it is built. */
    private static final List<Supplier<? extends ItemLike>> CONTENTS = new ArrayList<>();

    // NOTE: vanilla CreativeModeTab.builder takes (Row, column); the no-arg overload and withTabsBefore/After are
    // NeoForge-only extensions, so they are avoided here (common = raw vanilla).
    public static final RegistryEntry<CreativeModeTab> NEROTROPHIES = TABS.register("nerotrophies",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerotrophies"))
                    .icon(() -> {
                        ItemLike icon = resolve(ModItems.TROPHY_BOOK);
                        return icon != null ? new ItemStack(icon) : ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> CONTENTS.forEach(s -> accept(output::accept, s)))
                    .build());

    /** True once this session has logged that some entries are unbound (one line, never one per item). */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    private ModCreativeTab() {
    }

    /**
     * The item behind {@code supplier}, or null when its registry entry is not bound. That happens on a Forge client
     * connected to a server without NeroTrophies: Forge swaps the registries for the server's, so this mod's entries
     * are empty while the creative tabs are still built.
     */
    @Nullable
    private static ItemLike resolve(Supplier<? extends ItemLike> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroTrophiesCommon.LOGGER.warn("[NeroTrophies] Skipping creative-tab entries that are not registered in "
                        + "this session (is the server running without NeroTrophies?)");
            }
            return null;
        }
    }

    /** Adds one entry, or skips it when it is unbound (see {@link #resolve}). */
    private static void accept(Consumer<ItemLike> output, Supplier<? extends ItemLike> entry) {
        ItemLike item = resolve(entry);
        if (item != null) {
            output.accept(item);
        }
    }

    /** Append an item to the NeroTrophies tab. Call during common init, before tabs are built. */
    public static void add(Supplier<? extends ItemLike> item) {
        CONTENTS.add(item);
    }

    /** Forces the tab registration (common init step 3, last). Items queue themselves with {@link #add}. */
    public static void init() {
        NeroTrophiesCommon.LOGGER.debug("[NeroTrophies] creative tab registered ({} item(s))", CONTENTS.size());
    }
}
