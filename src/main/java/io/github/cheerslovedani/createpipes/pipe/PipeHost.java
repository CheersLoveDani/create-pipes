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
    /** What a pipe does with an item that has reached its centre. */
    enum Centre {
        /** Nothing: the item goes on to its output. */
        PASS,
        /** The pipe took the item; it is no longer in this pipe. */
        TAKEN,
        /** The item waits at the centre and the pipe is asked again next tick. */
        HOLD
    }

    PipeTransport transport();

    /** The plugs and facades fitted to this pipe, or null if this kind of pipe takes none. */
    @javax.annotation.Nullable
    default PipeCovers covers() {
        return null;
    }

    /** The covers were changed: save them and tell the clients. */
    default void coversChanged() {
    }

    /** Asked when an item reaches the centre, on both sides: the client only guesses what the server does. */
    default Centre atCentre(TravellingItem item) {
        return Centre.PASS;
    }

    /** Whether {@link #atCentre} will take this item, so that it needs no way out of the pipe. Server only. */
    default boolean takesAtCentre(TravellingItem item) {
        return false;
    }

    /** An item has nowhere to go from here. True if the pipe dealt with it; false lets it drop out. Server only. */
    default boolean deadEnd(TravellingItem item) {
        return false;
    }

    PipeType pipeType();

    BlockState getBlockState();

    /** The speed an item has after entering this pipe; {@code speed} is what the pipe material gives. */
    default float entrySpeed(TravellingItem item, float speed) {
        return speed;
    }

    /** Whether an item addressed to this pipe ends its journey inside the pipe itself. */
    default boolean absorbsArrivals() {
        return false;
    }

    /** An item addressed to this pipe got here. If the pipe absorbs arrivals the item is now its own. */
    default void arrived(TravellingItem item) {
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
            case CLAY, REQUEST -> Routing.clay(candidates, inventories);
            // Passing items do not wander into the stock a provider offers.
            case PROVIDER -> (candidates & ~inventories) != 0 ? candidates & ~inventories : candidates;
            default -> candidates;
        };
    }
}
