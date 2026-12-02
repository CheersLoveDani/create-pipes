package io.github.cheerslovedani.createpipes.registry;

import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.blockentity.BoosterPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.ObsidianPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.PipeBlockEntity;
import io.github.cheerslovedani.createpipes.client.BoosterPipeRenderer;
import io.github.cheerslovedani.createpipes.client.KineticPipeRenderer;
import io.github.cheerslovedani.createpipes.client.ModPartialModels;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    /** Plain pipes. Deliberately no renderer: items are drawn in one pass over the active pipes. */
    public static final BlockEntityEntry<PipeBlockEntity> PIPE = REGISTRATE
            .blockEntity("pipe", PipeBlockEntity::new)
            .validBlocks(plainPipes())
            .register();

    public static final BlockEntityEntry<DiamondPipeBlockEntity> DIAMOND_PIPE = REGISTRATE
            .blockEntity("diamond_pipe", DiamondPipeBlockEntity::new)
            .validBlocks(ModBlocks.get(PipeType.DIAMOND))
            .register();

    public static final BlockEntityEntry<ExtractionPipeBlockEntity> EXTRACTION_PIPE = REGISTRATE
            .blockEntity("extraction_pipe", ExtractionPipeBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual.of(ModPartialModels.COG), false)
            .validBlocks(ModBlocks.get(PipeType.WOODEN), ModBlocks.get(PipeType.EMERALD))
            .renderer(() -> KineticPipeRenderer::new)
            .register();

    public static final BlockEntityEntry<ObsidianPipeBlockEntity> OBSIDIAN_PIPE = REGISTRATE
            .blockEntity("obsidian_pipe", ObsidianPipeBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual.of(ModPartialModels.COG), false)
            .validBlocks(ModBlocks.get(PipeType.OBSIDIAN))
            .renderer(() -> KineticPipeRenderer::new)
            .register();

    public static final BlockEntityEntry<BoosterPipeBlockEntity> BOOSTER_PIPE = REGISTRATE
            .blockEntity("booster_pipe", BoosterPipeBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft, false)
            .validBlocks(ModBlocks.get(PipeType.BOOSTER))
            .renderer(() -> BoosterPipeRenderer::new)
            .register();

    public static final BlockEntityEntry<LogisticsPipeBlockEntity> LOGISTICS_PIPE = REGISTRATE
            .blockEntity("logistics_pipe", LogisticsPipeBlockEntity::new)
            .validBlocks(ModBlocks.get(PipeType.LOGISTICS), ModBlocks.get(PipeType.PROVIDER),
                    ModBlocks.get(PipeType.REQUEST), ModBlocks.get(PipeType.SINK),
                    ModBlocks.get(PipeType.SUPPLIER), ModBlocks.get(PipeType.CRAFTING),
                    ModBlocks.get(PipeType.SATELLITE), ModBlocks.get(PipeType.FIREWALL), ModBlocks.get(PipeType.CHASSIS))
            .register();

    public static final BlockEntityEntry<io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity> TELEPORT_PIPE = REGISTRATE
            .blockEntity("teleport_pipe", io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity::new)
            .validBlocks(ModBlocks.get(PipeType.TELEPORT))
            .register();

    public static final BlockEntityEntry<io.github.cheerslovedani.createpipes.blockentity.StripesPipeBlockEntity> STRIPES_PIPE = REGISTRATE
            .blockEntity("stripes_pipe", io.github.cheerslovedani.createpipes.blockentity.StripesPipeBlockEntity::new)
            .validBlocks(ModBlocks.get(PipeType.STRIPES))
            .register();

    public static final BlockEntityEntry<io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity> GATE_PIPE = REGISTRATE
            .blockEntity("gate_pipe", io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity::new)
            .validBlocks(ModBlocks.get(PipeType.GATE))
            .register();

    private ModBlockEntities() {
    }

    @SuppressWarnings("unchecked")
    private static NonNullSupplier<? extends Block>[] plainPipes() {
        return ModBlocks.PIPES.entrySet().stream()
                .filter(entry -> !entry.getKey().isKinetic() && typeIsPlain(entry.getKey()))
                .map(entry -> (NonNullSupplier<? extends Block>) entry.getValue())
                .toArray(NonNullSupplier[]::new);
    }

    private static boolean typeIsPlain(PipeType type) {
        return switch (type) {
            case DIAMOND, LOGISTICS, PROVIDER, REQUEST, SINK, SUPPLIER, CRAFTING, TELEPORT, SATELLITE, FIREWALL, CHASSIS, STRIPES, GATE -> false;
            default -> true;
        };
    }

    public static BlockEntityType<?> typeFor(PipeType type) {
        return switch (type) {
            case WOODEN, EMERALD -> EXTRACTION_PIPE.get();
            case OBSIDIAN -> OBSIDIAN_PIPE.get();
            case BOOSTER -> BOOSTER_PIPE.get();
            case DIAMOND -> DIAMOND_PIPE.get();
            case TELEPORT -> TELEPORT_PIPE.get();
            case STRIPES -> STRIPES_PIPE.get();
            case GATE -> GATE_PIPE.get();
            case LOGISTICS, PROVIDER, REQUEST, SINK, SUPPLIER, CRAFTING, SATELLITE, FIREWALL, CHASSIS -> LOGISTICS_PIPE.get();
            default -> PIPE.get();
        };
    }

    public static void register() {
        // Loads the class.
    }
}
