package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;
import java.util.Locale;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.menu.GatePipeMenu;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A pipe that talks to redstone. It gives a signal while something is true of it (items are
 * passing, the inventory next to it is full, empty, or holds a chosen item) and it can hold items
 * at its centre while it is powered, or while it is not.
 *
 * <p>Its own signal counts as power for holding. A gate set to signal when the chest is full and
 * to hold while powered stops the line by itself, and lets it run again when there is room.
 */
public class GatePipeBlockEntity extends PipeBlockEntity implements MenuProvider {
    /** What the gate gives a signal for. */
    public enum Sense {
        OFF, PASSING, FULL, EMPTY, HAS;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Sense byId(int id) {
            return values()[Math.floorMod(id, values().length)];
        }
    }

    /** When the gate holds items back. */
    public enum Hold {
        NEVER, POWERED, UNPOWERED;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Hold byId(int id) {
            return values()[Math.floorMod(id, values().length)];
        }
    }

    /** How long after the last item the "passing" signal stays on. */
    private static final int PASSING_TICKS = 20;

    private final PipeFilters filters = new PipeFilters(1, this::setChanged);
    private Sense sense = Sense.PASSING;
    private Hold hold = Hold.NEVER;
    private boolean holding;
    private long passedAt = Long.MIN_VALUE / 2;
    private int ticks;

    public GatePipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public PipeFilters filters() {
        return filters;
    }

    public Sense sense() {
        return sense;
    }

    public Hold hold() {
        return hold;
    }

    public void setSense(Sense value) {
        sense = value;
        setChanged();
        update();
    }

    public void setHold(Hold value) {
        hold = value;
        setChanged();
        update();
    }

    public boolean emitting() {
        return getBlockState().getValue(ItemPipeBlock.POWERED);
    }

    /** Whether items are being held at the centre right now. */
    public boolean holding() {
        return holding;
    }

    // ------------------------------------------------------------------ working

    public void serverTick() {
        if ((++ticks & 3) == 0)
            update();
    }

    /** Works out the signal and whether to hold, and tells whoever needs to know. Server only. */
    public void update() {
        if (level == null || level.isClientSide)
            return;
        boolean signal = senses();
        BlockState state = getBlockState();
        if (state.getValue(ItemPipeBlock.POWERED) != signal)
            level.setBlock(worldPosition, state.setValue(ItemPipeBlock.POWERED, signal), Block.UPDATE_ALL);
        boolean powered = signal || level.hasNeighborSignal(worldPosition);
        boolean held = hold == Hold.POWERED ? powered : hold == Hold.UNPOWERED && !powered;
        if (held != holding) {
            holding = held;
            sendData();
        }
    }

    private boolean senses() {
        return switch (sense) {
            case OFF -> false;
            case PASSING -> level.getGameTime() - passedAt < PASSING_TICKS;
            case FULL -> inventories(Sense.FULL);
            case EMPTY -> inventories(Sense.EMPTY);
            case HAS -> !filters.getStackInSlot(0).isEmpty() && inventories(Sense.HAS);
        };
    }

    /** True if an inventory next to the gate is full, is empty, or holds the chosen item. */
    private boolean inventories(Sense what) {
        for (Direction side : Direction.values()) {
            if (!ItemPipeBlock.isConnected(getBlockState(), side))
                continue;
            IItemHandler handler = transport().inventory(side);
            if (handler == null || handler.getSlots() == 0)
                continue;
            boolean full = true;
            boolean empty = true;
            boolean has = false;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                empty &= stack.isEmpty();
                full &= !stack.isEmpty() && stack.getCount() >= Math.min(handler.getSlotLimit(slot), stack.getMaxStackSize());
                has |= !stack.isEmpty() && filters.anyMatches(0, 1, stack, level);
            }
            if (what == Sense.FULL ? full : what == Sense.EMPTY ? empty : has)
                return true;
        }
        return false;
    }

    @Override
    public float entrySpeed(TravellingItem item, float speed) {
        if (level != null && !level.isClientSide) {
            passedAt = level.getGameTime();
            if (sense == Sense.PASSING && !emitting())
                update();
        }
        return super.entrySpeed(item, speed);
    }

    @Override
    public Centre atCentre(TravellingItem item) {
        return holding ? Centre.HOLD : Centre.PASS;
    }

    // ------------------------------------------------------------------ goggles

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        PipeGoggles.lang().translate("goggles.gate").forGoggles(tooltip);
        PipeGoggles.lang().translate("gui.gate.sense." + sense.key() + ".tooltip")
                .style(emitting() ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (hold != Hold.NEVER)
            PipeGoggles.lang().translate(holding ? "gui.gate.holding" : "gui.gate.open")
                    .style(holding ? ChatFormatting.GOLD : ChatFormatting.GREEN).forGoggles(tooltip, 1);
        return true;
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writeSettings(tag, registries);
        tag.putBoolean("Holding", holding);
    }

    private void writeSettings(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Filters", filters.serializeNBT(registries));
        tag.putByte("Sense", (byte) sense.ordinal());
        tag.putByte("Hold", (byte) hold.ordinal());
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        writeSettings(tag, registries);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Filters"))
            filters.deserializeNBT(registries, tag.getCompound("Filters"));
        sense = tag.contains("Sense") ? Sense.byId(tag.getByte("Sense")) : Sense.PASSING;
        hold = Hold.byId(tag.getByte("Hold"));
        holding = tag.getBoolean("Holding");
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GatePipeMenu(ModMenus.GATE_PIPE.get(), id, inventory, this);
    }
}
