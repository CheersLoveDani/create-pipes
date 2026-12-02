package io.github.cheerslovedani.createpipes.pipe;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * One stack moving through one pipe segment.
 *
 * <p>{@link #progress} runs from 0 (at the face it came in through) over 0.5 (the centre) to 1 (at
 * the face it leaves through). The output side is chosen when the item enters, as in BuildCraft
 * 7.1, so a segment needs to tell clients about an item only once.
 */
public final class TravellingItem {
    public static final byte NO_COLOUR = -1;
    private static final Direction[] DIRECTIONS = Direction.values();

    public ItemStack stack;
    /** Dye colour id painted on by a lapis pipe, or {@link #NO_COLOUR}. */
    public byte colour = NO_COLOUR;
    /** Blocks per tick. */
    public float speed;
    public float progress;
    public Direction input;
    /** Null means nowhere to go: the item drops out at the centre. */
    @Nullable
    public Direction output;
    /** The pipe this item was sent to, or null for an item that just goes where the pipes take it. */
    @Nullable
    public BlockPos destination;
    public boolean centreDone;
    /** It has been made to wait at the centre of the pipe it is in. Not saved. */
    public boolean held;
    /** How often the item has found no way forward; it may turn back once before it drops. */
    public byte deadEnds;

    /** Game time of the tick in which the item entered, so it is not moved twice in that tick. */
    public transient long skipTick = Long.MIN_VALUE;
    /** Client only: ticks spent waiting at the end for the next segment to take over. */
    public transient int waitTicks;

    public TravellingItem(ItemStack stack, float speed) {
        this.stack = stack;
        this.speed = speed;
        this.input = Direction.NORTH;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Stack", stack.save(registries));
        tag.putByte("Colour", colour);
        tag.putFloat("Speed", speed);
        tag.putFloat("Progress", progress);
        tag.putByte("In", (byte) input.get3DDataValue());
        tag.putByte("Out", (byte) (output == null ? -1 : output.get3DDataValue()));
        tag.putBoolean("Centre", centreDone);
        tag.putByte("DeadEnds", deadEnds);
        if (destination != null)
            tag.putLong("Dest", destination.asLong());
        return tag;
    }

    /** @return null if the saved stack no longer exists (for example its mod was removed) */
    @Nullable
    public static TravellingItem load(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("Stack"));
        if (stack.isEmpty())
            return null;
        TravellingItem item = new TravellingItem(stack, tag.getFloat("Speed"));
        item.colour = tag.getByte("Colour");
        item.progress = tag.getFloat("Progress");
        item.input = side(tag.getByte("In"), Direction.NORTH);
        item.output = side(tag.getByte("Out"), null);
        item.centreDone = tag.getBoolean("Centre");
        item.deadEnds = tag.getByte("DeadEnds");
        if (tag.contains("Dest"))
            item.destination = BlockPos.of(tag.getLong("Dest"));
        return item;
    }

    @Nullable
    public static Direction side(int id, @Nullable Direction fallback) {
        return id >= 0 && id < 6 ? DIRECTIONS[id] : fallback;
    }

    /**
     * Offset of the item from the centre of the pipe, in blocks along one axis.
     *
     * @param at       progress to evaluate, 0..1
     * @param axisStep the component of a direction's unit vector on that axis for input and output
     */
    public static float offset(float at, int inputStep, int outputStep) {
        return at < 0.5f ? inputStep * (0.5f - at) : outputStep * (at - 0.5f);
    }
}
