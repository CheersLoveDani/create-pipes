package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Items leave through one side only. A wrench or any change in redstone power moves the output to
 * the next connected side.
 */
public class IronPipeBlock extends ItemPipeBlock {
    public IronPipeBlock(Properties properties) {
        super(PipeType.IRON, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, POWERED);
    }

    @Override
    protected BlockState placementBase(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected BlockState afterConnectionChange(BlockState state) {
        return OutputSide.ensureValid(state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                   boolean isMoving) {
        if (level.isClientSide)
            return;
        BlockState updated = recheckSide(state, level, pos, fromPos);
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != updated.getValue(POWERED))
            updated = OutputSide.cycle(updated.setValue(POWERED, powered));
        if (updated != state)
            level.setBlock(pos, updated, Block.UPDATE_ALL);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return OutputSide.wrench(state, context);
    }
}
