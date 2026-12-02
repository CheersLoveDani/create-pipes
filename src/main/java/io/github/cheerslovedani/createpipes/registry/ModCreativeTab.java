package io.github.cheerslovedani.createpipes.registry;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreatePipes.ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("pipes",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.createpipes"))
                    // After Create's own tabs.
                    .withTabsBefore(ResourceLocation.fromNamespaceAndPath("create", "palettes"))
                    .icon(() -> ModBlocks.get(PipeType.WOODEN).asStack())
                    .displayItems((parameters, output) -> {
                        for (PipeType type : PipeType.values()) {
                            output.accept(ModBlocks.get(type).asStack());
                            for (ExtractionTier tier : ModBlocks.tiers(type))
                                if (tier != ExtractionTier.BASIC)
                                    output.accept(ModBlocks.item(type, tier));
                        }
                        output.accept(ModItems.WIRELESS_REQUESTER.asStack());
                        output.accept(ModItems.PIPE_PLUG.asStack());
                        output.accept(ModItems.PIPE_FACADE.asStack());
                        for (var module : ModItems.MODULES.values())
                            output.accept(module.asStack());
                    })
                    .build());

    private ModCreativeTab() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
