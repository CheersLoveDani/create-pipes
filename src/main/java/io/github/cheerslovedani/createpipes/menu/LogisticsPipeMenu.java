package io.github.cheerslovedani.createpipes.menu;

import io.github.cheerslovedani.createpipes.item.ModuleItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.minecraft.world.inventory.Slot;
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
 * The settings of every logistics pipe that has any. Sink, supplier and firewall: nine ghost slots.
 * Crafting: nine inputs, the output, two by-products, and the number of a satellite. Satellite: only
 * its number. Chassis: nine ghost slots and four real ones for module cards. Supplier and crafting
 * slots also carry an amount.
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
    /** Sink: the next way of choosing what belongs. Firewall: allow or block. */
    public static final int BUTTON_MODE = 1002;
    public static final int BUTTON_SATELLITE_UP = 1003;
    public static final int BUTTON_SATELLITE_DOWN = 1004;
    /** Room above a crafting pipe's slots for the line about its machine. */
    public static final int MACHINE_BAR = 24;
    private final net.minecraft.world.level.Level level;
    private final DataSlot[] amounts = new DataSlot[LogisticsPipeBlockEntity.SLOTS];
    private final DataSlot mode = DataSlot.standalone();
    private final DataSlot satellite = DataSlot.standalone();
    private final IItemHandler modules;
    private int moduleStart = -1;

    /** Server side. */
    public LogisticsPipeMenu(MenuType<?> type, int id, Inventory inventory, LogisticsPipeBlockEntity pipe) {
        super(type, id, pipe.filters(), pipe.getBlockPos(), pipe);
        this.pipe = pipe;
        this.level = inventory.player.level();
        this.kind = pipe.pipeType();
        this.modules = pipe.modules();
        layout(inventory);
    }

    /** Client side. */
    public LogisticsPipeMenu(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        super(type, id, new ItemStackHandler(LogisticsPipeBlockEntity.SLOTS), data.readBlockPos(), null);
        this.pipe = null;
        this.modules = new ItemStackHandler(LogisticsPipeBlockEntity.MODULES);
        this.level = inventory.player.level();
        this.kind = inventory.player.level().getBlockState(pos()).getBlock() instanceof ItemPipeBlock block
                ? block.type() : PipeType.SINK;
        layout(inventory);
    }

    private void layout(Inventory inventory) {
        int left = kind == PipeType.CRAFTING ? 30 : kind == PipeType.SUPPLIER ? 62 : 17;
        if (kind != PipeType.SATELLITE)
            for (int row = 0; row < 3; row++)
                for (int column = 0; column < 3; column++)
                    addGhostSlot(row * 3 + column, left + column * 18, top() + 24 + row * 18);
        if (kind == PipeType.CRAFTING) {
            addGhostSlot(LogisticsPipeBlockEntity.OUTPUT, 124, top() + 33);
            for (int i = 0; i < LogisticsPipeBlockEntity.BYPRODUCTS; i++)
                addGhostSlot(LogisticsPipeBlockEntity.BYPRODUCT + i, 115 + i * 18, top() + 60);
        }
        if (kind == PipeType.CHASSIS) {
            moduleStart = slots.size();
            for (int i = 0; i < LogisticsPipeBlockEntity.MODULES; i++)
                addSlot(new SlotItemHandler(modules, i, 106 + (i % 2) * 22, top() + 35 + (i / 2) * 22) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return stack.getItem() instanceof ModuleItem;
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
        }
        addPlayerInventory(inventory, 8, top() + 109);
        addDataSlot(mode).set(pipe == null ? 0 : pipe.mode());
        addDataSlot(satellite).set(pipe == null ? 0 : pipe.satellite());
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

    public int mode() {
        return mode.get();
    }

    /** Satellite pipe: its number. Crafting pipe: the satellite its last row goes to, 0 for none. */
    public int satellite() {
        return satellite.get();
    }

    /** The menu slot of the first module card, or -1. */
    public int moduleStart() {
        return moduleStart;
    }

    public boolean hasModule(ModuleItem.Kind wanted) {
        for (int i = 0; moduleStart >= 0 && i < LogisticsPipeBlockEntity.MODULES; i++)
            if (slots.get(moduleStart + i).getItem().getItem() instanceof ModuleItem module && module.kind() == wanted)
                return true;
        return false;
    }

    /** Module cards move between the chassis and the inventory; anything else becomes a filter. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (moduleStart < 0)
            return super.quickMoveStack(player, index);
        int end = moduleStart + LogisticsPipeBlockEntity.MODULES;
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (index >= moduleStart && index < end) {
            if (!moveItemStackTo(stack, end, slots.size(), true))
                return ItemStack.EMPTY;
            slot.setChanged();
            return ItemStack.EMPTY;
        }
        if (index >= end && stack.getItem() instanceof ModuleItem) {
            for (int i = moduleStart; i < end && !stack.isEmpty(); i++)
                if (!slots.get(i).hasItem()) {
                    slots.get(i).setByPlayer(stack.split(1));
                    slot.setChanged();
                }
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, index);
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
        if (pipe != null) {
            for (int i = 0; i < amounts.length; i++)
                amounts[i].set(pipe.amount(i));
            mode.set(pipe.mode());
            satellite.set(pipe.satellite());
        }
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
            for (int i = 0; i < LogisticsPipeBlockEntity.BYPRODUCTS; i++) {
                ItemStack extra = i < match.extras().size() ? match.extras().get(i) : ItemStack.EMPTY;
                setGhost(LogisticsPipeBlockEntity.BYPRODUCT + i, extra);
                pipe.setAmount(LogisticsPipeBlockEntity.BYPRODUCT + i, Math.max(1, extra.getCount()));
            }
            return true;
        }
        if (id == BUTTON_MODE && pipe != null && (kind == PipeType.SINK || kind == PipeType.FIREWALL)) {
            pipe.setMode(pipe.mode() + 1);
            mode.set(pipe.mode());
            return true;
        }
        if ((id == BUTTON_SATELLITE_UP || id == BUTTON_SATELLITE_DOWN) && pipe != null
                && (kind == PipeType.SATELLITE || kind == PipeType.CRAFTING)) {
            pipe.setSatellite(pipe.satellite() + (id == BUTTON_SATELLITE_UP ? 1 : -1));
            satellite.set(pipe.satellite());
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
