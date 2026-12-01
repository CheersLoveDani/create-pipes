package io.github.cheerslovedani.createpipes.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import io.github.cheerslovedani.createpipes.block.ItemPipeBlock;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Block entity of every pipe without a gear. It has no ticker: {@link PipeTransport} registers
 * itself with the pipe ticker only while it holds items.
 */
public class PipeBlockEntity extends BlockEntity implements PipeHost, IHaveGoggleInformation {
    private final PipeType type;
    private final PipeTransport transport;
    private final IItemHandler[] insertionHandlers = new IItemHandler[6];

    public PipeBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
        super(blockEntityType, pos, state);
        this.type = state.getBlock() instanceof ItemPipeBlock pipe ? pipe.type() : PipeType.COBBLESTONE;
        this.transport = new PipeTransport(this);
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        transport.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        transport.load(tag, registries);
    }

    /** Sent with the chunk, so players arriving see the items already in the pipe. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        transport.save(tag, registries);
        return tag;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        return PipeGoggles.addContents(tooltip, transport);
    }
}
