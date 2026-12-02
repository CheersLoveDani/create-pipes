package io.github.cheerslovedani.createpipes.pipe;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.config.PipesConfig;
import io.github.cheerslovedani.createpipes.logic.Routing;
import io.github.cheerslovedani.createpipes.logistics.PipeLogistics;
import io.github.cheerslovedani.createpipes.logistics.PipeRoutes;
import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.net.PipeSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The items inside one pipe segment and everything that happens to them: moving, routing, handing
 * over to the next segment or inventory, bouncing and dropping.
 *
 * <p>The same class runs on both sides. The server decides; the client only replays movement from
 * the single "item entered" message it gets per item and segment (see {@link PipeSync}).
 */
public final class PipeTransport {
    /** Persistent-data key stamped on items a pipe drops, so obsidian pipes ignore them for a while. */
    public static final String DROPPED_TAG = "createpipes:dropped_at";
    /** How long a client keeps an item at the end of a segment waiting for the hand-over. */
    private static final int CLIENT_GRACE_TICKS = 20;
    private static final Direction[] DIRECTIONS = Direction.values();

    private final BlockEntity be;
    private final PipeHost host;
    private final PipeType type;
    private final ArrayList<TravellingItem> items = new ArrayList<>(2);
    /** True while this transport is in {@link PipeTicker}'s list. */
    boolean active;
    @Nullable
    private BlockCapabilityCache<IItemHandler, Direction>[] inventories;

    public <T extends BlockEntity & PipeHost> PipeTransport(T owner) {
        this.be = owner;
        this.host = owner;
        this.type = owner.pipeType();
    }

    public BlockEntity blockEntity() {
        return be;
    }

    public List<TravellingItem> items() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Whether the pipe ticker is currently ticking this pipe. Idle pipes are not. */
    public boolean isActive() {
        return active;
    }

    /** Whether one more stack fits. Full pipes refuse, which makes the sender bounce the item. */
    public boolean canAccept() {
        return items.size() < PipesConfig.maxStacksPerPipe;
    }

    /** Call when the block entity is added to a level, so stored items start moving again. */
    public void onLoad() {
        if (!items.isEmpty())
            PipeTicker.activate(this);
    }

    // ------------------------------------------------------------------ server: open pipes

