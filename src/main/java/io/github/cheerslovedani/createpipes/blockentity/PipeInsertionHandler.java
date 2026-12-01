package io.github.cheerslovedani.createpipes.blockentity;

import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Lets other blocks (hoppers, Create funnels and chutes, other mods' pipes) push items into a pipe
 * through one of its sides. Nothing can be pulled out this way.
 */
public final class PipeInsertionHandler implements IItemHandler {
    private final PipeTransport transport;
    private final Direction side;

    public PipeInsertionHandler(PipeTransport transport, Direction side) {
        this.transport = transport;
        this.side = side;
    }

    /** One handler per side, created on first use. */
    public static IItemHandler forSide(IItemHandler[] cache, PipeTransport transport, Direction side) {
        int index = side.get3DDataValue();
        IItemHandler handler = cache[index];
        if (handler == null)
            cache[index] = handler = new PipeInsertionHandler(transport, side);
        return handler;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !transport.canAccept())
            return stack;
        if (!simulate)
            transport.insert(new TravellingItem(stack.copy(), SpeedRules.MIN_SPEED), side, 0f);
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
