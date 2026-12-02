package io.github.cheerslovedani.createpipes;

import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.cheerslovedani.createpipes.compat.CopperPipeArmPoint;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import io.github.cheerslovedani.createpipes.client.CreatePipesClient;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.net.ClientPayloads;
import io.github.cheerslovedani.createpipes.net.GhostSlotPayload;
import io.github.cheerslovedani.createpipes.net.OrderPayload;
import io.github.cheerslovedani.createpipes.net.StockPayload;
import io.github.cheerslovedani.createpipes.registry.ModItems;
import io.github.cheerslovedani.createpipes.net.PipeItemsPayload;
import io.github.cheerslovedani.createpipes.pipe.PipeTicker;
import io.github.cheerslovedani.createpipes.registry.ModBlockEntities;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import io.github.cheerslovedani.createpipes.registry.ModCreativeTab;
import io.github.cheerslovedani.createpipes.registry.ModLang;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** BuildCraft-style item pipes for Create. */
@Mod(CreatePipes.ID)
public final class CreatePipes {
    public static final String ID = "createpipes";

    private static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
            .setTooltipModifierFactory(item -> new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                    .andThen(TooltipModifier.mapNull(KineticStats.create(item))));

    private static final DeferredRegister<ArmInteractionPointType> ARM_POINTS =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, ID);

    public CreatePipes(IEventBus modBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modBus);
        ModCreativeTab.register(modBus);
        ModBlocks.register();
        ModBlockEntities.register();
        ModMenus.register();
        ModItems.register();
        io.github.cheerslovedani.createpipes.registry.ModSounds.register(modBus);
        ARM_POINTS.register("copper_pipe", CopperPipeArmPoint::new);
        ARM_POINTS.register(modBus);
        // The gold pipe became the booster pipe in 0.3.0.
        BuiltInRegistries.BLOCK.addAlias(asResource("gold_pipe"), asResource("booster_pipe"));
        BuiltInRegistries.ITEM.addAlias(asResource("gold_pipe"), asResource("booster_pipe"));
        ModLang.register();

        container.registerConfig(ModConfig.Type.SERVER, PipesConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, PipesConfig.CLIENT_SPEC);
        modBus.addListener((ModConfigEvent.Loading event) -> PipesConfig.onConfigEvent(event));
        modBus.addListener((ModConfigEvent.Reloading event) -> PipesConfig.onConfigEvent(event));

        modBus.addListener(CreatePipes::registerPayloads);
        modBus.addListener(CreatePipes::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(PipeTicker::onLevelTick);
        NeoForge.EVENT_BUS.addListener(PipeTicker::onLevelUnload);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) ->
                {
                    io.github.cheerslovedani.createpipes.logistics.PipeRoutes.clear();
                    io.github.cheerslovedani.createpipes.logistics.TeleportLinks.clear();
                });

        if (FMLEnvironment.dist == Dist.CLIENT)
            CreatePipesClient.init(modBus);
    }

    public static CreateRegistrate registrate() {
        return REGISTRATE;
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(PipeItemsPayload.TYPE, PipeItemsPayload.STREAM_CODEC,
                        (payload, context) -> ClientPayloads.handle(payload, context))
                .playToClient(StockPayload.TYPE, StockPayload.STREAM_CODEC,
                        (payload, context) -> ClientPayloads.handle(payload, context))
                .playToServer(OrderPayload.TYPE, OrderPayload.STREAM_CODEC, OrderPayload::handle)
                .playToServer(GhostSlotPayload.TYPE, GhostSlotPayload.STREAM_CODEC, GhostSlotPayload::handle);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.LOGISTICS_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.TELEPORT_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STRIPES_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.GATE_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.DIAMOND_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.EXTRACTION_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.OBSIDIAN_PIPE.get(),
                (pipe, side) -> pipe.insertionHandler(side));
    }
}
