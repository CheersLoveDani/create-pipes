package io.github.cheerslovedani.createpipes.blockentity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ExtractionTier;
import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.block.PipeStatus;
import io.github.cheerslovedani.createpipes.item.ModuleItem;
import io.github.cheerslovedani.createpipes.logic.Routing;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.PipeRoutes;
import io.github.cheerslovedani.createpipes.menu.LogisticsPipeMenu;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Every logistics pipe shares this class. The plain one only knows the way; the request pipe is
 * where orders arrive; the others:
 *
 * <ul>
 * <li><b>Provider</b>: keeps a queue of items it has promised and sends them as its pipe has room.
 * <li><b>Sink</b>: nine filters; loose items in the network that match are sent here. No filter
 * at all makes it the place for everything nobody else wants.
 * <li><b>Supplier</b>: nine filters with amounts; orders whatever its inventory is short of.
 * <li><b>Crafting</b>: nine inputs with amounts and one output. Feeds the machine next to it and
 * sends on what the machine makes to whoever ordered it.
 * </ul>
 */
public class LogisticsPipeBlockEntity extends PipeBlockEntity implements MenuProvider {
    public static final int INPUTS = 9;
    /** Slot of the crafting pipe's output. */
    public static final int OUTPUT = 9;
    /** First of the crafting pipe's by-product slots: other things each craft leaves behind. */
    public static final int BYPRODUCT = 10;
    public static final int BYPRODUCTS = 2;
    /** Every filter slot there is; no pipe uses them all. */
    public static final int SLOTS = BYPRODUCT + BYPRODUCTS;
    /** The inputs from this slot on go to the satellite, if the crafting pipe has one. */
    public static final int SATELLITE_INPUTS = 6;
    public static final int MAX_SATELLITE = 9;
    public static final int MODULES = 4;
    public static final int MAX_AMOUNT = 1728;
    private static final Direction[] DIRECTIONS = Direction.values();
    /** Supplier: how long to wait for ordered items before assuming they were lost, in ticks. */
    private static final int PENDING_TIMEOUT = 1200;

    /** Something owed: by a provider from its stock, by a crafting pipe from its machine. */
    public static final class Order {
        public final ItemStack item;
        public int count;
        public final BlockPos destination;
        int idle;

        Order(ItemStack item, int count, BlockPos destination) {
            this.item = item.copyWithCount(1);
            this.count = count;
            this.destination = destination.immutable();
        }
    }

    private final PipeFilters filters = new PipeFilters(SLOTS, this::setChanged);
    private final int[] amounts = new int[SLOTS];
    /** Chassis: the module cards. */
    private final ItemStackHandler modules = new ItemStackHandler(MODULES) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof ModuleItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** Sink: a {@link SinkMode}. Firewall: 0 lets the listed items through, 1 everything else. */
    private int mode;
    /** Satellite: its number. Crafting: the number of the satellite its last row of inputs goes to. 0 is none. */
    private int satellite;
    private final List<Order> orders = new ArrayList<>();
    /** Arrived items waiting for room in the inventory next to the pipe. */
    private final List<ItemStack> buffer = new ArrayList<>();
    /** Supplier: ordered and not yet arrived, per filter slot. */
    private final int[] pending = new int[INPUTS];
    private long lastProgress;
    private int ticks;

    /** What is wrong with a pipe whose lamps blink red. */
    public enum Fault {
        NONE, NO_INVENTORY, NO_RECIPE, STALLED, SHORT, FULL, UNMET, NO_SATELLITE, NO_MODULES;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** A crafting pipe whose machine has done nothing for this long counts as stalled, in ticks. */
    private static final int STALL_TIME = 1200;
    private Fault fault = Fault.NONE;
    /** Speed a precision booster on the network gives every item entering this pipe; 0 without one. */
    private float boost;
    private long troubleUntil;
    private long activeUntil;
    private long progressAt;
    /** Request pipe: ordered and not yet here. */
    private int awaiting;
    /** Supplier: something it should stock cannot be had. */
    private boolean lacking;

    public LogisticsPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        Arrays.fill(amounts, 1);
    }

    public PipeFilters filters() {
        return filters;
    }

