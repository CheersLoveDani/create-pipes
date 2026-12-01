package io.github.cheerslovedani.createpipes.item;

import java.util.Map;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.UpgradablePipeBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The item of an upgraded pipe. It places the same block as the basic pipe, with a better
 * {@link ExtractionTier}; the block drops this item again when broken.
 */
public class TierPipeItem extends BlockItem {
    private final ExtractionTier tier;

    public TierPipeItem(Block block, ExtractionTier tier, Properties properties) {
        super(block, properties);
        this.tier = tier;
    }

    public ExtractionTier tier() {
        return tier;
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(UpgradablePipeBlock.TIER, tier);
    }

    /** Its own name, not the name of the block it shares with the basic pipe. */
    @Override
    public String getDescriptionId() {
        return getOrCreateDescriptionId();
    }

    /** The basic pipe stays the item the block is known by. */
    @Override
    public void registerBlocks(Map<Block, Item> blockToItemMap, Item item) {
    }
}
