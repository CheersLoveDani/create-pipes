package io.github.cheerslovedani.createpipes.pipe;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.logic.Routing;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by every pipe block entity. Plain pipes and kinetic pipes have different base classes
 * (kinetic ones extend Create's), so the shared item logic lives in {@link PipeTransport} and is
 * reached through this interface.
 */
public interface PipeHost {
    PipeTransport transport();

    PipeType pipeType();

    BlockState getBlockState();

    /** The speed an item has after entering this pipe; {@code speed} is what the pipe material gives. */
    default float entrySpeed(TravellingItem item, float speed) {
        return speed;
    }

    /**
     * Narrows the sides an item may leave through.
     *
     * @param candidates  sides that are connected and can take the item (bit per direction)
     * @param inventories the subset of {@code candidates} that are inventories rather than pipes
     */
    default int filterOutputs(TravellingItem item, int candidates, int inventories) {
        BlockState state = getBlockState();
        return switch (pipeType()) {
            case IRON -> Routing.iron(candidates, state.getValue(ItemPipeBlock.FACING).get3DDataValue());
            case DAIZULI -> Routing.daizuli(candidates, state.getValue(ItemPipeBlock.FACING).get3DDataValue(),
                    item.colour, state.getValue(ItemPipeBlock.COLOR).getId());
            case CLAY -> Routing.clay(candidates, inventories);
            default -> candidates;
        };
    }
}
