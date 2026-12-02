package io.github.cheerslovedani.createpipes.block;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Every logistics pipe: see {@link LogisticsPipeBlockEntity}. {@code STATUS} is what its lamps show. */
public class LogisticsPipeBlock extends ItemPipeBlock {
    public LogisticsPipeBlock(PipeType type, Properties properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(STATUS, PipeStatus.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STATUS);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> blockEntityType) {
        if (level.isClientSide)
            return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof LogisticsPipeBlockEntity pipe)
                pipe.serverTick();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (type == PipeType.PROVIDER || type == PipeType.LOGISTICS)
            return InteractionResult.PASS; // nothing to set up
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe)
            pipe.dropBuffer();
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
