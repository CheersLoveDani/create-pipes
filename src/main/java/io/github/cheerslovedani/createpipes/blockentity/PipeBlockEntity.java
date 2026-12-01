package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Block entity of every pipe without a gear. It has no ticker: {@link PipeTransport} registers
 * itself with the pipe ticker only while it holds items.
 *
 * <p>It is one of Create's smart block entities so that Create's own tools work on it: Smart
 * Observers and Display Links see the items, the Clipboard copies filters, and the Schematicannon
 * prints settings but never contents. None of its behaviours need ticking.
 */
public class PipeBlockEntity extends SmartBlockEntity
        implements PipeHost, IHaveGoggleInformation, ThresholdSwitchObservable {
    private final PipeType type;
    private final PipeTransport transport;
    private final IItemHandler[] insertionHandlers = new IItemHandler[6];

    public PipeBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
        super(blockEntityType, pos, state);
        this.type = state.getBlock() instanceof ItemPipeBlock pipe ? pipe.type() : PipeType.COBBLESTONE;
        this.transport = new PipeTransport(this);
    }

    /** Runs inside the super constructor, before the fields above are set. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(PipeCreateCompat.items(this));
    }

    @Override
    public PipeTransport transport() {
        return transport;
    }

    @Override
    public PipeType pipeType() {
        return type;
    }

    /** Capability provider: other blocks may insert through any side. */
    @Nullable
    public IItemHandler insertionHandler(@Nullable Direction side) {
        return side == null ? null : PipeInsertionHandler.forSide(insertionHandlers, transport, side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        transport.onLoad();
    }

    /** Also what is sent with the chunk, so players arriving see the items already in the pipe. */
    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        transport.save(tag, registries);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        transport.load(tag, registries);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        return PipeGoggles.addContents(tooltip, transport);
    }

    // ------------------------------------------------------------------ threshold switch

    @Override
    public int getMaxValue() {
        return PipeCreateCompat.maxStacks();
    }

    @Override
    public int getMinValue() {
        return 0;
    }

    @Override
    public int getCurrentValue() {
        return PipeCreateCompat.stacks(this);
    }

    @Override
    public MutableComponent format(int value) {
        return PipeCreateCompat.formatStacks(value);
    }
}