    public int amount(int slot) {
        return amounts[slot];
    }

    public void setAmount(int slot, int amount) {
        if (slot < 0 || slot >= amounts.length)
            return;
        amounts[slot] = Math.max(1, Math.min(amount, slot == OUTPUT || pipeType() == PipeType.CRAFTING ? 64 : MAX_AMOUNT));
        setChanged();
    }

    /** Sets a filter and its amount in one go. */
    public void setFilter(int slot, ItemStack stack, int amount) {
        filters.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        setAmount(slot, amount);
    }

    public ItemStackHandler modules() {
        return modules;
    }

    public boolean hasModule(ModuleItem.Kind kind) {
        if (pipeType() != PipeType.CHASSIS)
            return false;
        for (int slot = 0; slot < MODULES; slot++)
            if (modules.getStackInSlot(slot).getItem() instanceof ModuleItem module && module.kind() == kind)
                return true;
        return false;
    }

    /** Whether this pipe offers what is in the inventories next to it. */
    public boolean provides() {
        return pipeType() == PipeType.PROVIDER || hasModule(ModuleItem.Kind.PROVIDER);
    }

    /** Whether this pipe takes in loose items at all. */
    public boolean sinks() {
        return pipeType() == PipeType.SINK || hasModule(ModuleItem.Kind.SINK)
                || hasModule(ModuleItem.Kind.POLYMORPHIC) || hasModule(ModuleItem.Kind.MOD);
    }

    public int mode() {
        return mode;
    }

    public void setMode(int value) {
        mode = Math.floorMod(value, pipeType() == PipeType.SINK ? SinkMode.values().length : 2);
        setChanged();
        PipeRoutes.changed();
    }

    public int satellite() {
        return satellite;
    }

    public void setSatellite(int value) {
        satellite = Math.floorMod(value, MAX_SATELLITE + 1);
        setChanged();
    }

    public List<Order> orders() {
        return orders;
    }

