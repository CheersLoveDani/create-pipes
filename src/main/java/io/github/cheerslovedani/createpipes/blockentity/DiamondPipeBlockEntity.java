package io.github.cheerslovedani.createpipes.blockentity;

import io.github.cheerslovedani.createpipes.logic.Routing;
import io.github.cheerslovedani.createpipes.menu.DiamondPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Sorting pipe: nine filter slots per side. Filters hold ghost items (copies, never real stacks),
 * so nothing drops when the pipe is broken.
 */
public class DiamondPipeBlockEntity extends PipeBlockEntity implements MenuProvider {
    public static final int SLOTS_PER_SIDE = 9;

    /** Slot index = side (down, up, north, south, west, east) * 9 + column. */
    private final ItemStackHandler filters = new ItemStackHandler(6 * SLOTS_PER_SIDE) {
        @Override
        protected void onContentsChanged(int slot) {
            updateUnfilteredSides();
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    /** Sides with no filter at all (bit per direction); kept up to date so routing stays cheap. */
    private int unfilteredSides = Routing.ALL_SIDES;

    public DiamondPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStackHandler filters() {
        return filters;
    }

    private void updateUnfilteredSides() {
        int mask = 0;
        for (int side = 0; side < 6; side++) {
            boolean empty = true;
            for (int i = 0; i < SLOTS_PER_SIDE && empty; i++)
                empty = filters.getStackInSlot(side * SLOTS_PER_SIDE + i).isEmpty();
            if (empty)
                mask |= 1 << side;
        }
        unfilteredSides = mask;
    }

    @Override
    public int filterOutputs(TravellingItem item, int candidates, int inventories) {
        int matching = 0;
        int filtered = candidates & ~unfilteredSides;
        for (int side = 0; side < 6; side++) {
            if ((filtered & (1 << side)) == 0)
                continue;
            for (int i = 0; i < SLOTS_PER_SIDE; i++) {
                if (ItemStack.isSameItem(filters.getStackInSlot(side * SLOTS_PER_SIDE + i), item.stack)) {
                    matching |= 1 << side;
                    break;
                }
            }
        }
        return Routing.diamond(candidates, matching, unfilteredSides);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Filters", filters.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Filters")) {
            filters.deserializeNBT(registries, tag.getCompound("Filters"));
            updateUnfilteredSides();
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DiamondPipeMenu(ModMenus.DIAMOND_PIPE.get(), id, inventory, this);
    }
}
