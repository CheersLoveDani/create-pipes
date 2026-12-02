package io.github.cheerslovedani.createpipes.menu;

import javax.annotation.Nullable;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Hold;
import io.github.cheerslovedani.createpipes.blockentity.GatePipeBlockEntity.Sense;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The settings of a gate pipe: what it gives a signal for, when it holds items, and one ghost slot
 * for the item the "holds an item" signal looks for.
 *
 * <p>Buttons: {@link #BUTTON_SENSE} plus a {@link Sense}'s ordinal, {@link #BUTTON_HOLD} plus a
 * {@link Hold}'s ordinal.
 */
@IPNIgnore
public class GatePipeMenu extends GhostFilterMenu {
    public static final int BUTTON_SENSE = 0;
    public static final int BUTTON_HOLD = 10;
    public static final int INVENTORY_Y = 109;

    @Nullable
    private final GatePipeBlockEntity gate;
    private final DataSlot sense = DataSlot.standalone();
    private final DataSlot hold = DataSlot.standalone();
    private final DataSlot emitting = DataSlot.standalone();
    private final DataSlot holding = DataSlot.standalone();

    /** Server side. */
    public GatePipeMenu(MenuType<?> type, int id, Inventory inventory, GatePipeBlockEntity gate) {
        super(type, id, gate.filters(), gate.getBlockPos(), gate);
        this.gate = gate;
        layout(inventory);
        read();
    }

    /** Client side. */
    public GatePipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id, new ItemStackHandler(1), data.readBlockPos(), null);
        this.gate = null;
        layout(inventory);
    }

    private void layout(Inventory inventory) {
        addGhostSlot(0, 151, 61);
        addPlayerInventory(inventory, 8, INVENTORY_Y);
        addDataSlot(sense);
        addDataSlot(hold);
        addDataSlot(emitting);
        addDataSlot(holding);
    }

    private void read() {
        sense.set(gate.sense().ordinal());
        hold.set(gate.hold().ordinal());
        emitting.set(gate.emitting() ? 1 : 0);
        holding.set(gate.holding() ? 1 : 0);
    }

    public Sense sense() {
        return Sense.byId(sense.get());
    }

    public Hold hold() {
        return Hold.byId(hold.get());
    }

    public boolean emitting() {
        return emitting.get() != 0;
    }

    public boolean holding() {
        return holding.get() != 0;
    }

    @Override
    public void broadcastChanges() {
        if (gate != null)
            read();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (gate == null)
            return false;
        if (id >= BUTTON_SENSE && id < BUTTON_SENSE + Sense.values().length)
            gate.setSense(Sense.byId(id - BUTTON_SENSE));
        else if (id >= BUTTON_HOLD && id < BUTTON_HOLD + Hold.values().length)
            gate.setHold(Hold.byId(id - BUTTON_HOLD));
        else
            return false;
        read();
        return true;
    }
}