    public List<ItemStack> buffer() {
        return buffer;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    /** The inventory on that side, if it is one this pipe works with: connected and not a pipe. */
    @Nullable
    private IItemHandler machine(Direction side) {
        if (level == null || !ItemPipeBlock.isConnected(getBlockState(), side)
                || level.getBlockEntity(worldPosition.relative(side)) instanceof PipeHost)
            return null;
        return transport().inventory(side);
    }

    private boolean hasOnwardPipe() {
        for (Direction side : DIRECTIONS)
            if (ItemPipeBlock.isConnected(getBlockState(), side)
                    && level.getBlockEntity(worldPosition.relative(side)) instanceof PipeHost)
                return true;
        return false;
    }

    /** How many of the item lie in the inventories next to this pipe. */
    public int held(ItemStack wanted) {
        int count = 0;
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (same(stack, wanted))
                    count += stack.getCount();
            }
        }
        return count;
    }

    public int owed(ItemStack wanted) {
        int count = 0;
        for (Order order : orders)
            if (same(order.item, wanted))
                count += order.count;
        return count;
    }

    public void addOrder(ItemStack item, int count, BlockPos destination) {
        if (count <= 0 || item.isEmpty())
            return;
        for (Order order : orders)
            if (same(order.item, item) && order.destination.equals(destination)) {
                order.count += count;
                setChanged();
                return;
            }
        if (orders.isEmpty() && level != null)
            progressAt = level.getGameTime();
        orders.add(new Order(item, count, destination));
        setChanged();
    }

    // ------------------------------------------------------------------ ticking

    public void serverTick() {
        if (level == null)
            return;
        ticks++;
        if ((ticks + (int) (worldPosition.asLong() & 15)) % 20 == 0)
            refreshStatus();
        if (provides() && (ticks & 1) == 0)
            tickProvider();
        if (pipeType() == PipeType.CHASSIS && ticks % 10 == 0 && hasModule(ModuleItem.Kind.EXTRACTOR))
            tickExtractor();
        switch (pipeType()) {
            case SATELLITE -> {
                if ((ticks & 3) == 0)
                    pushBuffer();
            }
            case CRAFTING -> {
                if ((ticks & 3) == 0) {
                    pushBuffer();
                    tickCrafting();
                }
            }
            case SUPPLIER -> {
                if ((ticks & 3) == 0)
                    pushBuffer();
                if (ticks % 40 == 0)
                    tickSupplier();
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ lamps

    public Fault fault() {
        return fault;
    }

    public float boost() {
        return boost;
    }

    public PipeStatus status() {
        BlockState state = getBlockState();
        return state.hasProperty(ItemPipeBlock.STATUS) ? state.getValue(ItemPipeBlock.STATUS) : PipeStatus.OFF;
    }

    /** A sink that matches an item had no room for it. */
    public void refused() {
        if (level != null)
            troubleUntil = level.getGameTime() + 100;
    }

    /** Request pipe: an order was placed here, and either everything is on its way or nothing is. */
    public void ordered(int amount, boolean met) {
        if (level == null)
            return;
        long now = level.getGameTime();
        if (met) {
            awaiting += amount;
            progressAt = now;
            troubleUntil = 0;
        } else {
            troubleUntil = now + 100;
        }
        refreshStatus();
    }

    private boolean hasInventory() {
        for (Direction side : DIRECTIONS)
            if (machine(side) != null)
                return true;
        return false;
    }

    /** Whether any other logistics pipe is joined to this one. */
    private boolean linked() {
        for (PipeType type : PipeType.values()) {
            if (!type.isLogistics())
                continue;
            for (BlockPos other : PipeRoutes.connected(level, worldPosition, type))
                if (!other.equals(worldPosition))
                    return true;
        }
        return false;
    }

    private float networkBoost() {
        float best = 0;
        for (BlockPos pos : PipeRoutes.connected(level, worldPosition, PipeType.BOOSTER))
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BoosterPipeBlockEntity booster
                    && booster.tier() == ExtractionTier.PRECISION)
                best = Math.max(best, booster.boostSpeed());
        return best;
    }

    /** Works out what the lamps should show and what a booster on the network gives. Runs once a second. */
    public void refreshStatus() {
        if (level == null || level.isClientSide)
            return;
        long now = level.getGameTime();
        if (progressAt == 0)
            progressAt = now;
        boolean inventory = hasInventory();
        Fault found = Fault.NONE;
        boolean active = now < activeUntil || !transport().isEmpty();
        switch (pipeType()) {
            case PROVIDER -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                active |= !orders.isEmpty();
            }
            case SINK -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                else if (now < troubleUntil)
                    found = Fault.FULL;
            }
            case SUPPLIER -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                else if (lacking)
                    found = Fault.SHORT;
                active |= !buffer.isEmpty();
                for (int count : pending)
                    active |= count > 0;
            }
            case SATELLITE -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                active |= !buffer.isEmpty();
            }
            case CHASSIS -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                else if (!provides() && !sinks() && !hasModule(ModuleItem.Kind.EXTRACTOR))
                    found = Fault.NO_MODULES;
                else if (now < troubleUntil)
                    found = Fault.FULL;
                active |= !orders.isEmpty();
            }
            case CRAFTING -> {
                if (!inventory)
                    found = Fault.NO_INVENTORY;
                else if (!hasRecipe())
                    found = Fault.NO_RECIPE;
                else if (usesSatellite() && satellitePos() == null)
                    found = Fault.NO_SATELLITE;
                else if (!orders.isEmpty() && now - progressAt > STALL_TIME)
                    found = Fault.STALLED;
                active |= !orders.isEmpty() || !buffer.isEmpty();
            }
            case REQUEST -> {
                if (now < troubleUntil)
                    found = Fault.UNMET;
                if (awaiting > 0 && now - progressAt > PENDING_TIMEOUT)
                    awaiting = 0;
                active |= awaiting > 0;
            }
            default -> {
            }
        }
        float speed = networkBoost();
        PipeStatus status = !linked() ? PipeStatus.OFF : found != Fault.NONE ? PipeStatus.FAULT
                : active ? PipeStatus.ACTIVE : PipeStatus.LINKED;
        boolean changed = found != fault || speed != boost;
        fault = found;
        boost = speed;
        BlockState state = getBlockState();
        if (state.hasProperty(ItemPipeBlock.STATUS) && state.getValue(ItemPipeBlock.STATUS) != status)
            level.setBlock(worldPosition, state.setValue(ItemPipeBlock.STATUS, status),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (changed)
            sendData();
    }

    /** Items entering a logistics pipe pick up the speed of a precision booster on its network. */
    @Override
    public float entrySpeed(TravellingItem item, float speed) {
        if (level != null)
            activeUntil = level.getGameTime() + 30; // the lamps run for a moment after anything passes
        // Never slower than an extractor sends things off: what a machine or a hopper pushes into a
        // logistics pipe would otherwise crawl the whole way to whoever ordered it.
        return Math.max(Math.max(speed, boost), io.github.cheerslovedani.createpipes.logic.SpeedRules.EXTRACTION_SPEED);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        PipeStatus status = status();
        PipeGoggles.lang().translate("goggles.logistics").forGoggles(tooltip);
        PipeGoggles.lang().translate("goggles.status." + status.getSerializedName())
                .style(switch (status) {
                    case OFF -> ChatFormatting.DARK_GRAY;
                    case LINKED -> ChatFormatting.GREEN;
                    case ACTIVE -> ChatFormatting.WHITE;
                    case FAULT -> ChatFormatting.RED;
                }).forGoggles(tooltip, 1);
        if (fault != Fault.NONE)
            PipeGoggles.lang().translate("goggles.fault." + fault.key()).style(ChatFormatting.RED).forGoggles(tooltip, 1);
        if (boost > 0)
            PipeGoggles.lang().translate("goggles.boosted", String.format("%.1f", boost * 20f))
                    .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        return true;
    }

    // ------------------------------------------------------------------ provider

    /** Adds everything this provider can still give away to {@code totals}. */
    public void addStock(List<ItemStack> totals, Predicate<ItemStack> allowed) {
        List<ItemStack> mine = new ArrayList<>();
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.extractItem(slot, Integer.MAX_VALUE, true);
                if (!stack.isEmpty())
                    PipeLogistics.add(mine, stack, stack.getCount());
            }
        }
        for (ItemStack stack : mine) {
            int free = stack.getCount() - owed(stack);
            if (free > 0 && allowed.test(stack))
                PipeLogistics.add(totals, stack, free);
        }
    }

    /** What this provider has of the item and has not promised to anyone yet. */
    public int free(ItemStack wanted) {
        int count = 0;
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.extractItem(slot, Integer.MAX_VALUE, true);
                if (same(stack, wanted))
                    count += stack.getCount();
            }
        }
        return Math.max(0, count - owed(wanted));
    }

    private void tickProvider() {
        if (orders.isEmpty())
            return;
        for (Iterator<Order> iterator = orders.iterator(); iterator.hasNext();) {
            Order order = iterator.next();
            if (!PipeRoutes.reaches(level, worldPosition, order.destination)) {
                iterator.remove(); // the way there is gone: the items stay where they are
                setChanged();
                continue;
            }
            if (!transport().canAccept())
                return;
            if (send(order)) {
                if (order.count <= 0)
                    iterator.remove();
                setChanged();
                return;
            }
            // Promised but no longer there: someone else took it.
            if (++order.idle > 200) {
                iterator.remove();
                setChanged();
            }
        }
    }

    private boolean send(Order order) {
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                int amount = Math.min(order.count, order.item.getMaxStackSize());
                if (!same(handler.extractItem(slot, amount, true), order.item))
                    continue;
                ItemStack taken = handler.extractItem(slot, amount, false);
                if (taken.isEmpty())
                    continue;
                order.count -= taken.getCount();
                order.idle = 0;
                TravellingItem item = new TravellingItem(taken, SpeedRules.EXTRACTION_SPEED);
                item.destination = order.destination;
                transport().insert(item, side, 0f);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ sink

    private boolean hasNoFilters() {
        for (int slot = 0; slot < INPUTS; slot++)
            if (!filters.getStackInSlot(slot).isEmpty())
                return false;
        return true;
    }

    /** A sink that lists no items is the place for everything nobody else wants. */
    public boolean isDefaultSink() {
        if (pipeType() == PipeType.CHASSIS)
            return hasModule(ModuleItem.Kind.SINK) && hasNoFilters();
        return pipeType() == PipeType.SINK && mode == SinkMode.ITEMS.ordinal() && hasNoFilters();
    }

    /** Whether this sink is for this item in particular. */
    public boolean sinkMatches(ItemStack stack) {
        if (pipeType() == PipeType.CHASSIS)
            return hasModule(ModuleItem.Kind.SINK) && SinkMode.ITEMS.matches(this, stack)
                    || hasModule(ModuleItem.Kind.POLYMORPHIC) && SinkMode.CONTENTS.matches(this, stack)
                    || hasModule(ModuleItem.Kind.MOD) && SinkMode.MODS.matches(this, stack);
        return pipeType() == PipeType.SINK && SinkMode.byId(mode).matches(this, stack);
    }

    /** How a sink decides what belongs in it. */
    public enum SinkMode {
        /** The items its filters list. */
        ITEMS,
        /** Whatever kinds of item its inventory already holds. */
        CONTENTS,
        /** Anything from the mods its filters' items come from. */
        MODS;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static SinkMode byId(int id) {
            return values()[Math.floorMod(id, values().length)];
        }

        boolean matches(LogisticsPipeBlockEntity pipe, ItemStack stack) {
            return switch (this) {
                case ITEMS -> pipe.filters.anyMatches(0, INPUTS, stack, pipe.level);
                case CONTENTS -> pipe.holdsKind(stack);
                case MODS -> {
                    String mod = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
                    for (int slot = 0; slot < INPUTS; slot++) {
                        ItemStack filter = pipe.filters.getStackInSlot(slot);
                        if (!filter.isEmpty() && BuiltInRegistries.ITEM.getKey(filter.getItem()).getNamespace().equals(mod))
                            yield true;
                    }
                    yield false;
                }
            };
        }
    }

    /** Whether an inventory next to this pipe holds this kind of item, whatever its components. */
    private boolean holdsKind(ItemStack wanted) {
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++)
                if (ItemStack.isSameItem(handler.getStackInSlot(slot), wanted))
                    return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ firewall

    /** Firewall: whether orders for this item, and loose items of it, may cross. */
    public boolean passes(ItemStack stack) {
        return filters.anyMatches(0, INPUTS, stack, level) == (mode == 0);
    }

    // ------------------------------------------------------------------ chassis: extractor module

    /**
     * Pushes out one stack that some other pipe on the network wants: a sink that lists it, someone
     * waiting for it, or a default sink. What this chassis' own sink modules want stays.
     */
    private void tickExtractor() {
        if (!hasOnwardPipe() || !transport().canAccept())
            return;
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack found = handler.extractItem(slot, 64, true);
                if (found.isEmpty() || owed(found) > 0 || sinks() && (sinkMatches(found) || isDefaultSink()))
                    continue;
                BlockPos home = PipeLogistics.home(level, worldPosition, found);
                if (home == null || home.equals(worldPosition))
                    continue;
                ItemStack taken = handler.extractItem(slot, found.getCount(), false);
                if (taken.isEmpty())
                    continue;
                TravellingItem item = new TravellingItem(taken, SpeedRules.EXTRACTION_SPEED);
                item.destination = home;
                transport().insert(item, side, 0f);
                return;
            }
        }
    }

    public boolean hasRoomFor(ItemStack stack) {
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler != null && ItemHandlerHelper.insertItemStacked(handler, stack, true).getCount() < stack.getCount())
                return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ crafting

    public boolean hasRecipe() {
        if (pipeType() != PipeType.CRAFTING || filters.getStackInSlot(OUTPUT).isEmpty())
            return false;
        for (int slot = 0; slot < INPUTS; slot++)
            if (!filters.getStackInSlot(slot).isEmpty())
                return true;
        return false;
    }

    public ItemStack output() {
        return filters.getStackInSlot(OUTPUT);
    }

    /** The inputs of one craft, same items added up. */
    public List<ItemStack> inputs() {
        return inputs(0, INPUTS);
    }

    private List<ItemStack> inputs(int from, int to) {
        List<ItemStack> inputs = new ArrayList<>();
        for (int slot = from; slot < to; slot++)
            if (!filters.getStackInSlot(slot).isEmpty())
                PipeLogistics.add(inputs, filters.getStackInSlot(slot), amounts[slot]);
        return inputs;
    }

    /** Whether the last row of inputs goes to a satellite pipe instead of this pipe's own machine. */
    public boolean usesSatellite() {
        return pipeType() == PipeType.CRAFTING && satellite > 0 && !inputs(SATELLITE_INPUTS, INPUTS).isEmpty();
    }

    /**
     * How many of an input so many crafts need. Fuel for a furnace is counted by how long it
     * burns, not one piece a craft: one coal smelts eight items.
     */
    public int inputCount(ItemStack input, int crafts) {
        int plain = input.getCount() * crafts;
        int burn = input.getBurnTime(null);
        if (burn <= 0 || level == null)
            return plain;
        boolean other = false;
        for (ItemStack stack : inputs())
            other |= stack.getBurnTime(null) <= 0;
        io.github.cheerslovedani.createpipes.logistics.Machine machine =
                io.github.cheerslovedani.createpipes.logistics.Machine.detect(level, worldPosition);
        if (!other || machine == null || !machine.process().burnsFuel())
            return plain;
        int cook = machine.process() == io.github.cheerslovedani.createpipes.logistics.Machine.Process.SMELTING ? 200 : 100;
        return Math.min(plain, Math.max(1, (crafts * cook + burn - 1) / burn));
    }

    /** What this pipe itself feeds its machine for one craft. */
    public List<ItemStack> ownInputs() {
        return inputs(0, usesSatellite() ? SATELLITE_INPUTS : INPUTS);
    }

    /** What the satellite is sent for one craft. */
    public List<ItemStack> satelliteInputs() {
        return usesSatellite() ? inputs(SATELLITE_INPUTS, INPUTS) : List.of();
    }

    /** The satellite pipe with this crafting pipe's number on the same network, or null. */
    @Nullable
    public BlockPos satellitePos() {
        if (level == null || satellite <= 0)
            return null;
        for (BlockPos pos : PipeRoutes.connected(level, worldPosition, PipeType.SATELLITE))
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe
                    && pipe.satellite == satellite)
                return pos;
        return null;
    }

    /** How many of the item one craft makes: its output, or one of its by-products. 0 if it makes none. */
    public int makes(ItemStack item) {
        if (!hasRecipe())
            return 0;
        if (same(output(), item))
            return amounts[OUTPUT];
        for (int slot = BYPRODUCT; slot < BYPRODUCT + BYPRODUCTS; slot++)
            if (same(filters.getStackInSlot(slot), item))
                return amounts[slot];
        return 0;
    }

    /** Everything one craft makes, the output first. */
    public List<ItemStack> products() {
        List<ItemStack> products = new ArrayList<>();
        if (!hasRecipe())
            return products;
        products.add(output().copyWithCount(amounts[OUTPUT]));
        for (int slot = BYPRODUCT; slot < BYPRODUCT + BYPRODUCTS; slot++)
            if (!filters.getStackInSlot(slot).isEmpty())
                products.add(filters.getStackInSlot(slot).copyWithCount(amounts[slot]));
        return products;
    }

    private boolean isInput(ItemStack stack) {
        for (int slot = 0; slot < INPUTS; slot++)
            if (same(filters.getStackInSlot(slot), stack))
                return true;
        return false;
    }

    /** Finished output lying in the machine that nobody has ordered. */
    public int surplus() {
        return surplus(output());
    }

    /** What lies in the machine of this product and is owed to nobody. */
    public int surplus(ItemStack product) {
        return product.isEmpty() ? 0 : Math.max(0, held(product) - owed(product));
    }

    /**
     * A loose item of this kind turned up in the network, for instance at the end of a belt line
     * this pipe feeds. If someone is waiting for it, it is theirs.
     */
    @Nullable
    public BlockPos claim(ItemStack stack) {
        for (Iterator<Order> iterator = orders.iterator(); iterator.hasNext();) {
            Order order = iterator.next();
            if (!same(order.item, stack))
                continue;
            order.count -= stack.getCount();
            if (order.count <= 0)
                iterator.remove();
            if (level != null)
                progressAt = level.getGameTime();
            setChanged();
            return order.destination;
        }
        return null;
    }

    /**
     * Takes out of the machine what it has made: ordered output goes to whoever ordered it,
     * by-products go wherever loose items go. Inputs and unordered output are left alone.
     */
    private void tickCrafting() {
        if (!hasRecipe() || !hasOnwardPipe() || !transport().canAccept())
            return;
        ItemStack output = output();
        for (Direction side : DIRECTIONS) {
            IItemHandler handler = machine(side);
            if (handler == null)
                continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack found = handler.extractItem(slot, 64, true);
                if (found.isEmpty() || isInput(found))
                    continue;
                Order order = null;
                for (Order candidate : orders)
                    if (same(candidate.item, found)) {
                        order = candidate;
                        break;
                    }
                if (order == null && same(found, output))
                    continue; // kept for the next order; by-products nobody ordered leave as loose items
                ItemStack taken = handler.extractItem(slot, order == null ? found.getCount()
                        : Math.min(found.getCount(), order.count), false);
                if (taken.isEmpty())
                    continue;
                TravellingItem item = new TravellingItem(taken, SpeedRules.EXTRACTION_SPEED);
                if (order != null) {
                    item.destination = order.destination;
                    order.count -= taken.getCount();
                    if (order.count <= 0)
                        orders.remove(order);
                }
                transport().insert(item, side, 0f);
                progressAt = level.getGameTime();
                setChanged();
                return;
            }
        }
    }

    // ------------------------------------------------------------------ supplier

    private void tickSupplier() {
        long now = level.getGameTime();
        boolean waiting = false;
        boolean unmet = false;
        for (int slot = 0; slot < INPUTS; slot++) {
            ItemStack filter = filters.getStackInSlot(slot);
            if (filter.isEmpty()) {
                pending[slot] = 0;
                continue;
            }
            int have = held(filter) + pending[slot];
            for (ItemStack stack : buffer)
                if (same(stack, filter))
                    have += stack.getCount();
            int need = amounts[slot] - have;
            if (need > 0) {
                int sent = PipeLogistics.order(level, worldPosition, filter, need, true).sent();
                if (sent > 0) {
                    pending[slot] += sent;
                    lastProgress = now;
                    setChanged();
                }
                unmet |= sent == 0 && pending[slot] == 0;
            }
            waiting |= pending[slot] > 0;
        }
        lacking = unmet;
        if (waiting && now - lastProgress > PENDING_TIMEOUT) {
            Arrays.fill(pending, 0);
            setChanged();
        }
    }

    // ------------------------------------------------------------------ arrivals

    @Override
    public boolean absorbsArrivals() {
        return pipeType() == PipeType.CRAFTING || pipeType() == PipeType.SUPPLIER || pipeType() == PipeType.SATELLITE;
    }

    @Override
    public void arrived(TravellingItem item) {
        if (level != null) {
            progressAt = level.getGameTime();
            activeUntil = progressAt + 30;
        }
        if (pipeType() == PipeType.REQUEST)
            awaiting = Math.max(0, awaiting - item.stack.getCount());
        if (!absorbsArrivals())
            return;
        if (pipeType() == PipeType.SUPPLIER) {
            for (int slot = 0; slot < INPUTS; slot++)
                if (same(filters.getStackInSlot(slot), item.stack)) {
                    pending[slot] = Math.max(0, pending[slot] - item.stack.getCount());
                    break;
                }
            if (level != null)
                lastProgress = level.getGameTime();
        }
        ItemStack rest = item.stack.copy();
        for (ItemStack stack : buffer) {
            if (rest.isEmpty())
                break;
            if (same(stack, rest)) {
                int moved = Math.min(rest.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                rest.shrink(moved);
            }
        }
        if (!rest.isEmpty())
            buffer.add(rest);
        setChanged();
    }

    private void pushBuffer() {
        if (buffer.isEmpty())
            return;
        for (Iterator<ItemStack> iterator = buffer.iterator(); iterator.hasNext();) {
            ItemStack stack = iterator.next();
            for (Direction side : DIRECTIONS) {
                IItemHandler handler = machine(side);
                if (handler == null)
                    continue;
                // A copy: inventories may keep the very stack they are handed.
                ItemStack rest = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
                stack.setCount(rest.getCount());
                if (stack.isEmpty())
                    break;
            }
            if (stack.isEmpty())
                iterator.remove();
        }
        setChanged();
    }

    /** For when the pipe is broken. */
    public void dropBuffer() {
        if (level == null || level.isClientSide)
            return;
        for (ItemStack stack : buffer)
            Block.popResource(level, worldPosition, stack);
        buffer.clear();
        for (int slot = 0; slot < MODULES; slot++) {
            Block.popResource(level, worldPosition, modules.getStackInSlot(slot));
            modules.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------------ routing

    @Override
    public int filterOutputs(TravellingItem item, int candidates, int inventories) {
        return switch (pipeType()) {
            // Only what a sink is for goes into its inventory.
            case SINK, CHASSIS -> sinks() && (isDefaultSink() || sinkMatches(item.stack))
                    ? Routing.clay(candidates, inventories)
                    : (candidates & ~inventories) != 0 || !provides() ? candidates & ~inventories : candidates;
            // Passing items do not wander into the stock a provider offers.
            case PROVIDER -> (candidates & ~inventories) != 0 ? candidates & ~inventories : candidates;
            // What was ordered goes into the inventory at the request pipe.
            case REQUEST -> Routing.clay(candidates, inventories);
            default -> candidates & ~inventories;
        };
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writeSettings(tag, registries);
        if (clientPacket) {
            tag.putByte("Fault", (byte) fault.ordinal());
            tag.putFloat("Boost", boost);
            return;
        }
        ListTag orderList = new ListTag();
        for (Order order : orders) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", order.item.save(registries));
            entry.putInt("Count", order.count);
            entry.putLong("Dest", order.destination.asLong());
            orderList.add(entry);
        }
        tag.put("Orders", orderList);
        tag.put("Modules", modules.serializeNBT(registries));
        ListTag bufferList = new ListTag();
        for (ItemStack stack : buffer)
            if (!stack.isEmpty())
                bufferList.add(stack.save(registries));
        tag.put("Buffer", bufferList);
        tag.putIntArray("Pending", pending);
    }

    private void writeSettings(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Filters", filters.serializeNBT(registries));
        tag.putIntArray("Amounts", amounts);
        tag.putInt("Mode", mode);
        tag.putInt("Satellite", satellite);
    }

    /** What a schematic keeps: the settings, never items or orders. */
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
        int[] savedAmounts = tag.getIntArray("Amounts");
        for (int i = 0; i < Math.min(savedAmounts.length, amounts.length); i++)
            amounts[i] = Math.max(1, savedAmounts[i]);
        mode = tag.getInt("Mode");
        satellite = tag.getInt("Satellite");
        if (clientPacket) {
            fault = Fault.values()[Math.floorMod(tag.getByte("Fault"), Fault.values().length)];
            boost = tag.getFloat("Boost");
            return;
        }
        if (tag.contains("Modules")) {
            modules.deserializeNBT(registries, tag.getCompound("Modules"));
            if (modules.getSlots() != MODULES)
                modules.setSize(MODULES);
        }
        orders.clear();
        ListTag orderList = tag.getList("Orders", Tag.TAG_COMPOUND);
        for (int i = 0; i < orderList.size(); i++) {
            CompoundTag entry = orderList.getCompound(i);
            ItemStack item = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (!item.isEmpty() && entry.getInt("Count") > 0)
                orders.add(new Order(item, entry.getInt("Count"), BlockPos.of(entry.getLong("Dest"))));
        }
        buffer.clear();
        ListTag bufferList = tag.getList("Buffer", Tag.TAG_COMPOUND);
        for (int i = 0; i < bufferList.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(registries, bufferList.getCompound(i));
            if (!stack.isEmpty())
                buffer.add(stack);
        }
        int[] savedPending = tag.getIntArray("Pending");
        for (int i = 0; i < Math.min(savedPending.length, pending.length); i++)
            pending[i] = savedPending[i];
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LogisticsPipeMenu(ModMenus.LOGISTICS_PIPE.get(), id, inventory, this);
    }
}
