package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.logic.ExtractionBattery;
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
 * Base of the pipes driven by rotation. Create's kinetic block entity handles the network, stress
 * and the spinning gear; {@link PipeTransport} handles the items, exactly as in plain pipes.
 */
public abstract class KineticPipeBlockEntity extends KineticBlockEntity
        implements PipeHost, ThresholdSwitchObservable {
    private final PipeType type;
    private final PipeTransport transport;
    private final IItemHandler[] insertionHandlers = new IItemHandler[6];
    protected final ExtractionBattery battery = new ExtractionBattery();

    protected KineticPipeBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
        super(blockEntityType, pos, state);
        this.type = state.getBlock() instanceof ItemPipeBlock pipe ? pipe.type() : PipeType.WOODEN;
        this.transport = new PipeTransport(this);
    }

    /** Runs inside the super constructor, before the fields above are set. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(PipeCreateCompat.items(this));
    }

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

    @Override
    public PipeTransport transport() {
        return transport;
    }

    @Override
    public PipeType pipeType() {
        return type;
    }

    /** The working end: the inventory side of an extracting pipe, the mouth of an obsidian pipe. */
    public Direction facing() {
        return getBlockState().getValue(ItemPipeBlock.FACING);
    }

    @Nullable
    public IItemHandler insertionHandler(@Nullable Direction side) {
        return side == null ? null : PipeInsertionHandler.forSide(insertionHandlers, transport, side);
    }

    /** Shows Create's rotation arrows, as when any kinetic block is placed. */
    public void showRotationIndicators() {
        effects.queueRotationIndicators();
    }

    @Override
    public void initialize() {
        super.initialize();
        transport.onLoad();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        transport.save(tag, registries);
        if (!clientPacket)
            tag.putFloat("Energy", battery.energy());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        transport.load(tag, registries);
        if (!clientPacket)
            battery.setEnergy(tag.getFloat("Energy"));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        added |= addWorkTooltip(tooltip);
        added |= PipeGoggles.addContents(tooltip, transport);
        return added;
    }

    /** What this pipe does at its current speed, for the goggles. */
    protected abstract boolean addWorkTooltip(List<Component> tooltip);
}
