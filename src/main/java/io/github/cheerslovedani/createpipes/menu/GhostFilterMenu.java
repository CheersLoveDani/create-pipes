package io.github.cheerslovedani.createpipes.menu;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * A menu whose own slots are filters: clicking one with an item stores a single-item copy and
 * clicking it empty-handed clears it. No real item ever enters or leaves a filter slot.
 */
@IPNPlayerSideOnly
public abstract class GhostFilterMenu extends AbstractContainerMenu {
    protected final IItemHandlerModifiable filters;
    @Nullable
    private final BlockEntity blockEntity;
    private final BlockPos pos;
    private int ghostSlots;

    protected GhostFilterMenu(MenuType<?> type, int id, IItemHandlerModifiable filters, BlockPos pos,
                              @Nullable BlockEntity blockEntity) {
        super(type, id);
        this.filters = filters;
        this.pos = pos;
        this.blockEntity = blockEntity;
    }

    protected void addGhostSlot(int index, int x, int y) {
        addSlot(new SlotItemHandler(filters, index, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
        ghostSlots++;
    }

    protected void addPlayerInventory(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + row * 9 + 9, left + column * 18, top + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, left + column * 18, top + 58));
    }

    public int ghostSlotCount() {
        return ghostSlots;
    }

    /** Sets a filter directly, for items that are not in the player's hand (recipe viewers). */
    public void setGhost(int slot, ItemStack stack) {
        if (slot >= 0 && slot < ghostSlots)
            filters.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < ghostSlots) {
            if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE || clickType == ClickType.CLONE) {
                ItemStack carried = getCarried();
                filters.setStackInSlot(slotId, carried.isEmpty() || clickType == ClickType.QUICK_MOVE
                        ? ItemStack.EMPTY
                        : carried.copyWithCount(1));
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /** Shift-clicking an inventory item adds it to the first free filter slot. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < ghostSlots)
            return ItemStack.EMPTY;
        ItemStack stack = slots.get(index).getItem();
        if (stack.isEmpty())
            return ItemStack.EMPTY;
        for (int i = 0; i < ghostSlots; i++)
            if (ItemStack.isSameItemSameComponents(filters.getStackInSlot(i), stack))
                return ItemStack.EMPTY;
        for (int i = 0; i < ghostSlots; i++) {
            if (filters.getStackInSlot(i).isEmpty()) {
                filters.setStackInSlot(i, stack.copyWithCount(1));
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.index >= ghostSlots;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index >= ghostSlots;
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity != null && blockEntity.isRemoved())
            return false;
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
