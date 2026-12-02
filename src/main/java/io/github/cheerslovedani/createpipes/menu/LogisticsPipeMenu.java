package io.github.cheerslovedani.createpipes.menu;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.blockentity.LogisticsPipeBlockEntity;
import io.github.cheerslovedani.createpipes.logistics.Machine;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The settings of a sink, supplier or crafting pipe: nine ghost slots, and for the crafting pipe a
 * tenth for what the machine makes. Supplier and crafting slots also carry an amount.
 *
 * <p>Menu buttons change amounts: id = slot * 4 + step, with step 0..3 meaning +1, -1, +16, -16.
 */
@IPNIgnore
public class LogisticsPipeMenu extends GhostFilterMenu {
    @Nullable
    private final LogisticsPipeBlockEntity pipe;
    private final PipeType kind;
    public static final int BUTTON_CLEAR = 1000;
    /** Sets the output to what the machine makes of the inputs. */
    public static final int BUTTON_RECIPE = 1001;
    /** Room above a crafting pipe's slots for the line about its machine. */
    public static final int MACHINE_BAR = 24;
    private final net.minecraft.world.level.Level level;
    private final DataSlot[] amounts = new DataSlot[LogisticsPipeBlockEntity.INPUTS + 1];

    /** Server side. */
    public LogisticsPipeMenu(MenuType<?> type, int id, Inventory inventory, LogisticsPipeBlockEntity pipe) {
        super(type, id, pipe.filters(), pipe.getBlockPos(), pipe);
        this.pipe = pipe;
        this.level = inventory.player.level();
        this.kind = pipe.pipeType();
        layout(inventory);
    }

    /** Client side. */
    public LogisticsPipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id, new ItemStackHandler(LogisticsPipeBlockEntity.INPUTS + 1), data.readBlockPos(), null);
        this.pipe = null;
        this.level = inventory.player.level();
        this.kind = inventory.player.level().getBlockState(pos()).getBlock() instanceof ItemPipeBlock block
                ? block.type() : PipeType.SINK;
        layout(inventory);
    }

    private void layout(Inventory inventory) {
        int left = kind == PipeType.CRAFTING ? 30 : 62;
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 3; column++)
                addGhostSlot(row * 3 + column, left + column * 18, top() + 24 + row * 18);
        if (kind == PipeType.CRAFTING)
            addGhostSlot(LogisticsPipeBlockEntity.OUTPUT, 124, top() + 42);
        addPlayerInventory(inventory, 8, top() + 109);
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = addDataSlot(DataSlot.standalone());
            amounts[i].set(pipe == null ? 1 : pipe.amount(i));
        }
    }

    public PipeType kind() {
        return kind;
    }

    /** How far everything under the header is moved down. */
    public int top() {
        return kind == PipeType.CRAFTING ? MACHINE_BAR : 0;
    }

    /** The machine this pipe stands against, if any. */
    @Nullable
    public Machine machine() {
        return Machine.detect(level, pos());
    }

    /** What one craft takes, as the slots say it: same items added up. */
    public List<ItemStack> inputs() {
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < LogisticsPipeBlockEntity.INPUTS; i++)
            if (slots.get(i).hasItem())
                PipeLogistics.add(inputs, slots.get(i).getItem(), amount(i));
        return inputs;
    }

    public boolean hasAmounts() {
        return kind == PipeType.CRAFTING || kind == PipeType.SUPPLIER;
    }

    /** What the pipe's lamps show right now. */
    public io.github.cheerslovedani.createpipes.block.PipeStatus status() {
        var state = level.getBlockState(pos());
        return state.hasProperty(ItemPipeBlock.STATUS) ? state.getValue(ItemPipeBlock.STATUS)
                : io.github.cheerslovedani.createpipes.block.PipeStatus.OFF;
    }

    public LogisticsPipeBlockEntity.Fault fault() {
        return level.getBlockEntity(pos()) instanceof LogisticsPipeBlockEntity found ? found.fault()
                : LogisticsPipeBlockEntity.Fault.NONE;
    }

    public boolean hasNoFilters() {
        for (int i = 0; i < ghostSlotCount(); i++)
            if (slots.get(i).hasItem())
                return false;
        return true;
    }

    public int amount(int slot) {
        return amounts[slot].get();
    }

    @Override
    public void broadcastChanges() {
        if (pipe != null)
            for (int i = 0; i < amounts.length; i++)
                amounts[i].set(pipe.amount(i));
        super.broadcastChanges();
    }

    /** Clicking with a stack also takes its size as the amount; right-click sets one. */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        boolean ghost = slotId >= 0 && slotId < ghostSlotCount();
        ItemStack carried = getCarried().copy();
        super.clicked(slotId, button, clickType, player);
        if (ghost && pipe != null && hasAmounts()
                && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE || clickType == ClickType.CLONE))
            pipe.setAmount(slotId, carried.isEmpty() || clickType != ClickType.PICKUP || button == 1
                    ? 1 : carried.getCount());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_CLEAR && pipe != null) {
            for (int i = 0; i < ghostSlotCount(); i++) {
                setGhost(i, ItemStack.EMPTY);
                if (hasAmounts())
                    pipe.setAmount(i, 1);
            }
            return true;
        }
        if (id == BUTTON_RECIPE) {
            Machine machine = pipe == null || kind != PipeType.CRAFTING ? null : machine();
            Machine.Match match = machine == null ? null
                    : Machine.pick(machine.matches(level, pipe.inputs()), ItemStack.EMPTY);
            if (match == null)
                return false;
            setGhost(LogisticsPipeBlockEntity.OUTPUT, match.result());
            pipe.setAmount(LogisticsPipeBlockEntity.OUTPUT, match.result().getCount());
            return true;
        }
        int slot = id / 4;
        if (pipe == null || !hasAmounts() || id < 0 || slot >= ghostSlotCount())
            return false;
        int step = switch (id % 4) {
            case 0 -> 1;
            case 1 -> -1;
            case 2 -> 16;
            default -> -16;
        };
        pipe.setAmount(slot, pipe.amount(slot) + step);
        return true;
    }
}
