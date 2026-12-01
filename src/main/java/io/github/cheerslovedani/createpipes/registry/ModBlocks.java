package io.github.cheerslovedani.createpipes.registry;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.DaizuliPipeBlock;
import io.github.cheerslovedani.createpipes.block.IronPipeBlock;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.KineticPipeBlock;
import io.github.cheerslovedani.createpipes.block.LapisPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.datagen.PipeModels;
import io.github.cheerslovedani.createpipes.datagen.PipeRecipes;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    public static final Map<PipeType, BlockEntry<ItemPipeBlock>> PIPES = new EnumMap<>(PipeType.class);

    static {
        for (PipeType type : PipeType.values())
            PIPES.put(type, pipe(type));
    }

    private ModBlocks() {
    }

    public static BlockEntry<ItemPipeBlock> get(PipeType type) {
        return PIPES.get(type);
    }

    private static BlockEntry<ItemPipeBlock> pipe(PipeType type) {
        NonNullFunction<BlockBehaviour.Properties, ItemPipeBlock> factory = switch (type) {
            case WOODEN, EMERALD, OBSIDIAN -> p -> new KineticPipeBlock(type, p);
            case IRON -> IronPipeBlock::new;
            case LAPIS -> LapisPipeBlock::new;
            case DAIZULI -> DaizuliPipeBlock::new;
            default -> p -> new ItemPipeBlock(type, p);
        };
        return REGISTRATE.block(type.id(), factory)
                .properties(p -> p.mapColor(mapColor(type))
                        .strength(0.5f, 3f)
                        .sound(type == PipeType.WOODEN ? SoundType.WOOD : SoundType.STONE)
                        .pushReaction(PushReaction.BLOCK)
                        .noOcclusion()
                        .isRedstoneConductor((state, level, pos) -> false)
                        .isSuffocating((state, level, pos) -> false)
                        .isViewBlocking((state, level, pos) -> false))
                .tag(type == PipeType.WOODEN ? BlockTags.MINEABLE_WITH_AXE : BlockTags.MINEABLE_WITH_PICKAXE)
                .tag(ModTags.PIPES)
                .transform(builder -> type.isKinetic() ? builder.tag(ModTags.CARRY_ON_BLACKLIST) : builder)
                .blockstate((context, provider) -> PipeModels.blockstate(type, context, provider))
                .recipe((context, provider) -> PipeRecipes.build(type, context, provider))
                .onRegister(block -> {
                    if (type.isKinetic())
                        BlockStressValues.IMPACTS.register(block, () -> PipesConfig.extractionStress);
                })
                .item()
                .tag(ModTags.PIPE_ITEMS)
                .model((context, provider) -> PipeModels.item(type, context, provider))
                .build()
                .register();
    }

    private static MapColor mapColor(PipeType type) {
        return switch (type) {
            case WOODEN -> MapColor.WOOD;
            case EMERALD -> MapColor.EMERALD;
            case OBSIDIAN, VOID -> MapColor.COLOR_BLACK;
            case SANDSTONE -> MapColor.SAND;
            case QUARTZ -> MapColor.QUARTZ;
            case GOLD -> MapColor.GOLD;
            case IRON -> MapColor.METAL;
            case DIAMOND -> MapColor.DIAMOND;
            case CLAY -> MapColor.CLAY;
            case LAPIS, DAIZULI -> MapColor.LAPIS;
            default -> MapColor.STONE;
        };
    }

    public static void register() {
        // Loads the class.
    }
}
