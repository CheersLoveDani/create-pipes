package io.github.cheerslovedani.createpipes.block;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Paints every item passing its centre. Dyes set the colour, a wrench steps to the next one. */
public class LapisPipeBlock extends ItemPipeBlock {
    public LapisPipeBlock(Properties properties) {
        super(PipeType.LAPIS, properties);
        registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.BLUE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COLOR);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            DyeColor next = DyeColor.byId((state.getValue(COLOR).getId() + 1) % 16);
            level.setBlock(context.getClickedPos(), state.setValue(COLOR, next), Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }
}
