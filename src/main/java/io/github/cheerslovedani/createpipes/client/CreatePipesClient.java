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
        modBus.addListener(PipeCoverModel::onBake);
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
        java.util.List<net.minecraft.world.level.block.Block> pipes = new java.util.ArrayList<>();
        for (PipeType type : PipeType.values())
            if (!type.isKinetic())
                pipes.add(ModBlocks.get(type).get());
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex >= PipeCoverModel.FACADE_TINT) {
                // A facade of grass or leaves takes the colour that block would have here.
                int coded = tintIndex - PipeCoverModel.FACADE_TINT;
                if (level == null || pos == null || coded >= 60
                        || !(level.getBlockEntity(pos) instanceof io.github.cheerslovedani.createpipes.pipe.PipeHost host)
                        || host.covers() == null)
                    return -1;
                var look = host.covers().facade(net.minecraft.core.Direction.from3DDataValue(coded / 10));
                return look == null ? -1 : event.getBlockColors().getColor(look, level, pos, coded % 10);
            }
            return tintIndex == 0 && state.hasProperty(ItemPipeBlock.COLOR)
                    ? state.getValue(ItemPipeBlock.COLOR).getTextureDiffuseColor() : -1;
        }, pipes.toArray(net.minecraft.world.level.block.Block[]::new));
    }

    private static void registerItemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? DyeColor.BLUE.getTextureDiffuseColor() : -1,
                ModBlocks.get(PipeType.LAPIS).get(), ModBlocks.get(PipeType.DAIZULI).get());
    }
}
