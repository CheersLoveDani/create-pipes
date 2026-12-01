package io.github.cheerslovedani.createpipes.compat;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;

import io.github.cheerslovedani.createpipes.logic.SpeedRules;
import io.github.cheerslovedani.createpipes.pipe.PipeHost;
import io.github.cheerslovedani.createpipes.pipe.PipeTransport;
import io.github.cheerslovedani.createpipes.pipe.PipeType;
import io.github.cheerslovedani.createpipes.pipe.TravellingItem;
import io.github.cheerslovedani.createpipes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets Mechanical Arms use copper pipes, and only those: an arm drops items into the open pipe
 * and picks out items as they pass through it.
 */
public class CopperPipeArmPoint extends ArmInteractionPointType {
    @Override
    public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
        return state.is(ModBlocks.get(PipeType.COPPER).get());
    }

    @Override
    public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
        return new Point(this, level, pos, state);
    }

    public static class Point extends ArmInteractionPoint {
        public Point(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Nullable
        private PipeTransport transport() {
            return getLevel().getBlockEntity(getPos()) instanceof PipeHost host ? host.transport() : null;
        }

        @Override
        public ItemStack insert(ArmBlockEntity arm, ItemStack stack, boolean simulate) {
            PipeTransport transport = transport();
            if (transport == null || stack.isEmpty() || !transport.canAccept())
                return stack;
            if (!simulate)
                transport.insert(new TravellingItem(stack.copy(), SpeedRules.EXTRACTION_SPEED),
                        transport.openSide(), 0f);
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack extract(ArmBlockEntity arm, int slot, int amount, boolean simulate) {
            PipeTransport transport = transport();
            return transport == null ? ItemStack.EMPTY : transport.take(slot, amount, simulate);
        }

        @Override
        public int getSlotCount(ArmBlockEntity arm) {
            PipeTransport transport = transport();
            return transport == null ? 0 : transport.items().size();
        }
    }
}