    /**
     * Takes (part of) the stack at the given index out of the pipe, the way a Mechanical Arm does
     * with a copper pipe. Server only.
     */
    public ItemStack take(int index, int amount, boolean simulate) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || index < 0 || index >= items.size() || amount <= 0)
            return ItemStack.EMPTY;
        TravellingItem item = items.get(index);
        if (simulate)
            return item.stack.copyWithCount(Math.min(amount, item.stack.getCount()));
        ItemStack taken = item.stack.split(amount);
        if (item.stack.isEmpty())
            items.remove(index);
        markUnsaved(level);
        // Clients only ever hear of items entering, so resend what is left.
        BlockState state = be.getBlockState();
        level.sendBlockUpdated(be.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        return taken;
    }

    /** The side something dropped in from outside comes from: the top if it is free. */
    public Direction openSide() {
        BlockState state = be.getBlockState();
        if (!ItemPipeBlock.isConnected(state, Direction.UP))
            return Direction.UP;
        for (Direction side : DIRECTIONS)
            if (!ItemPipeBlock.isConnected(state, side))
                return side;
        return Direction.UP;
    }

    // ------------------------------------------------------------------ server: entering

    /**
     * Puts an item into this pipe. Server only.
     *
     * @param from  the side of this pipe the item enters through
     * @param carry progress left over from the previous segment, so fast items do not stutter
     */
    public void insert(TravellingItem item, Direction from, float carry) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || item.stack.isEmpty())
            return;
        item.input = from;
        item.speed = host.entrySpeed(item, SpeedRules.onEnter(type, item.speed));
        item.progress = Math.max(0f, Math.min(carry, 0.45f));
        item.centreDone = false;
        item.waitTicks = 0;
        item.skipTick = level.getGameTime();
        resolveOutput(item, level);
        items.add(item);
        markUnsaved(level);
        PipeTicker.activate(this);
        PipeSync.queue(level, be.getBlockPos(), item);
    }

    /**
     * Puts an item into the middle of this pipe, as if it had appeared there: it leaves through any
     * connected side. Server only.
     */
    public void insertAtCentre(TravellingItem item) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || item.stack.isEmpty())
            return;
        item.input = openSide();
        item.speed = host.entrySpeed(item, SpeedRules.onEnter(type, item.speed));
        item.progress = 0.5f;
        item.centreDone = true;
        item.waitTicks = 0;
        item.deadEnds = 0;
        item.skipTick = level.getGameTime();
        resolveOutput(item, level);
        if (item.output == null && ItemPipeBlock.isConnected(be.getBlockState(), item.input))
            item.output = item.input; // every side is joined: it may leave through any of them
        items.add(item);
        markUnsaved(level);
        PipeTicker.activate(this);
        PipeSync.queue(level, be.getBlockPos(), item);
    }

    /** Chooses where the item will leave: a random side among those that can take it. */
    private void resolveOutput(TravellingItem item, Level level) {
        BlockState state = be.getBlockState();
        BlockPos pos = be.getBlockPos();
        boolean arrivedHere = false;
        if (!item.centreDone && host.takesAtCentre(item)) {
            item.output = null; // see PipeHost.atCentre
            return;
        }
        if (item.destination != null) {
            // In a logistics pipe an addressed item takes the way to its destination and ignores
            // what the pipe would otherwise do with it. If the next pipe is full it goes wherever
            // there is room and finds its way again from there. Other pipes know nothing of
            // addresses: there it goes where any item would, and keeps its address.
            if (item.destination.equals(pos)) {
                if (host.absorbsArrivals()) {
                    item.output = null; // taken in at the centre, see passCentre
                    return;
                }
                item.destination = null;
                arrivedHere = true;
                host.arrived(item);
            } else if (type.knowsRoutes()) {
                if (!item.centreDone && PipeRoutes.jump(level, pos, item.destination) != null) {
                    item.output = null; // sent on from the centre, see PipeHost.atCentre
                    return;
                }
                Direction way = PipeRoutes.next(level, pos, item.destination);
                if (way == null)
                    item.destination = null; // no way there any more
                else if (level.getBlockEntity(pos.relative(way)) instanceof PipeHost next
                        && next.transport().canAccept()) {
                    item.output = way;
                    return;
                }
            }
        }
        // A loose item at a logistics pipe is sent to whoever wants it, if anyone does.
        if (item.destination == null && !arrivedHere && type.isLogistics() && sendHome(item, level, pos))
            return;
        int candidates = 0;
        int inventorySides = 0;
        boolean inventoryFull = false;
        for (Direction side : DIRECTIONS) {
            if (side == item.input || !ItemPipeBlock.isConnected(state, side))
                continue;
            BlockPos target = pos.relative(side);
            if (!level.isLoaded(target))
                continue;
            if (level.getBlockEntity(target) instanceof PipeHost other) {
                if (other.transport().canAccept())
                    candidates |= 1 << side.get3DDataValue();
                continue;
            }
            IItemHandler handler = inventory(side);
            if (handler != null && accepts(handler, item.stack)) {
                candidates |= 1 << side.get3DDataValue();
                inventorySides |= 1 << side.get3DDataValue();
            } else if (handler != null) {
                inventoryFull = true;
            }
        }
        if (arrivedHere && type == PipeType.REQUEST && inventorySides == 0 && !inventoryFull) {
            item.output = null; // nothing to put it in: it drops out here, where it was ordered
            return;
        }
        candidates = host.filterOutputs(item, candidates, inventorySides);
        if (candidates == 0 && arrivedHere && sendHome(item, level, pos))
            return; // what it was sent to has no room: off to a sink instead
        if (candidates == 0) {
            // An inventory that is there but has no room sends the item back the way it came, as
            // often as it takes: a full depot or chest backs the line up, it does not spill it.
            boolean back = inventoryFull && ItemPipeBlock.isConnected(state, item.input) || mayTurnBack(item, state);
            item.output = back ? item.input : null;
            return;
        }
        RandomSource random = level.random;
        int count = Integer.bitCount(candidates);
        item.output = DIRECTIONS[Routing.nth(candidates, count == 1 ? 0 : random.nextInt(count))];
    }

    /** Addresses a loose item to whoever in the network wants it. False if nobody does, or it cannot set off. */
    private boolean sendHome(TravellingItem item, Level level, BlockPos pos) {
        BlockPos home = PipeLogistics.home(level, pos, item.stack);
        if (home == null || home.equals(pos))
            return false;
        item.destination = home;
        Direction way = PipeRoutes.next(level, pos, home);
        if (way == null || !(level.getBlockEntity(pos.relative(way)) instanceof PipeHost next)
                || !next.transport().canAccept())
            return false; // keeps its address and finds the way from the next pipe
        item.output = way;
        return true;
    }

    /**
     * Nowhere to go: iron, clay and daizuli pipes always send the item back the way it came. Other
     * pipes do so once per item (if configured), so a backed-up line returns its items to where
     * they came from instead of spilling them, while an item that is truly stuck still drops.
     */
    private boolean mayTurnBack(TravellingItem item, BlockState state) {
        if (!ItemPipeBlock.isConnected(state, item.input))
            return false;
        if (type.allowsBounce())
            return true;
        if (!PipesConfig.bounceWhenBlocked || item.deadEnds > 0)
            return false;
        item.deadEnds++;
        return true;
    }

    private static boolean accepts(IItemHandler handler, ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(handler, stack, true).getCount() < stack.getCount();
    }

    /** The inventory next to this pipe on the given side, or null. Server only. */
    @Nullable
    @SuppressWarnings("unchecked")
    public IItemHandler inventory(Direction side) {
        if (!(be.getLevel() instanceof ServerLevel level))
            return null;
        if (inventories == null)
            inventories = new BlockCapabilityCache[6];
        int index = side.get3DDataValue();
        BlockCapabilityCache<IItemHandler, Direction> cache = inventories[index];
        if (cache == null) {
            // The validity check lets the level forget this cache once the pipe is gone.
            cache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level,
                    be.getBlockPos().relative(side), side.getOpposite(), () -> !be.isRemoved(), () -> {
                    });
            inventories[index] = cache;
        }
        return cache.getCapability();
    }

    // ------------------------------------------------------------------ ticking

    /** Moves every item one tick. Called by {@link PipeTicker}; public for tests. */
    public void tick(long gameTime, boolean client) {
        Level level = be.getLevel();
        if (level == null)
            return;
        float multiplier = PipesConfig.speedMultiplier;
        for (int i = items.size() - 1; i >= 0; i--) {
            TravellingItem item = items.get(i);
            if (item.skipTick == gameTime)
                continue;
            item.progress += item.speed * multiplier;
            if (!item.centreDone && item.progress >= 0.5f) {
                PipeHost.Centre centre = host.atCentre(item);
                if (centre == PipeHost.Centre.HOLD) {
                    item.progress = 0.5f; // waits here; asked again next tick
                    item.held = true;
                    continue;
                }
                if (centre == PipeHost.Centre.TAKEN) {
                    remove(i, level, client);
                    continue;
                }
                item.centreDone = true;
                if (!client && (item.held || item.output == null && type == PipeType.TELEPORT)) {
                    // It waited here, or was to be sent on from the centre and was not: what was
                    // true when it came in may not be now, so it finds its way out afresh.
                    item.held = false;
                    resolveOutput(item, level);
                    PipeSync.queue(level, be.getBlockPos(), item);
                }
                if (!passCentre(item, level, client)) {
                    remove(i, level, client);
                    continue;
                }
            }
            if (item.progress < 1f)
                continue;
            if (client) {
                // Into a pipe: wait for the message that the next segment took over (or that the
                // item bounced). Into anything else no message follows, so the item is gone now.
                item.progress = 1f;
                if (++item.waitTicks > CLIENT_GRACE_TICKS || !handsOverToPipe(item, level))
                    remove(i, level, true);
            } else if (arrive(item, level)) {
                remove(i, level, false);
            } else if (item.progress > 1f) {
                item.progress = 1f; // held: the next chunk is not loaded yet
            }
        }
    }

    private boolean handsOverToPipe(TravellingItem item, Level level) {
        return item.output != null
                && level.getBlockEntity(be.getBlockPos().relative(item.output)) instanceof PipeHost;
    }

    private void remove(int index, Level level, boolean client) {
        int last = items.size() - 1;
        if (index != last)
            items.set(index, items.get(last));
        items.remove(last);
        if (!client)
            markUnsaved(level);
    }

    /** @return false if the item ends its journey at the centre */
    private boolean passCentre(TravellingItem item, Level level, boolean client) {
        if (type == PipeType.VOID)
            return false;
        if (type == PipeType.LAPIS)
            item.colour = (byte) be.getBlockState().getValue(ItemPipeBlock.COLOR).getId();
        if (!client && item.destination != null && item.destination.equals(be.getBlockPos())
                && host.absorbsArrivals()) {
            host.arrived(item);
            return false;
        }
        if (item.output == null) {
            if (!client && !host.deadEnd(item))
                drop(item, level, 0f, item.input.getOpposite());
            return false;
        }
        return true;
    }

    /** @return true if the item has left this pipe */
    private boolean arrive(TravellingItem item, Level level) {
        Direction out = item.output;
        if (out == null)
            return true;
        BlockPos target = be.getBlockPos().relative(out);
        if (!level.isLoaded(target))
            return false;
        if (!ItemPipeBlock.isConnected(be.getBlockState(), out)) {
            drop(item, level, 0.5f, out); // whatever was there is gone
            return true;
        }
        if (level.getBlockEntity(target) instanceof PipeHost other) {
            PipeTransport next = other.transport();
            if (next.canAccept()) {
                next.insert(item, out.getOpposite(), item.progress - 1f);
                return true;
            }
            bounce(item, level);
            return false;
        }
        IItemHandler handler = inventory(out);
        if (handler == null) {
            drop(item, level, 0.5f, out);
            return true;
        }
        ItemStack rest = ItemHandlerHelper.insertItemStacked(handler, item.stack, false);
        if (rest.isEmpty())
            return true;
        item.stack = rest;
        bounce(item, level);
        return false;
    }

    /** Turns the item round at the end it could not leave through and routes it again. */
    private void bounce(TravellingItem item, Level level) {
        item.input = item.output;
        item.progress = 0f;
        item.centreDone = false;
        item.speed = SpeedRules.onEnter(type, item.speed);
        item.skipTick = level.getGameTime();
        resolveOutput(item, level);
        markUnsaved(level);
        PipeSync.queue(level, be.getBlockPos(), item);
    }

    // ------------------------------------------------------------------ dropping

    /** Half the width of an item entity plus a little, so it never starts inside the pipe. */
    private static final float ENTITY_CLEARANCE = 0.15f;

    /**
     * Throws the item out of the pipe as an entity, along {@code direction}.
     *
     * <p>The entity must start outside the pipe's own shape. One that starts inside it is pushed
     * out by the game through the nearest free side, which made items pop out sideways.
     *
     * @param distance how far from the centre the item was when it left: 0 at the centre, 0.5 at
     *                 the end of an arm
     */
    private void drop(TravellingItem item, Level level, float distance, Direction direction) {
        BlockPos pos = be.getBlockPos();
        // Past the core (a quarter block from the centre) or past the end of the arm.
        // Geared pipes have both arms whether or not anything is connected to them.
        BlockState state = be.getBlockState();
        boolean arm = type.isKinetic() ? state.getValue(ItemPipeBlock.FACING).getAxis() == direction.getAxis()
                : distance > 0f && ItemPipeBlock.isConnected(state, direction);
        float out = (arm ? 0.5f : 0.25f) + ENTITY_CLEARANCE;
        double x = pos.getX() + 0.5 + direction.getStepX() * out;
        double y = pos.getY() + 0.5 - 0.125 + direction.getStepY() * out;
        double z = pos.getZ() + 0.5 + direction.getStepZ() * out;
        ItemEntity entity = new ItemEntity(level, x, y, z, item.stack);
        // Straight on, gently: enough to clear the pipe, not enough to overshoot a belt below it.
        double push = direction.getAxis().isVertical() ? 0 : Math.min(0.12, item.speed * 2);
        entity.setDeltaMovement(direction.getStepX() * push, 0, direction.getStepZ() * push);
        entity.setDefaultPickUpDelay();
        entity.getPersistentData().putLong(DROPPED_TAG, level.getGameTime());
        level.addFreshEntity(entity);
    }

    /** Empties the pipe into the world, for when the block is broken. */
    public void dropAll() {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) {
            items.clear();
            return;
        }
        BlockPos pos = be.getBlockPos();
        for (TravellingItem item : items) {
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, item.stack);
            entity.setDefaultPickUpDelay();
            entity.getPersistentData().putLong(DROPPED_TAG, level.getGameTime());
            level.addFreshEntity(entity);
        }
        items.clear();
    }

    /** Marks the chunk as needing a save without the comparator updates of {@code setChanged()}. */
    private void markUnsaved(Level level) {
        level.blockEntityChanged(be.getBlockPos());
    }

    // ------------------------------------------------------------------ client

    /** Client: an item entered (or bounced inside) this pipe. */
    public void clientAdd(TravellingItem item) {
        Level level = be.getLevel();
        if (level == null)
            return;
        // The copy that was waiting at the end of the previous segment (or at the end of this
        // one, for a bounce) has now been taken over by this one.
        removeWaiting(item.input, item.stack);
        if (level.getBlockEntity(be.getBlockPos().relative(item.input)) instanceof PipeHost previous)
            previous.transport().removeWaiting(item.input.getOpposite(), item.stack);
        item.skipTick = level.getGameTime();
        items.add(item);
        PipeTicker.activate(this);
    }

    private void removeWaiting(Direction output, ItemStack stack) {
        for (int i = 0; i < items.size(); i++) {
            TravellingItem item = items.get(i);
            if (item.progress >= 1f && item.output == output && ItemStack.isSameItem(item.stack, stack)) {
                items.remove(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ saving

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (items.isEmpty())
            return;
        ListTag list = new ListTag();
        for (TravellingItem item : items)
            if (!item.stack.isEmpty())
                list.add(item.save(registries));
        tag.put("PipeItems", list);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        items.clear();
        ListTag list = tag.getList("PipeItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            TravellingItem item = TravellingItem.load(list.getCompound(i), registries);
            if (item != null)
                items.add(item);
        }
        if (be.getLevel() != null)
            onLoad();
    }
}
