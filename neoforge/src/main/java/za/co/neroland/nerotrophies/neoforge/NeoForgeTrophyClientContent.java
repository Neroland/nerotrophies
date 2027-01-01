package za.co.neroland.nerotrophies.neoforge;

import net.neoforged.bus.api.IEventBus;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if >=1.20.4 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerotrophies.client.render.CabinetRenderer;
import za.co.neroland.nerotrophies.client.render.DisplayTints;
import za.co.neroland.nerotrophies.client.render.PedestalRenderer;
import za.co.neroland.nerotrophies.client.render.PlaqueRenderer;
import za.co.neroland.nerotrophies.client.render.SeasonPanelRenderer;
import za.co.neroland.nerotrophies.client.render.TrophyRenderClient;
import za.co.neroland.nerotrophies.client.render.TrophyRenderer;
import za.co.neroland.nerotrophies.client.screen.TrophyCabinetScreen;
import za.co.neroland.nerotrophies.client.screen.TrophyKeys;
import za.co.neroland.nerotrophies.registry.ModBlockEntities;
//? if <1.21.4 {
/*import za.co.neroland.nerotrophies.registry.ModBlocks;
*///?}
import za.co.neroland.nerotrophies.registry.ModMenuTypes;

/**
 * NeoForge client wiring for the blocks and screens: renderers, cabinet screens, tints, the Book key and its tick.
 * Chunk layers come from the models' {@code render_type}. The entry point calls {@link #init} on the client dist.
 */
public final class NeoForgeTrophyClientContent {

    private NeoForgeTrophyClientContent() {
    }

    public static void init(IEventBus modBus) {
        TrophyRenderClient.init();
        //? if >=26.4 {
        // 26.4 keeps block-entity renderers and menu screens in client registries, filled through RegisterEvent.
        modBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
            event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
                renderer(helper, ModBlockEntities.TROPHY.get(), ctx -> new TrophyRenderer());
                renderer(helper, ModBlockEntities.DISPLAY_PEDESTAL.get(), ctx -> new PedestalRenderer());
                renderer(helper, ModBlockEntities.TROPHY_CABINET.get(), ctx -> new CabinetRenderer());
                renderer(helper, ModBlockEntities.WALL_CABINET.get(), ctx -> new CabinetRenderer());
                renderer(helper, ModBlockEntities.TROPHY_PLAQUE.get(), ctx -> new PlaqueRenderer());
                renderer(helper, ModBlockEntities.SEASON_PANEL.get(), ctx -> new SeasonPanelRenderer());
            });
            event.register(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, helper -> {
                screen(helper, ModMenuTypes.TROPHY_CABINET.get(), TrophyCabinetScreen::new);
                screen(helper, ModMenuTypes.WALL_CABINET.get(), TrophyCabinetScreen::new);
            });
            event.register(net.minecraft.client.core.registries.ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE,
                    helper -> helper.register(za.co.neroland.nerotrophies.client.render.TrophyItemProperties.TROPHY_TIER,
                            za.co.neroland.nerotrophies.client.render.TrophyItemProperties.TrophyTierProperty.TYPE));
        });
        //?} else {
        /*modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModBlockEntities.TROPHY.get(), ctx -> new TrophyRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY_PEDESTAL.get(), ctx -> new PedestalRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.TROPHY_CABINET.get(), ctx -> new CabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.WALL_CABINET.get(), ctx -> new CabinetRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.TROPHY_PLAQUE.get(), ctx -> new PlaqueRenderer());
            event.registerBlockEntityRenderer(ModBlockEntities.SEASON_PANEL.get(), ctx -> new SeasonPanelRenderer());
        });
        *///?}
        //? if >=26.4 {
        //?} else if >=1.20.4 {
        /*modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenuTypes.TROPHY_CABINET.get(), TrophyCabinetScreen::new);
            event.register(ModMenuTypes.WALL_CABINET.get(), TrophyCabinetScreen::new);
        });
        *///?} else {
        /*// NeoForge 20.2 / 20.3 have no RegisterMenuScreensEvent: screens go through vanilla MenuScreens in client setup.
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.TROPHY_CABINET.get(), TrophyCabinetScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(ModMenuTypes.WALL_CABINET.get(), TrophyCabinetScreen::new);
        }));
        *///?}
        //? if >=26.1 {
        modBus.addListener((RegisterColorHandlersEvent.BlockTintSources event) ->
                event.register(java.util.List.copyOf(DisplayTints.sources()), DisplayTints.blocks()));
        //?} else {
        /*modBus.addListener((RegisterColorHandlersEvent.Block event) ->
                event.register(DisplayTints.FINISH, DisplayTints.blocks()));
        *///?}
        //? if <1.21.4 {
        /*modBus.addListener((RegisterColorHandlersEvent.Item event) ->
                event.register((stack, tintIndex) -> DisplayTints.itemColour(tintIndex),
                        ModBlocks.DISPLAY_PEDESTAL.get(), ModBlocks.TROPHY_CABINET.get(),
                        ModBlocks.WALL_CABINET.get(), ModBlocks.TROPHY_PLAQUE.get()));
        *///?}
        modBus.addListener((RegisterKeyMappingsEvent event) -> TrophyKeys.all().forEach(event::register));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> TrophyRenderClient.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) TrophyRenderClient.tick();
        });
        *///?}
    }
    //? if >=26.4 {

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void renderer(
            net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> helper,
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
            void screen(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> helper,
                    net.minecraft.world.inventory.MenuType<M> type,
                    net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<M, U> constructor) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), constructor);
    }
    //?}
}
