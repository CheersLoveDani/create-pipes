package io.github.cheerslovedani.createpipes.block;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Shared behaviour of pipes with one chosen output side (iron and daizuli). */
final class OutputSide {
    private static final Direction[] DIRECTIONS = Direction.values();

    private OutputSide() {
    }

    /** The next connected side after the current output, or the unchanged state if there is none. */
    static BlockState cycle(BlockState state) {
        Direction current = state.getValue(ItemPipeBlock.FACING);
        for (int i = 1; i <= 6; i++) {
            Direction next = DIRECTIONS[(current.get3DDataValue() + i) % 6];
            if (ItemPipeBlock.isConnected(state, next))
                return state.setValue(ItemPipeBlock.FACING, next);
        }
        return state;
    }

    /** Keeps the output on a connected side whenever one exists. */
    static BlockState ensureValid(BlockState state) {
        return ItemPipeBlock.isConnected(state, state.getValue(ItemPipeBlock.FACING)) ? state : cycle(state);
    }

    /** Wrench: clicking a connected arm selects it, clicking anywhere else steps to the next one. */
    static InteractionResult wrench(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        Direction face = context.getClickedFace();
        BlockState updated = face != state.getValue(ItemPipeBlock.FACING) && ItemPipeBlock.isConnected(state, face)
                ? state.setValue(ItemPipeBlock.FACING, face)
                : cycle(state);
        if (updated == state)
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlock(context.getClickedPos(), updated, Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }
}
