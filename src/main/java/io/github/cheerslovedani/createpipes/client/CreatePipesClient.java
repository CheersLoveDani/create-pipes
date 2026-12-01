package io.github.cheerslovedani.createpipes.client;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only setup. Called from the mod constructor on physical clients. */
public final class CreatePipesClient {
    private CreatePipesClient() {
    }

    public static void init(IEventBus modBus) {
        ModPartialModels.init();
        modBus.addListener(CreatePipesClient::registerBlockColours);
        modBus.addListener(CreatePipesClient::registerItemColours);
        NeoForge.EVENT_BUS.addListener(PipeItemRenderer::onRenderStage);
    }

    /** Lapis and daizuli pipes show their colour through tinted bands. */
    private static void registerBlockColours(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tintIndex == 0 && state.hasProperty(ItemPipeBlock.COLOR)
                        ? state.getValue(ItemPipeBlock.COLOR).getTextureDiffuseColor()
                        : -1,
                ModBlocks.get(PipeType.LAPIS).get(), ModBlocks.get(PipeType.DAIZULI).get());
    }

    private static void registerItemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? DyeColor.BLUE.getTextureDiffuseColor() : -1,
                ModBlocks.get(PipeType.LAPIS).get(), ModBlocks.get(PipeType.DAIZULI).get());
    }
}
