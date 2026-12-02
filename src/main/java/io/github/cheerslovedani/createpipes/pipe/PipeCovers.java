package io.github.cheerslovedani.createpipes.pipe;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What has been fitted to the outside of one pipe: plugs, which stop it joining whatever is on
 * that side, and facades, thin plates that look like another block and hide the pipe behind them.
 * Both are per side and neither is part of the block state.
 */
public final class PipeCovers {
    private int plugs;
    private final BlockState[] facades = new BlockState[6];

    public boolean plugged(Direction side) {
        return (plugs & 1 << side.get3DDataValue()) != 0;
    }

    public void setPlug(Direction side, boolean plugged) {
        int bit = 1 << side.get3DDataValue();
        plugs = plugged ? plugs | bit : plugs & ~bit;
    }

    @Nullable
    public BlockState facade(Direction side) {
        return facades[side.get3DDataValue()];
    }

    public void setFacade(Direction side, @Nullable BlockState state) {
        facades[side.get3DDataValue()] = state;
    }

    /** Bit per plugged side, indexed by {@link Direction#get3DDataValue()}. */
    public int plugMask() {
        return plugs;
    }

    /** Bit per side with a facade. */
    public int facadeMask() {
        int mask = 0;
        for (int i = 0; i < 6; i++)
            if (facades[i] != null)
                mask |= 1 << i;
        return mask;
    }

    /** The light the brightest facade gives: a glowstone facade glows. */
    public int light() {
        int light = 0;
        for (BlockState facade : facades)
            if (facade != null)
                light = Math.max(light, facade.getLightEmission(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        return light;
    }

    public boolean isEmpty() {
        return plugs == 0 && facadeMask() == 0;
    }

    /** An unchanging copy, for the thread that builds chunk meshes. */
    public PipeCovers copy() {
        PipeCovers copy = new PipeCovers();
        copy.plugs = plugs;
        System.arraycopy(facades, 0, copy.facades, 0, 6);
        return copy;
    }

    /** A number that changes whenever anything here does. */
    public int signature() {
        int hash = plugs;
        for (BlockState facade : facades)
            hash = hash * 31 + (facade == null ? 0 : Block.getId(facade) + 1);
        return hash;
    }

    public void save(CompoundTag tag) {
        if (isEmpty())
            return;
        CompoundTag covers = new CompoundTag();
        covers.putByte("Plugs", (byte) plugs);
        for (Direction side : Direction.values())
            if (facade(side) != null)
                covers.put(side.getName(), NbtUtils.writeBlockState(facade(side)));
        tag.put("Covers", covers);
    }

    public void load(CompoundTag tag, HolderGetter<Block> blocks) {
        CompoundTag covers = tag.getCompound("Covers");
        plugs = covers.getByte("Plugs") & 63;
        for (Direction side : Direction.values()) {
            BlockState state = covers.contains(side.getName()) ? NbtUtils.readBlockState(blocks, covers.getCompound(side.getName()))
                    : null;
            facades[side.get3DDataValue()] = state == null || state.isAir() ? null : state;
        }
    }

    /**
     * Which side of a pipe a click means. A click on an arm means the side the arm runs to, even
     * though the face that was hit looks another way: the end of an arm cannot be reached once
     * something is joined to it. A click on the core, or on a plate, means the face that was hit.
     */
    public static Direction sideAt(Vec3 hit, BlockPos pos, Direction face) {
        double x = hit.x - pos.getX() - 0.5;
        double y = hit.y - pos.getY() - 0.5;
        double z = hit.z - pos.getZ() - 0.5;
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        double most = Math.max(ax, Math.max(ay, az));
        if (most <= 0.26)
            return face;
        if (most == ax)
            return x > 0 ? Direction.EAST : Direction.WEST;
        if (most == ay)
            return y > 0 ? Direction.UP : Direction.DOWN;
        return z > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
