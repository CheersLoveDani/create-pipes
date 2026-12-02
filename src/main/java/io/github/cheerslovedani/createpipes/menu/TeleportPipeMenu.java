package io.github.cheerslovedani.createpipes.menu;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity;
import io.github.cheerslovedani.createpipes.blockentity.TeleportPipeBlockEntity.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/**
 * The settings of a teleport pipe: its channel, whether it sends, receives or both, and whether
 * the channel is the owner's own or everyone's. It has no slots.
 *
 * <p>Buttons: {@link #BUTTON_CHANNEL} plus a step index changes the channel, {@link #BUTTON_MODE}
 * plus a mode's ordinal chooses that mode, {@link #BUTTON_PUBLIC} switches between private and public.
 */
public class TeleportPipeMenu extends AbstractContainerMenu {
    public static final int BUTTON_CHANNEL = 0;
    /** Channel steps, by button id. */
    public static final int[] STEPS = {1, -1, 10, -10, 100, -100};
    public static final int BUTTON_MODE = 10;
    public static final int BUTTON_PUBLIC = 20;

    @Nullable
    private final TeleportPipeBlockEntity pipe;
    private final BlockPos pos;
    private final DataSlot channel = DataSlot.standalone();
    private final DataSlot mode = DataSlot.standalone();
    private final DataSlot open = DataSlot.standalone();
    private final DataSlot receivers = DataSlot.standalone();
    private final DataSlot editable = DataSlot.standalone();

    /** Server side. */
    public TeleportPipeMenu(MenuType<?> type, int id, Inventory inventory, TeleportPipeBlockEntity pipe) {
        super(type, id);
        this.pipe = pipe;
        this.pos = pipe.getBlockPos();
        editable.set(pipe.mayEdit(inventory.player) ? 1 : 0);
        addData();
        read();
    }

    /** Client side. */
    public TeleportPipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id);
        this.pipe = null;
        this.pos = data.readBlockPos();
        addData();
    }

    private void addData() {
        addDataSlot(channel);
        addDataSlot(mode);
        addDataSlot(open);
        addDataSlot(receivers);
        addDataSlot(editable);
    }

    private void read() {
        channel.set(pipe.channel());
        mode.set(pipe.mode().ordinal());
        open.set(pipe.isPublic() ? 1 : 0);
        receivers.set(pipe.receivers());
    }

    public BlockPos pos() {
        return pos;
    }

    public int channel() {
        return channel.get();
    }

    public Mode mode() {
        return Mode.byId(mode.get());
    }

    public boolean isPublic() {
        return open.get() != 0;
    }

    /** How many pipes this one can send to. */
    public int receivers() {
        return receivers.get();
    }

    /** Whether this player may change anything. */
    public boolean editable() {
        return editable.get() != 0;
    }

    @Override
    public void broadcastChanges() {
        if (pipe != null)
            read();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (pipe == null || !pipe.mayEdit(player))
            return false;
        if (id >= BUTTON_CHANNEL && id < BUTTON_CHANNEL + STEPS.length)
            pipe.setChannel(pipe.channel() + STEPS[id - BUTTON_CHANNEL]);
        else if (id >= BUTTON_MODE && id < BUTTON_MODE + Mode.values().length)
            pipe.setMode(Mode.byId(id - BUTTON_MODE));
        else if (id == BUTTON_PUBLIC)
            pipe.setPublic(!pipe.isPublic());
        else
            return false;
        read();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (pipe != null && pipe.isRemoved())
            return false;
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
