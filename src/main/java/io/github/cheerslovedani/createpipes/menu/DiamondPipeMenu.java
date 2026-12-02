package io.github.cheerslovedani.createpipes.menu;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Six rows of nine filters, one row per side (down, up, north, south, west, east). */
@IPNIgnore
public class DiamondPipeMenu extends GhostFilterMenu {
    public static final int ROWS = 6;
    public static final int WIDTH = 198;
    public static final int ROWS_Y = 23;
    public static final int SLOTS_X = 28;
    public static final int INVENTORY_X = 18;
    public static final int INVENTORY_Y = 146;

    private DiamondPipeBlockEntity pipe;

    /** Server side. */
    public DiamondPipeMenu(MenuType<?> type, int id, Inventory inventory, DiamondPipeBlockEntity pipe) {
        super(type, id, pipe.filters(), pipe.getBlockPos(), pipe);
        this.pipe = pipe;
        layout(inventory);
    }

    /** Client side: the slot contents arrive through normal menu sync. */
    public DiamondPipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id, new ItemStackHandler(ROWS * DiamondPipeBlockEntity.SLOTS_PER_SIDE), data.readBlockPos(),
                null);
        layout(inventory);
    }

    private void layout(Inventory inventory) {
        for (int row = 0; row < ROWS; row++)
            for (int column = 0; column < DiamondPipeBlockEntity.SLOTS_PER_SIDE; column++)
                addGhostSlot(row * DiamondPipeBlockEntity.SLOTS_PER_SIDE + column, SLOTS_X + 1 + column * 18, ROWS_Y + 1 + row * 18);
        addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
    }

    /** Button id = a row: clears that side's filters. */
    @Override
    public boolean clickMenuButton(net.minecraft.world.entity.player.Player player, int id) {
        if (pipe == null || id < 0 || id >= ROWS)
            return false;
        for (int column = 0; column < DiamondPipeBlockEntity.SLOTS_PER_SIDE; column++)
            setGhost(id * DiamondPipeBlockEntity.SLOTS_PER_SIDE + column, net.minecraft.world.item.ItemStack.EMPTY);
        return true;
    }
}
