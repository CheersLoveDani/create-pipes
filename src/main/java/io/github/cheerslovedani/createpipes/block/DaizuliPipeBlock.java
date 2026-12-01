package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Items painted in this pipe's colour leave only through its output side; all other items never do.
 * Dyes set the colour, a wrench moves the output.
 */
public class DaizuliPipeBlock extends ItemPipeBlock {
    public DaizuliPipeBlock(Properties properties) {
        super(PipeType.DAIZULI, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN).setValue(COLOR, DyeColor.BLUE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, COLOR);
    }

    @Override
    protected BlockState afterConnectionChange(BlockState state) {
        return OutputSide.ensureValid(state);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return OutputSide.wrench(state, context);
    }
}
