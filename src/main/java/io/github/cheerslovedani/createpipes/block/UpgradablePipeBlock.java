package io.github.cheerslovedani.createpipes.block;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.HitResult;

/**
 * A kinetic pipe that comes in several {@link ExtractionTier}s. Every tier is the same block with
 * a different {@code TIER}, and has its own item and recipe (see {@link ModBlocks#item}).
 */
public abstract class UpgradablePipeBlock extends KineticPipeBlock implements SpecialBlockItemRequirement {
    public static final EnumProperty<ExtractionTier> TIER = EnumProperty.create("tier", ExtractionTier.class);

    protected UpgradablePipeBlock(PipeType type, Properties properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(TIER, ExtractionTier.BASIC));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TIER);
    }

    /** Pick block gives the item of this tier. */
    /** A Schematicannon needs the item of the tier it prints. */
    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME,
                ModBlocks.item(type(), state.getValue(TIER)).asItem());
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos,
                                       Player player) {
        return new ItemStack(ModBlocks.item(type, state.getValue(TIER)));
    }
}
