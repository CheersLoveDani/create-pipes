package io.github.cheerslovedani.createpipes.blockentity;

import javax.annotation.Nullable;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The ghost filter slots of a pipe. A slot holds either a plain item, which matches that item, or
 * one of Create's filter items (list, attribute or package filter), which matches whatever that
 * filter is set up to match.
 */
public class PipeFilters extends ItemStackHandler {
    private final Runnable onChange;
    /** Create filters are costly to set up, so each slot keeps its own once it has been used. */
    private final FilterItemStack[] createFilters;

    public PipeFilters(int slots, Runnable onChange) {
        super(slots);
        this.onChange = onChange;
        this.createFilters = new FilterItemStack[slots];
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        createFilters[slot] = null;
        onChange.run();
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        int slots = getSlots();
        super.deserializeNBT(registries, tag);
        if (getSlots() != slots)
            setSize(slots); // a save with a different slot count must not resize the pipe
        java.util.Arrays.fill(createFilters, null);
    }

    /** Whether the filter in the given slot lets the stack through. Empty slots match nothing. */
    public boolean matches(int slot, ItemStack stack, @Nullable Level level) {
        ItemStack filter = getStackInSlot(slot);
        if (filter.isEmpty())
            return false;
        if (!(filter.getItem() instanceof FilterItem) || level == null)
            return ItemStack.isSameItem(filter, stack);
        FilterItemStack createFilter = createFilters[slot];
        if (createFilter == null)
            createFilters[slot] = createFilter = FilterItemStack.of(filter.copy());
        return createFilter.test(level, stack);
    }

    /** Whether any of the slots {@code from} (inclusive) to {@code to} (exclusive) matches. */
    public boolean anyMatches(int from, int to, ItemStack stack, @Nullable Level level) {
        for (int slot = from; slot < to; slot++)
            if (matches(slot, stack, level))
                return true;
        return false;
    }
}
