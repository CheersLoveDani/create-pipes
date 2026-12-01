package io.github.cheerslovedani.createpipes.menu;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.ExtractionPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logic.FilterMode;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Nine filters in a 3x3 grid and a button that steps through the extraction modes. */
@IPNPlayerSideOnly
public class EmeraldPipeMenu extends GhostFilterMenu {
    public static final int BUTTON_NEXT_MODE = 0;

    @Nullable
    private final ExtractionPipeBlockEntity pipe;
    private final DataSlot mode = DataSlot.standalone();

    /** Server side. */
    public EmeraldPipeMenu(MenuType<?> type, int id, Inventory inventory, ExtractionPipeBlockEntity pipe) {
        super(type, id, pipe.filters(), pipe.getBlockPos(), pipe);
        this.pipe = pipe;
        mode.set(pipe.mode().ordinal());
        layout(inventory);
    }

    /** Client side. */
    public EmeraldPipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id, new ItemStackHandler(ExtractionPipeBlockEntity.FILTER_SLOTS), data.readBlockPos(), null);
        this.pipe = null;
        layout(inventory);
    }

    private void layout(Inventory inventory) {
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 3; column++)
                addGhostSlot(row * 3 + column, 62 + column * 18, 17 + row * 18);
        addPlayerInventory(inventory, 8, 84);
        addDataSlot(mode);
    }

    public FilterMode mode() {
        return FilterMode.byId(mode.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_NEXT_MODE || pipe == null)
            return false;
        pipe.setMode(pipe.mode().next());
        mode.set(pipe.mode().ordinal());
        return true;
    }
}
