package io.github.cheerslovedani.createpipes.registry;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.tterrag.registrate.providers.loot.RegistrateBlockLootTables;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import io.github.cheerslovedani.createpipes.CreatePipes;
import io.github.cheerslovedani.createpipes.block.BoosterPipeBlock;
import io.github.cheerslovedani.createpipes.block.DaizuliPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionPipeBlock;
import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.IronPipeBlock;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.KineticPipeBlock;
import io.github.cheerslovedani.createpipes.block.LapisPipeBlock;
import io.github.cheerslovedani.createpipes.block.LogisticsPipeBlock;
import io.github.cheerslovedani.createpipes.block.RequestPipeBlock;
import io.github.cheerslovedani.createpipes.block.UpgradablePipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.datagen.PipeModels;
import io.github.cheerslovedani.createpipes.datagen.PipeRecipes;
import io.github.cheerslovedani.createpipes.item.TierPipeItem;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public final class ModBlocks {
    private static final CreateRegistrate REGISTRATE = CreatePipes.registrate();

    public static final Map<PipeType, BlockEntry<ItemPipeBlock>> PIPES = new EnumMap<>(PipeType.class);

    /** The items of the upgraded tiers. The basic tier is the block's own item. */
    private static final Map<PipeType, Map<ExtractionTier, ItemEntry<TierPipeItem>>> TIER_ITEMS =
            new EnumMap<>(PipeType.class);

    static {
        for (PipeType type : PipeType.values())
            PIPES.put(type, pipe(type));
        for (PipeType type : PipeType.values()) {
            Map<ExtractionTier, ItemEntry<TierPipeItem>> items = new EnumMap<>(ExtractionTier.class);
            for (ExtractionTier tier : tiers(type))
                if (tier != ExtractionTier.BASIC)
                    items.put(tier, tierItem(type, tier));
            TIER_ITEMS.put(type, items);
        }
    }

    /**
     * The tiers a pipe comes in, lowest first; empty for pipes without tiers. A brass booster
     * already throws at the fastest speed a pipe allows; the precision one speeds up a whole
     * logistics network instead.
     */
    public static List<ExtractionTier> tiers(PipeType type) {
        return switch (type) {
            case WOODEN, EMERALD -> List.of(ExtractionTier.values());
            case BOOSTER -> List.of(ExtractionTier.values());
            default -> List.of();
        };
    }

    /** The item of a pipe of the given tier. */
    public static ItemLike item(PipeType type, ExtractionTier tier) {
        ItemEntry<TierPipeItem> item = TIER_ITEMS.get(type).get(tier);
        return item != null ? item.get() : PIPES.get(type).get();
    }

    /** The registry entry of an upgraded pipe's item. */
    public static ItemEntry<TierPipeItem> tierEntry(PipeType type, ExtractionTier tier) {
        return TIER_ITEMS.get(type).get(tier);
    }

    private static ItemEntry<TierPipeItem> tierItem(PipeType type, ExtractionTier tier) {
        return REGISTRATE.item(tier.getSerializedName() + "_" + type.id(),
                        p -> new TierPipeItem(PIPES.get(type).get(), tier, p))
                .transform(builder -> type == PipeType.BOOSTER && tier == ExtractionTier.PRECISION
                        ? builder.lang("Precision Logistics Booster Pipe")
                        : type != PipeType.WOODEN ? builder : builder.lang(
                        Character.toUpperCase(tier.getSerializedName().charAt(0)) + tier.getSerializedName().substring(1)
                                + " Extractor Pipe"))
                .tag(ModTags.PIPE_ITEMS)
                .model((context, provider) -> PipeModels.tierItem(type, tier, context, provider))
                .register();
    }

    /** An upgradable pipe drops the item of its tier. */
    private static void tierLoot(PipeType type, RegistrateBlockLootTables tables, ItemPipeBlock block) {
        List<ExtractionTier> tiers = tiers(type);
        LootPoolEntryContainer.Builder<?>[] entries = new LootPoolEntryContainer.Builder<?>[tiers.size()];
        for (int i = 0; i < entries.length; i++) {
            ExtractionTier tier = tiers.get(i);
            entries[i] = LootItem.lootTableItem(item(type, tier))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                    .hasProperty(UpgradablePipeBlock.TIER, tier)));
        }
        tables.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(AlternativesEntry.alternatives(entries))));
    }

    private ModBlocks() {
    }

    public static BlockEntry<ItemPipeBlock> get(PipeType type) {
        return PIPES.get(type);
    }

    private static BlockEntry<ItemPipeBlock> pipe(PipeType type) {
        NonNullFunction<BlockBehaviour.Properties, ItemPipeBlock> factory = switch (type) {
            case WOODEN, EMERALD -> p -> new ExtractionPipeBlock(type, p);
            case OBSIDIAN -> p -> new KineticPipeBlock(type, p);
            case BOOSTER -> p -> new BoosterPipeBlock(type, p);
            case IRON -> IronPipeBlock::new;
            case REQUEST -> RequestPipeBlock::new;
            case STRIPES -> io.github.cheerslovedani.createpipes.block.StripesPipeBlock::new;
            case GATE -> io.github.cheerslovedani.createpipes.block.GatePipeBlock::new;
            case TELEPORT -> io.github.cheerslovedani.createpipes.block.TeleportPipeBlock::new;
            case LOGISTICS, PROVIDER, SINK, SUPPLIER, CRAFTING, SATELLITE, FIREWALL, CHASSIS -> p -> new LogisticsPipeBlock(type, p);
            case LAPIS -> LapisPipeBlock::new;
            case DAIZULI -> DaizuliPipeBlock::new;
            default -> p -> new ItemPipeBlock(type, p);
        };
        return REGISTRATE.block(type.id(), factory)
                .transform(builder -> type == PipeType.WOODEN ? builder.lang("Extractor Pipe")
                        : type.isLogistics() && type != PipeType.LOGISTICS ? builder.lang("Logistics "
                                + type.name().charAt(0) + type.name().substring(1).toLowerCase(java.util.Locale.ROOT) + " Pipe")
                        : builder)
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
                .transform(DisplaySource.displaySource(AllDisplaySources.ITEM_NAMES))
                .transform(builder -> tiers(type).isEmpty() ? builder
                        : builder.loot((tables, block) -> tierLoot(type, tables, block)))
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
            case TELEPORT -> MapColor.COLOR_CYAN;
            case SANDSTONE -> MapColor.SAND;
            case QUARTZ -> MapColor.QUARTZ;
            case BOOSTER, STRIPES -> MapColor.GOLD;
            case GATE -> MapColor.COLOR_RED;
            case COPPER -> MapColor.COLOR_ORANGE;
            case PROVIDER, LOGISTICS -> MapColor.COLOR_GRAY;
            case REQUEST, SINK, SUPPLIER, CRAFTING, SATELLITE, FIREWALL, CHASSIS -> MapColor.COLOR_GRAY;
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
