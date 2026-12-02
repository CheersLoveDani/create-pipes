package io.github.cheerslovedani.createpipes.block;

import io.github.cheerslovedani.createpipes.blockentity.StripesPipeBlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** See {@link StripesPipeBlockEntity}. {@code POWERED} remembers the redstone level so only a new pulse counts. */
public class StripesPipeBlock extends ItemPipeBlock {
    public StripesPipeBlock(Properties properties) {
        super(PipeType.STRIPES, properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    @Override
    protected BlockState placementBase(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                   boolean isMoving) {
        if (level.isClientSide)
            return;
        BlockState updated = recheckSide(state, level, pos, fromPos);
        boolean powered = level.hasNeighborSignal(pos);
        boolean pulse = powered && !updated.getValue(POWERED);
        if (powered != updated.getValue(POWERED))
            updated = updated.setValue(POWERED, powered);
        if (updated != state)
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        if (pulse && level.getBlockEntity(pos) instanceof StripesPipeBlockEntity pipe)
            pipe.pulse();
    }
}
