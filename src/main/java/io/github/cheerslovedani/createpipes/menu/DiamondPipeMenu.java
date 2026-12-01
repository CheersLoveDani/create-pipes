package io.github.cheerslovedani.createpipes.menu;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

import io.github.cheerslovedani.createpipes.blockentity.DiamondPipeBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Six rows of nine filters, one row per side (down, up, north, south, west, east). */
@IPNPlayerSideOnly
public class DiamondPipeMenu extends GhostFilterMenu {
    public static final int ROWS = 6;

    /** Server side. */
    public DiamondPipeMenu(MenuType<?> type, int id, Inventory inventory, DiamondPipeBlockEntity pipe) {
        super(type, id, pipe.filters(), pipe.getBlockPos(), pipe);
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
                addGhostSlot(row * DiamondPipeBlockEntity.SLOTS_PER_SIDE + column, 8 + column * 18, 18 + row * 18);
        addPlayerInventory(inventory, 8, 140);
    }
}
