package io.github.cheerslovedani.createpipes.client;

import java.util.List;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeTicker;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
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
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                net.createmod.ponder.foundation.PonderIndex.addPlugin(
                        new io.github.cheerslovedani.createpipes.ponder.PipesPonderPlugin()));
        NeoForge.EVENT_BUS.addListener(PipeItemRenderer::onRenderStage);
        NeoForge.EVENT_BUS.addListener(CreatePipesClient::addDebugText);
        if (!net.neoforged.fml.loading.FMLEnvironment.production)
            NeoForge.EVENT_BUS.addListener(DevShots::onMessage);
    }

    /** F3 screen: how many pipes are currently carrying items near the player, and how many stacks. */
    private static void addDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.getDebugOverlay().showDebugScreen())
            return;
        int stacks = 0;
        List<PipeTransport> active = PipeTicker.active(minecraft.level);
        for (PipeTransport transport : active)
            stacks += transport.items().size();
        event.getLeft().add("Create Pipes: " + active.size() + " active pipes, " + stacks + " stacks");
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
